package dev.neolao.omniretro.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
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
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

private sealed interface GameState {
    data object Loading : GameState

    data object Running : GameState

    data object Error : GameState
}

class GameActivity : ComponentActivity() {
    private var state by mutableStateOf<GameState>(GameState.Loading)
    private var retroView: GLRetroView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        retroView = buildRetroView()
        setContent { OmniRetroTheme { GameScreen() } }
    }

    private fun buildRetroView(): GLRetroView? {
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
        data.savesDirectory = File(filesDir, "saves").apply { mkdirs() }.absolutePath
        val view = GLRetroView(this, data)
        lifecycle.addObserver(view)
        lifecycleScope.launch {
            view.getGLRetroErrors().first()
            state = GameState.Error
        }
        lifecycleScope.launch {
            view.getGLRetroEvents().first { it is GLRetroView.GLRetroEvents.FrameRendered }
            if (state == GameState.Loading) {
                state = GameState.Running
            }
        }
        return view
    }

    @androidx.compose.runtime.Composable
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
            }
        }
    }

    @androidx.compose.runtime.Composable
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

        fun intent(
            context: Context,
            rom: RomResolution.Prepared,
        ): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(EXTRA_ROM_PATH, rom.file.absolutePath)
                .putExtra(EXTRA_CORE, rom.core.name)
    }
}
