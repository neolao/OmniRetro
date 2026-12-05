package dev.neolao.omniretro.save

import dev.neolao.omniretro.rom.baseName

internal const val SAVE_EXTENSION = ".srm"

/** Extension of the save state files kept next to the save RAM. */
const val STATE_EXTENSION = ".omstate"

/** The opened file's base name without its last extension; never contains a path separator. */
fun gameName(displayName: String): String {
    val name = baseName(displayName)
    val dot = name.lastIndexOf('.')
    if (dot > 0) {
        return name.substring(0, dot)
    }
    return name
}

fun saveFileName(gameName: String): String = gameName + SAVE_EXTENSION
