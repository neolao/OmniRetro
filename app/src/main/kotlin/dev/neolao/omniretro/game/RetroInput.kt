package dev.neolao.omniretro.game

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import dev.neolao.omniretro.touch.StylusAction

/** A key as the core wants it, on the port of the pad that pressed it. */
data class RetroKey(
    val code: Int,
    val port: Int,
)

enum class Stick { Dpad, Left, Right }

data class StickMove(
    val stick: Stick,
    val x: Float,
    val y: Float,
    val port: Int,
)

/** A touch in the core's own coordinates: -1 to 1 over the picture. */
data class TouchPoint(
    val x: Float,
    val y: Float,
)

private val GAMEPAD_KEYS =
    setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_DOWN_RIGHT,
        KeyEvent.KEYCODE_DPAD_DOWN_LEFT,
        KeyEvent.KEYCODE_DPAD_UP_LEFT,
        KeyEvent.KEYCODE_DPAD_UP_RIGHT,
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_BUTTON_THUMBL,
        KeyEvent.KEYCODE_BUTTON_THUMBR,
    )

private val OUTSIDE = TouchPoint(-10f, 10f)

/** Port = controller number - 1; 0 (unnumbered device) = no port. */
private fun portOf(controllerNumber: Int): Int? {
    val port = controllerNumber - 1
    if (port < 0) {
        return null
    }
    return port
}

/** Core key for [keyCode]: A/B and X/Y swapped (Android layout is not RetroPad's); null if not a pad key or no port. */
fun retroKeyOf(
    keyCode: Int,
    controllerNumber: Int,
): RetroKey? {
    val port = portOf(controllerNumber)
    if (port == null || keyCode !in GAMEPAD_KEYS) {
        return null
    }
    return RetroKey(swapped(keyCode), port)
}

private fun swapped(keyCode: Int): Int =
    when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
        KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
        KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
        KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
        else -> keyCode
    }

/** What a joystick motion tells the core, read through [axis]; nothing for any other source (a combined source too). */
fun stickMovesOf(
    source: Int,
    controllerNumber: Int,
    axis: (Int) -> Float,
): List<StickMove> {
    val port = portOf(controllerNumber)
    if (port == null || source != InputDevice.SOURCE_JOYSTICK) {
        return emptyList()
    }
    return listOf(
        StickMove(Stick.Dpad, axis(MotionEvent.AXIS_HAT_X), axis(MotionEvent.AXIS_HAT_Y), port),
        StickMove(Stick.Left, axis(MotionEvent.AXIS_X), axis(MotionEvent.AXIS_Y), port),
        StickMove(Stick.Right, axis(MotionEvent.AXIS_Z), axis(MotionEvent.AXIS_RZ), port),
    )
}

/**
 * Where the stylus touches in [width] by [height] pixels, clamped to the view; a lifted stylus, or a view without
 * size, is outside the screen.
 */
fun touchPointOf(
    action: StylusAction,
    x: Float,
    y: Float,
    width: Int,
    height: Int,
): TouchPoint {
    if (action == StylusAction.UP || width <= 0 || height <= 0) {
        return OUTSIDE
    }
    return TouchPoint(normalized(x, width), normalized(y, height))
}

private fun normalized(
    position: Float,
    size: Int,
): Float = (2f * position / size - 1f).coerceIn(-1f, 1f)
