package dev.neolao.omniretro.gamepad

import android.view.KeyEvent
import android.view.MotionEvent
import dev.neolao.omniretro.touch.PadButton

/** The key a console button sends to the core; directions have none, they travel as the D-pad motion. */
fun keyCodeOf(button: PadButton): Int? =
    when (button) {
        PadButton.A -> KeyEvent.KEYCODE_BUTTON_A
        PadButton.B -> KeyEvent.KEYCODE_BUTTON_B
        PadButton.X -> KeyEvent.KEYCODE_BUTTON_X
        PadButton.Y -> KeyEvent.KEYCODE_BUTTON_Y
        PadButton.L -> KeyEvent.KEYCODE_BUTTON_L1
        PadButton.R -> KeyEvent.KEYCODE_BUTTON_R1
        PadButton.L2 -> KeyEvent.KEYCODE_BUTTON_L2
        PadButton.R2 -> KeyEvent.KEYCODE_BUTTON_R2
        PadButton.Start -> KeyEvent.KEYCODE_BUTTON_START
        PadButton.Select -> KeyEvent.KEYCODE_BUTTON_SELECT
        PadButton.Up, PadButton.Down, PadButton.Left, PadButton.Right -> null
        PadButton.RightStickUp, PadButton.RightStickDown, PadButton.RightStickLeft, PadButton.RightStickRight -> null
    }

/** The motion axes an analog trigger is reported on, by pad model: the left trigger first, then the right one. */
private val LEFT_TRIGGER_AXES = listOf(MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_BRAKE)
private val RIGHT_TRIGGER_AXES = listOf(MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_GAS)

/** How far each analog trigger is pulled. */
data class TriggerValues(
    val left: Float,
    val right: Float,
)

/** The pull of both triggers, [axisValue] reading one motion axis. */
fun readTriggers(axisValue: (Int) -> Float): TriggerValues =
    TriggerValues(
        left = LEFT_TRIGGER_AXES.maxOf(axisValue),
        right = RIGHT_TRIGGER_AXES.maxOf(axisValue),
    )
