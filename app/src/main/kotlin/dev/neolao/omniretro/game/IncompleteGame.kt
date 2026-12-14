package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.ARCADE_SYSTEM

/**
 * FinalBurn Neo loads a romset with missing ROMs and draws its own error screen, only logging what is missing:
 * an arcade game whose load logged an error is incomplete. Other cores fail the load themselves.
 */
fun isIncompleteGame(
    system: String,
    loadErrors: List<String>,
): Boolean = system == ARCADE_SYSTEM && loadErrors.isNotEmpty()
