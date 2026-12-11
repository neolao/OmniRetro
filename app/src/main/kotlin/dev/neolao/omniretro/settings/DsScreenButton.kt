package dev.neolao.omniretro.settings

/** The gamepad button stored as [id] that switches the screen; none for a missing or unknown one. */
fun dsScreenButtonOf(id: String?): FastForwardButton =
    FastForwardButton.entries.firstOrNull { it.id == id } ?: FastForwardButton.NONE
