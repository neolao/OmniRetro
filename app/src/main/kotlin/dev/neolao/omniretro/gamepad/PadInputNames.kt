package dev.neolao.omniretro.gamepad

import android.view.KeyEvent

/** The name a pad prints on the input [keyCode], or null for a key outside the usual gamepad ones. */
fun knownInputName(keyCode: Int): String? =
    when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "A"
        KeyEvent.KEYCODE_BUTTON_B -> "B"
        KeyEvent.KEYCODE_BUTTON_C -> "C"
        KeyEvent.KEYCODE_BUTTON_X -> "X"
        KeyEvent.KEYCODE_BUTTON_Y -> "Y"
        KeyEvent.KEYCODE_BUTTON_Z -> "Z"
        KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
        KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
        KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
        KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
        KeyEvent.KEYCODE_BUTTON_START -> "Start"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
        KeyEvent.KEYCODE_BUTTON_MODE -> "Mode"
        KeyEvent.KEYCODE_BACK -> "Back"
        else -> null
    }

/** A symbolic key name ("KEYCODE_MEDIA_PLAY") as words ("Media play"); a bare number, the name of an unknown key, becomes "Button 1234". */
fun cleanKeyName(symbolic: String): String {
    val words = symbolic.removePrefix("KEYCODE_").replace('_', ' ').lowercase()
    if (words.all { it.isDigit() }) {
        return "Button $words"
    }
    return words.replaceFirstChar { it.uppercase() }
}

/** What the player reads for the physical input [keyCode]. */
fun inputName(keyCode: Int): String = knownInputName(keyCode) ?: cleanKeyName(KeyEvent.keyCodeToString(keyCode))
