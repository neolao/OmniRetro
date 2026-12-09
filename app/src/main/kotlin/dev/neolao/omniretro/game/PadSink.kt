package dev.neolao.omniretro.game

import android.view.KeyEvent
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.PadEvent

/** Receives what the touch controls tell the game. */
typealias PadSink = (PadEvent) -> Unit

/** A sink that sends buttons as libretro key events through [sendKey] and the D-pad as a hat motion through [sendDpad]. */
fun padSink(
    sendKey: (action: Int, keyCode: Int) -> Unit,
    sendDpad: (x: Float, y: Float) -> Unit,
): PadSink =
    { event ->
        when (event) {
            is PadEvent.ButtonDown -> keyCodeOf(event.button)?.let { sendKey(KeyEvent.ACTION_DOWN, it) }
            is PadEvent.ButtonUp -> keyCodeOf(event.button)?.let { sendKey(KeyEvent.ACTION_UP, it) }
            is PadEvent.DpadMoved -> sendDpad(event.axes.x.toFloat(), event.axes.y.toFloat())
        }
    }

/** Directions have no key: they travel as the D-pad motion. */
internal fun keyCodeOf(button: PadButton): Int? =
    when (button) {
        PadButton.A -> KeyEvent.KEYCODE_BUTTON_A
        PadButton.B -> KeyEvent.KEYCODE_BUTTON_B
        PadButton.X -> KeyEvent.KEYCODE_BUTTON_X
        PadButton.Y -> KeyEvent.KEYCODE_BUTTON_Y
        PadButton.L -> KeyEvent.KEYCODE_BUTTON_L1
        PadButton.R -> KeyEvent.KEYCODE_BUTTON_R1
        PadButton.L2 -> KeyEvent.KEYCODE_BUTTON_L2
        PadButton.Start -> KeyEvent.KEYCODE_BUTTON_START
        PadButton.Select -> KeyEvent.KEYCODE_BUTTON_SELECT
        PadButton.Up, PadButton.Down, PadButton.Left, PadButton.Right -> null
    }
