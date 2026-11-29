package dev.neolao.omniretro.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import dev.neolao.omniretro.R
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveSession
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.saveFileName
import dev.neolao.omniretro.save.saveLock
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
}

class GameActivity : ComponentActivity() {
    private var state by mutableStateOf<GameState>(GameState.Loading)
    private var retroView by mutableStateOf<GLRetroView?>(null)
    private var session: SaveSession? = null
    private var started = false
    private val savesDir by lazy { File(filesDir, "saves") }
    private var closing = false
    private lateinit var gameName: String
    private lateinit var saveFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra(EXTRA_GAME_NAME)
        if (name == null) {
            state = GameState.Error
            gameName = ""
        } else {
            gameName = name
        }
        saveFile = File(savesDir, saveFileName(gameName))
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
        if (name != null) {
            loadSaveThenStart()
        }
    }

    private fun loadSaveThenStart() {
        lifecycleScope.launch {
            val read = saveLock.withLock { withContext(Dispatchers.IO) { readSave(saveFile) } }
            when (read) {
                is SaveRead.Loaded -> start(read.bytes, writable = true)
                is SaveRead.Missing -> start(null, writable = true)
                is SaveRead.Unreadable -> {
                    Log.w(LOG_TAG, "Cannot read save $saveFile", read.cause)
                    state = GameState.SaveUnreadable
                }
            }
        }
    }

    private fun start(
        saveRam: ByteArray?,
        writable: Boolean,
    ) {
        session = SaveSession(saveFile, saveRam, writable)
        state = GameState.Loading
        retroView = buildRetroView(saveRam)
    }

    /** Writes the save RAM off the main thread; on failure shows the retry screen, else runs [onSaved]. */
    private fun saveThen(onSaved: () -> Unit) {
        lifecycleScope.launch {
            val result = saveRam()
            if (result is SaveWrite.Failed) {
                state = GameState.SaveWriteFailed
            } else {
                if (state == GameState.SaveWriteFailed) {
                    state = GameState.Running
                }
                onSaved()
            }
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
            Log.w(LOG_TAG, "Cannot write save $saveFile", result.cause)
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
                        primary = stringResource(R.string.save_play_without_saving) to { playWithoutSaving() },
                        secondary = stringResource(R.string.game_back) to { finish() },
                    )
                GameState.SaveWriteFailed ->
                    SaveProblemScreen(
                        message = stringResource(R.string.save_write_failed, gameName),
                        primary = stringResource(R.string.save_retry) to { saveThen { if (closing) finish() } },
                        secondary = stringResource(R.string.save_quit_anyway) to { finish() },
                    )
            }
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

    @Composable
    private fun SaveProblemScreen(
        message: String,
        primary: Pair<String, () -> Unit>,
        secondary: Pair<String, () -> Unit>,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(message)
            Button(onClick = primary.second) { Text(primary.first) }
            Button(onClick = secondary.second) { Text(secondary.first) }
        }
    }

    private fun playWithoutSaving() {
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
        private const val EXTRA_GAME_NAME = "game_name"

        fun intent(
            context: Context,
            rom: RomResolution.Prepared,
            gameName: String,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_ROM_PATH, rom.file.absolutePath)
                .putExtra(EXTRA_CORE, rom.core.name)
                .putExtra(EXTRA_GAME_NAME, gameName)
    }
}
