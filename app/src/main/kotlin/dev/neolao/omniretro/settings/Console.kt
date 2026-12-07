package dev.neolao.omniretro.settings

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.ui.SYSTEM_NAMES

/** A playable system as the Consoles list shows it: its folder name and the string resource of its name. */
data class Console(
    val system: String,
    val nameRes: Int,
)

/** Every playable system, in [KNOWN_SYSTEMS] order, with its name. */
fun consoles(): List<Console> = KNOWN_SYSTEMS.map { Console(it, SYSTEM_NAMES.getValue(it)) }
