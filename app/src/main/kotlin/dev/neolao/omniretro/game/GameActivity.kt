package dev.neolao.omniretro.game

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import dev.neolao.omniretro.R
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveRoot
import dev.neolao.omniretro.save.SaveSession
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.saveFileName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.chooseSaveFolder
import dev.neolao.omniretro.settings.saveRoot
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException

private const val LOG_TAG = "OmniRetro"
private const val SERIALIZE_TIMEOUT_MS = 5_000L

private sealed interface GameState {
    data object Loading : GameState

    data object Running : GameState

    data object Error : GameState

    /** The existing save cannot be read: play without saving, or go back. */
    data object SaveUnreadable : GameState

    /** The save could not be written: retry, or quit and lose it. */
    data object SaveWriteFailed : GameState

    /** The chosen save folder cannot be reached: choose it again, play without saving, or go back. */
    data object FolderUnavailable : GameState

    /** The save was changed on another device: it was kept and the session's progress set aside. */
    data object SaveConflict : GameState
}

private class SaveFolders(val saves: Folder, val setAside: Folder)

/** The outcome of resolving the save root and reading the game's save from it. */
private sealed interface Opening {
    class Ready(val saves: Folder, val chosen: Boolean, val read: SaveRead) : Opening

    /** The chosen folder cannot be reached or used. */
    data object Unreachable : Opening

    /** App storage cannot be opened. */
    data object Failed : Opening

    /** The folder just picked failed the write probe. */
    data object Refused : Opening
}

class GameActivity : ComponentActivity() {
    private var state by mutableStateOf<GameState>(GameState.Loading)
    private var retroView by mutableStateOf<GLRetroView?>(null)
    private var session: SaveSession? = null
    private var started = false
    private var closing = false
    private lateinit var gameName: String
    private lateinit var saveName: String
    private lateinit var system: String
    private lateinit var setAside: Folder
    private var saveFolders: SaveFolders? = null
    private var usingChosenFolder = false
    private var conflictShown = false
    private var folderMessage by mutableStateOf<String?>(null)
    private val folderPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { onFolderPicked(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra(EXTRA_GAME_NAME)
        if (name == null) {
            state = GameState.Error
            gameName = ""
        } else {
            gameName = name
        }
        saveName = saveFileName(gameName)
        setContent { OmniRetroTheme { GameScreen() } }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    closing = true
                    saveThen { finish() }
                }
            },
        )
        system = intent.getStringExtra(EXTRA_SYSTEM).orEmpty()
        val aside = openSetAside()
        if (name != null && aside != null) {
            setAside = aside
            loadSaveThenStart()
        } else {
            state = GameState.Error
        }
    }

    /** The folder where a session's bytes go when the save changed meanwhile, or null when it cannot be opened. */
    private fun openSetAside(): Folder? {
        if (system.isEmpty()) {
            return null
        }
        try {
            return FileFolder(File(filesDir, "set-aside")).subfolder(system, create = true)
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot open the set-aside folder of $system", e)
            return null
        }
    }

    /** Resolves the save root and reads the game's save from it. Blocking: off the main thread, under the save lock. */
    private fun openSaves(): Opening {
        val root = saveRoot(this)
        return when (root) {
            is SaveRoot.Unavailable -> Opening.Unreachable
            is SaveRoot.AppStorage -> openSystemFolder(root.folder, chosen = false)
            is SaveRoot.Chosen -> openSystemFolder(root.folder, chosen = true)
        }
    }

    private fun openSystemFolder(
        root: Folder,
        chosen: Boolean,
    ): Opening {
        try {
            val saves = root.subfolder(system, create = true)
            if (saves != null) {
                return Opening.Ready(saves, chosen, readSave(saves, saveName))
            }
        } catch (e: IOException) {
            Log.w(LOG_TAG, "Cannot open the save folder of $system", e)
        }
        // A chosen folder that cannot be used is never replaced by app storage.
        if (chosen) {
            return Opening.Unreachable
        }
        return Opening.Failed
    }

    private fun loadSaveThenStart() {
        lifecycleScope.launch {
            val opening = withContext(Dispatchers.IO) { saveLock.withLock { openSaves() } }
            when (opening) {
                is Opening.Ready -> startFrom(opening)
                is Opening.Unreachable -> state = GameState.FolderUnavailable
                else -> state = GameState.Error
            }
        }
    }

    private fun startFrom(opening: Opening.Ready) {
        saveFolders = SaveFolders(opening.saves, setAside)
        usingChosenFolder = opening.chosen
        val read = opening.read
        if (read is SaveRead.Unreadable) {
            Log.w(LOG_TAG, "Cannot read save $saveName", read.cause)
            state = GameState.SaveUnreadable
            return
        }
        start(loadedBytes(read), writable = true)
    }

    private fun loadedBytes(read: SaveRead): ByteArray? {
        if (read is SaveRead.Loaded) {
            return read.bytes
        }
        return null
    }

    /** After the picker: the folder is probed and adopted, then the save is read from it. */
    private fun onFolderPicked(tree: Uri?) {
        if (tree == null) {
            return
        }
        folderMessage = null
        lifecycleScope.launch {
            val opening = withContext(Dispatchers.IO) { saveLock.withLock { chooseThenOpen(tree) } }
            if (opening is Opening.Refused) {
                folderMessage = getString(R.string.folder_refused)
            } else if (opening is Opening.Ready) {
                useNewFolder(opening)
            } else {
                folderMessage = getString(R.string.folder_not_usable)
            }
        }
    }

    private fun chooseThenOpen(tree: Uri): Opening {
        if (chooseSaveFolder(this, tree) == FolderChoice.Refused) {
            return Opening.Refused
        }
        return openSaves()
    }

    private fun useNewFolder(opening: Opening.Ready) {
        if (state == GameState.FolderUnavailable) {
            startFrom(opening)
        } else if (state == GameState.SaveWriteFailed) {
            moveSessionTo(opening)
        }
    }

    private fun moveSessionTo(opening: Opening.Ready) {
        val read = opening.read
        val current = session
        if (read is SaveRead.Unreadable || current == null) {
            if (read is SaveRead.Unreadable) {
                Log.w(LOG_TAG, "Cannot read save $saveName", read.cause)
            }
            folderMessage = getString(R.string.folder_not_usable)
            return
        }
        saveFolders = SaveFolders(opening.saves, setAside)
        usingChosenFolder = opening.chosen
        session = current.movedTo(opening.saves)
        saveThen { if (closing) finish() }
    }

    private fun start(
        saveRam: ByteArray?,
        writable: Boolean,
    ) {
        val folders = saveFolders
        if (folders == null) {
            state = GameState.Error
            return
        }
        session = SaveSession(folders.saves, saveName, saveRam, writable, folders.setAside)
        state = GameState.Loading
        retroView = buildRetroView(saveRam)
    }

    /**
     * Writes the save RAM off the main thread; on failure shows the retry screen, on the first conflict
     * of the session the conflict screen, else runs [onSaved].
     */
    private fun saveThen(onSaved: () -> Unit) {
        lifecycleScope.launch {
            val result = saveRam()
            if (result is SaveWrite.Failed) {
                state = GameState.SaveWriteFailed
                return@launch
            }
            if (state == GameState.SaveWriteFailed) {
                state = GameState.Running
            }
            if (result == SaveWrite.Conflict && !conflictShown) {
                conflictShown = true
                state = GameState.SaveConflict
                return@launch
            }
            onSaved()
        }
    }

    private suspend fun saveRam(): SaveWrite {
        val view = retroView
        val current = session
        if (view == null || current == null || !started) {
            return SaveWrite.Skipped
        }
        // Not cancellable: the activity may be destroyed while the save is being taken.
        return withContext(NonCancellable) {
            saveLock.withLock { serializeAndWrite(view, current) }
        }
    }

    private suspend fun serializeAndWrite(
        view: GLRetroView,
        current: SaveSession,
    ): SaveWrite {
        val result =
            try {
                // serializeSRAM blocks and ignores cancellation: it runs in its own scope so the wait can time out.
                val pending = CoroutineScope(Dispatchers.IO).async { view.serializeSRAM() }
                val sram = withTimeoutOrNull(SERIALIZE_TIMEOUT_MS) { pending.await() }
                if (sram == null) {
                    SaveWrite.Failed(IOException("Timed out reading the save memory from the core"))
                } else {
                    withContext(Dispatchers.IO) { current.save(sram) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SaveWrite.Failed(e)
            }
        if (result is SaveWrite.Failed) {
            Log.w(LOG_TAG, "Cannot write save $saveName", result.cause)
        }
        return result
    }

    // The save is taken before the view goes away: LibretroDroid only stops its emulation thread on destroy.
    // A finishing screen was already saved by Back, or the user chose to quit without saving.
    override fun onPause() {
        if (!isFinishing) {
            // Leaving the screen drops a pending close: a later Retry only saves.
            closing = false
            saveThen { }
        }
        super.onPause()
    }

    private fun buildRetroView(saveRam: ByteArray?): GLRetroView? {
        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        val core = intent.getStringExtra(EXTRA_CORE)?.let { Core.valueOf(it) }
        if (romPath == null || core == null) {
            state = GameState.Error
            return null
        }
        val data = GLRetroViewData(this)
        data.coreFilePath = File(applicationInfo.nativeLibraryDir, core.libraryFileName).absolutePath
        data.gameFilePath = romPath
        data.systemDirectory = File(filesDir, "system").apply { mkdirs() }.absolutePath
        data.saveRAMState = saveRam
        data.savesDirectory = File(filesDir, "core-saves").apply { mkdirs() }.absolutePath
        val view = GLRetroView(this, data)
        lifecycle.addObserver(view)
        lifecycleScope.launch {
            view.getGLRetroErrors().first()
            state = GameState.Error
        }
        lifecycleScope.launch {
            view.getGLRetroEvents().first { it is GLRetroView.GLRetroEvents.FrameRendered }
            started = true
            if (state == GameState.Loading) {
                state = GameState.Running
            }
        }
        return view
    }

    @Composable
    private fun GameScreen() {
        Box(Modifier.fillMaxSize()) {
            val view = retroView
            if (view != null && state != GameState.Error) {
                AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
            }
            when (state) {
                GameState.Loading -> Text(stringResource(R.string.game_loading), Modifier.align(Alignment.Center))
                GameState.Running -> Unit
                GameState.Error -> ErrorScreen()
                GameState.SaveUnreadable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_unreadable, gameName),
                        actions =
                            listOf(
                                stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                                stringResource(R.string.game_back) to { finish() },
                            ),
                    )
                GameState.SaveWriteFailed -> SaveWriteFailedScreen()
                GameState.FolderUnavailable ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_folder_unavailable, gameName),
                        actions =
                            listOf(
                                stringResource(R.string.save_choose_folder) to { folderPicker.launch(null) },
                                stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                                stringResource(R.string.game_back) to { finish() },
                            ),
                    )
                GameState.SaveConflict ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_conflict, gameName),
                        actions = listOf(stringResource(R.string.ok) to { dismissConflict() }),
                    )
            }
        }
    }

    @Composable
    private fun SaveWriteFailedScreen() {
        val retry = stringResource(R.string.save_retry) to { saveThen { if (closing) finish() } }
        val quit = stringResource(R.string.save_quit_anyway) to { finish() }
        val choose = stringResource(R.string.save_choose_folder) to { folderPicker.launch(null) }
        val actions = mutableListOf(retry)
        if (usingChosenFolder) {
            actions.add(choose)
        }
        actions.add(quit)
        SaveProblemScreen(message = stringResource(R.string.save_write_failed, gameName), actions = actions)
    }

    private fun dismissConflict() {
        if (closing) {
            finish()
        } else {
            state = GameState.Running
        }
    }

    @Composable
    private fun ErrorScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.game_error))
            Button(onClick = { finish() }) { Text(stringResource(R.string.game_back)) }
        }
    }

    /** A message and its buttons in order; the first one has the focus so a gamepad can act. */
    @Composable
    private fun SaveProblemScreen(
        message: String,
        actions: List<Pair<String, () -> Unit>>,
    ) {
        val firstFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { firstFocus.requestFocus() }
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(message)
            folderMessage?.let { Text(it) }
            val first = actions.first()
            Button(onClick = first.second, modifier = Modifier.focusRequester(firstFocus)) { Text(first.first) }
            for (action in actions.drop(1)) {
                Button(onClick = action.second) { Text(action.first) }
            }
        }
    }

    private fun playWithoutSaving() {
        if (saveFolders == null) {
            // Never touched: a session that is not writable neither reads nor writes its folder.
            saveFolders = SaveFolders(setAside, setAside)
        }
        start(null, writable = false)
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (isGamepad(event.source) && keyCode != KeyEvent.KEYCODE_BACK) {
            return retroView?.onKeyDown(keyCode, event) ?: false
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (isGamepad(event.source) && keyCode != KeyEvent.KEYCODE_BACK) {
            return retroView?.onKeyUp(keyCode, event) ?: false
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (isGamepad(event.source)) {
            return retroView?.onGenericMotionEvent(event) ?: false
        }
        return super.onGenericMotionEvent(event)
    }

    private fun isGamepad(source: Int): Boolean =
        source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
            source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK

    companion object {
        private const val EXTRA_ROM_PATH = "rom_path"
        private const val EXTRA_CORE = "core"
        private const val EXTRA_SYSTEM = "system"
        private const val EXTRA_GAME_NAME = "game_name"

        fun intent(
            context: Context,
            rom: RomResolution.Prepared,
            gameName: String,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_ROM_PATH, rom.file.absolutePath)
                .putExtra(EXTRA_CORE, rom.core.name)
                .putExtra(EXTRA_SYSTEM, rom.system)
                .putExtra(EXTRA_GAME_NAME, gameName)
    }
}
