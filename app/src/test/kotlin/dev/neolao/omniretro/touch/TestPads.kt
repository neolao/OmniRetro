package dev.neolao.omniretro.touch

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS

/** The GBA pad, the one the layout tests were written for. */
internal val GBA_PAD: List<TouchControl.Default> = padOf("gba")!!

/** Every pad id: the known systems and the vertical variants of the consoles that have one. */
internal val KNOWN_PADS: List<String> = KNOWN_SYSTEMS.flatMap { padIdsOf(it) }
