package dev.neolao.omniretro.gamepad

import android.view.KeyEvent
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.padIdsOf
import dev.neolao.omniretro.touch.padOf

/**
 * The console's game buttons in drawing order, without the directions: those are never remapped. A console with two
 * pads (the WonderSwan held either way) holds every button either pad uses, the core giving each its meaning.
 */
fun gameButtonsOf(system: String): List<PadButton> =
    padIdsOf(system)
        .flatMap { padOf(it).orEmpty() }
        .flatMap { it.buttons }
        .filter { keyCodeOf(it) != null }
        .distinct()

/**
 * What a pad never edited does: each game button on its own key, Pause on Back, the pause chord on Select with Start, and the shortcuts as the global
 * settings give them ([fastForward], [rewind] and [dsScreen] are their keys, null for none). A shortcut on a key
 * the console uses as a game input is none; rewind exists only for a console that [rewinds] and is none while it is
 * off ([rewindEnabled]); when it is on it takes the key it shares with fast forward, and fast forward takes the key
 * the screen switch shares with it. The DS screen role exists only when [isDs].
 */
fun defaultMapping(
    system: String,
    fastForward: Int?,
    rewind: Int?,
    dsScreen: Int?,
    rewindEnabled: Boolean,
    rewinds: Boolean,
    isDs: Boolean,
): PadMapping {
    val buttons = gameButtonsOf(system)
    val gameKeys = buttons.mapNotNull { keyCodeOf(it) }.toSet()
    val inputs = linkedMapOf<Role, Int?>()
    for (button in buttons) {
        inputs[Role.Game(button)] = keyCodeOf(button)
    }
    inputs[Role.Pause] = KeyEvent.KEYCODE_BACK

    val rewindKey = shortcutKey(rewind, gameKeys).takeIf { rewinds && rewindEnabled }
    var fastForwardKey = shortcutKey(fastForward, gameKeys)
    if (rewindKey != null && rewindKey == fastForwardKey) {
        fastForwardKey = null
    }
    inputs[Role.FastForward] = fastForwardKey
    if (rewinds) {
        inputs[Role.Rewind] = rewindKey
    }
    if (isDs) {
        var screenKey = shortcutKey(dsScreen, gameKeys)
        if (screenKey != null && screenKey == fastForwardKey) {
            screenKey = null
        }
        inputs[Role.DsScreen] = screenKey
    }
    return PadMapping(inputs, KeyEvent.KEYCODE_BUTTON_SELECT to KeyEvent.KEYCODE_BUTTON_START)
}

private fun shortcutKey(
    key: Int?,
    gameKeys: Set<Int>,
): Int? {
    if (key in gameKeys) {
        return null
    }
    return key
}
