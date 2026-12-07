package dev.neolao.omniretro.bios

import java.io.File

/** The libretro system directory under [filesDir]: where the cores look for BIOS files and where they are copied. */
fun systemDirectory(filesDir: File): File = File(filesDir, "system")
