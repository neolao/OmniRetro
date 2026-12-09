package dev.neolao.omniretro.game

import dev.neolao.omniretro.settings.FastForwardButton
import dev.neolao.omniretro.touch.padOf

/** [button] as a shortcut on [system]: the button itself, or none when the console's own pad uses it as a game input. */
fun shortcutButtonOn(
    system: String,
    button: FastForwardButton,
): FastForwardButton {
    val keyCode = button.keyCode
    if (keyCode == null) {
        return button
    }
    val pad = padOf(system).orEmpty()
    val usedByGame = pad.any { control -> control.buttons.any { keyCodeOf(it) == keyCode } }
    if (usedByGame) {
        return FastForwardButton.NONE
    }
    return button
}
