package dev.neolao.omniretro.state

import dev.neolao.omniretro.rom.Core

/**
 * The cores whose states were seen loading from a 32-bit process into a 64-bit one and back. The others are kept
 * apart: Genesis Plus GX crashed on a state of the other width, the rest were refused or never checked.
 */
private val SHARED_ACROSS_WIDTHS =
    setOf(
        Core.MGBA,
        Core.FCEUMM,
        Core.SNES9X,
        Core.GAMBATTE,
        Core.PROSYSTEM,
        Core.MEDNAFEN_PCE_FAST,
        Core.MEDNAFEN_NGP,
        Core.MEDNAFEN_WSWAN,
        Core.MUPEN64PLUS_NEXT,
    )

/** The core id written in the states of [core]: a state is only loaded by the owner that wrote it. */
fun stateOwnerOf(
    core: Core,
    is64Bit: Boolean,
): String {
    if (is64Bit || core in SHARED_ACROSS_WIDTHS) {
        return core.id
    }
    return core.id + "-32bit"
}
