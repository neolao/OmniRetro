package dev.neolao.omniretro.settings

/** The gamepad button stored as [id] that switches the screen; none for a missing or unknown one. */
fun dsScreenButtonOf(id: String?): FastForwardButton =
    FastForwardButton.entries.firstOrNull { it.id == id } ?: FastForwardButton.NONE

/** Whether the screen button and the fast forward button are the same real button; none never clashes. */
fun buttonsClash(
    screen: FastForwardButton,
    fastForward: FastForwardButton,
): Boolean {
    if (screen == FastForwardButton.NONE) {
        return false
    }
    return screen == fastForward
}
