package dev.neolao.omniretro.game

import android.view.KeyEvent
import dev.neolao.omniretro.gamepad.keyCodeOf
import dev.neolao.omniretro.touch.PadEvent

/** Receives what the touch controls tell the game. */
typealias PadSink = (PadEvent) -> Unit

/**
 * A sink that sends buttons as libretro key events through [sendKey], the D-pad as a hat motion through [sendDpad]
 * and the right stick through [sendRightStick].
 */
fun padSink(
    sendKey: (action: Int, keyCode: Int) -> Unit,
    sendDpad: (x: Float, y: Float) -> Unit,
    sendRightStick: (x: Float, y: Float) -> Unit,
): PadSink =
    { event ->
        when (event) {
            is PadEvent.ButtonDown -> keyCodeOf(event.button)?.let { sendKey(KeyEvent.ACTION_DOWN, it) }
            is PadEvent.ButtonUp -> keyCodeOf(event.button)?.let { sendKey(KeyEvent.ACTION_UP, it) }
            is PadEvent.DpadMoved -> sendDpad(event.axes.x.toFloat(), event.axes.y.toFloat())
            is PadEvent.RightStickMoved -> sendRightStick(event.axes.x.toFloat(), event.axes.y.toFloat())
        }
    }
