package dev.neolao.omniretro.gamepad

import android.view.KeyEvent

/** The pad a device name designates: trimmed, and null when the device has no usable name. */
fun padNameOf(deviceName: String?): String? {
    val name = deviceName?.trim()
    if (name.isNullOrEmpty()) {
        return null
    }
    return name
}

/** The pad being edited: the one that pressed last, else the first of the [connected] pads. */
fun editedPad(
    lastPressed: String?,
    connected: List<String>,
): String? {
    if (lastPressed != null) {
        return lastPressed
    }
    return connected.firstOrNull()
}

private val NAVIGATION_KEYS =
    setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BACK,
    )

/**
 * True when a gamepad key, on the gamepad screen, only tells which pad is used: the D-pad, A and B keep moving,
 * selecting and going back, and any other button must not reach the app's shortcuts or Android's fallback keys.
 */
fun onlyPicksPad(keyCode: Int): Boolean = keyCode !in NAVIGATION_KEYS
