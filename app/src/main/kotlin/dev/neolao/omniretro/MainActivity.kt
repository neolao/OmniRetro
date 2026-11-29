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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dev.neolao.omniretro.game.GameActivity
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.prepareRom
import dev.neolao.omniretro.save.gameName
import dev.neolao.omniretro.settings.SettingsActivity
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val LOG_TAG = "OmniRetro"

class MainActivity : ComponentActivity() {
    private var message by mutableStateOf<String?>(null)
    private var romOpening: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        openRom(uri)
                    }
                }
            OmniRetroTheme {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Text(stringResource(R.string.open_rom))
                    }
                    TextButton(onClick = { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }) {
                        Text(stringResource(R.string.settings))
                    }
                    message?.let { Text(it) }
                }
            }
        }
    }

    private fun openRom(uri: Uri) {
        message = null
        val previous = romOpening
        romOpening =
            lifecycleScope.launch {
                // The copy is blocking: wait for the previous one so two copies never write the same file.
                previous?.cancelAndJoin()
                val displayName = withContext(Dispatchers.IO) { displayNameOf(uri) }
                val resolution = withContext(Dispatchers.IO) { prepare(uri, displayName) }
                when (resolution) {
                    is RomResolution.Prepared ->
                        startActivity(GameActivity.intent(this@MainActivity, resolution, gameName(displayName)))
                    is RomResolution.Failure -> message = failureMessage(resolution)
                }
            }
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
