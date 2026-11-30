package dev.neolao.omniretro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dev.neolao.omniretro.game.GameActivity
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.library.findGame
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.prepareRom
import dev.neolao.omniretro.save.gameName
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.SettingsActivity
import dev.neolao.omniretro.settings.SetupActivity
import dev.neolao.omniretro.settings.shouldShowSetup
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val LOG_TAG = "OmniRetro"

private class Opened(val displayName: String, val resolution: RomResolution)

class MainActivity : ComponentActivity() {
    private var message by mutableStateOf<String?>(null)
    private var romOpening: Job? = null
    private val library get() = (application as OmniRetroApplication).library

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (shouldShowSetup(savedInstanceState == null, Settings(this).romFolderUris)) {
            startActivity(Intent(this, SetupActivity::class.java))
        }
        setContent {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        openRom(uri)
                    }
                }
            val state by library.state.collectAsState()
            OmniRetroTheme {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                            Text(stringResource(R.string.open_rom))
                        }
                        TextButton(onClick = { openSettings() }) {
                            Text(stringResource(R.string.settings))
                        }
                    }
                    ScanProgress(state)
                    message?.let { Text(it) }
                    GameList(state)
                }
            }
        }
    }

    // The folders may have changed since the last look: scan each time the screen comes back.
    override fun onStart() {
        super.onStart()
        library.requestScan()
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    @Composable
    private fun ScanProgress(state: LibraryState) {
        AnimatedVisibility(state.scanning) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    stringResource(R.string.library_scanning, state.found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
    }

    @Composable
    private fun GameList(state: LibraryState) {
        if (state.games.isNotEmpty()) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.games, key = { "${it.folderId}/${it.path}" }) { game -> GameRow(game) }
            }
            return
        }
        if (!state.showEmptyState) {
            return
        }
        val text = if (state.hasFolders) R.string.library_no_game else R.string.library_no_folder
        Text(stringResource(text), Modifier.padding(vertical = 16.dp))
        Button(onClick = { openSettings() }) { Text(stringResource(R.string.library_open_settings)) }
    }

    @Composable
    private fun GameRow(game: Game) {
        Row(
            Modifier.fillMaxWidth().clickable { openGame(game) }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(game.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(game.system.uppercase(), Modifier.padding(start = 16.dp))
        }
    }

    private fun openRom(uri: Uri) {
        open {
            val displayName = displayNameOf(uri)
            Opened(displayName, prepare(uri, displayName))
        }
    }

    private fun openGame(game: Game) {
        open { prepareGame(game) }
    }

    /** Prepares the game off the main thread; null from [prepareOpened] means the game is gone. */
    private fun open(prepareOpened: () -> Opened?) {
        message = null
        val previous = romOpening
        romOpening =
            lifecycleScope.launch {
                // The copy is blocking: wait for the previous one so two copies never write the same file.
                previous?.cancelAndJoin()
                val opened = withContext(Dispatchers.IO) { prepareOpened() }
                if (opened == null) {
                    message = getString(R.string.game_unavailable)
                    library.requestScan()
                    return@launch
                }
                when (val resolution = opened.resolution) {
                    is RomResolution.Prepared ->
                        startActivity(GameActivity.intent(this@MainActivity, resolution, gameName(opened.displayName)))
                    is RomResolution.Failure -> message = failureMessage(resolution)
                }
            }
    }

    private fun prepareGame(game: Game): Opened? {
        val tree = (application as OmniRetroApplication).romFolderTree(game.folderId)
        if (tree == null) {
            return null
        }
        val file =
            try {
                findGame(tree, game.path)
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Cannot look for ${game.path}", e)
                null
            }
        if (file == null) {
            return null
        }
        val resolution =
            prepareRom(game.fileName, {
                tree.open(file.id)
            }, File(cacheDir, "rom")) { Log.w(LOG_TAG, "Cannot read ROM ${game.fileName}", it) }
        return Opened(game.fileName, resolution)
    }

    // Leaving the screen (Back) while the ROM is being prepared cancels the launch.
    override fun onStop() {
        super.onStop()
        romOpening?.cancel()
    }

    private fun prepare(
        uri: Uri,
        displayName: String,
    ): RomResolution {
        return prepareRom(
            displayName,
            { contentResolver.openInputStream(uri) },
            File(cacheDir, "rom"),
        ) { Log.w(LOG_TAG, "Cannot read ROM $displayName", it) }
    }

    private fun displayNameOf(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (name != null) {
                        return name
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.w(LOG_TAG, "Cannot query display name of $uri", e)
        } catch (e: IllegalArgumentException) {
            Log.w(LOG_TAG, "Cannot query display name of $uri", e)
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun failureMessage(failure: RomResolution.Failure): String =
        when (failure) {
            is RomResolution.Failure.Unsupported -> getString(R.string.error_unsupported, failure.fileName)
            is RomResolution.Failure.CorruptZip -> getString(R.string.error_corrupt_zip, failure.fileName)
            is RomResolution.Failure.Empty -> getString(R.string.error_empty, failure.fileName)
            is RomResolution.Failure.Unreadable -> getString(R.string.error_unreadable, failure.fileName)
        }
}
