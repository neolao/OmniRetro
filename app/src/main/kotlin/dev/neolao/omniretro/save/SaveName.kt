package dev.neolao.omniretro.save

import dev.neolao.omniretro.rom.PSP_SYSTEM
import dev.neolao.omniretro.rom.SEGA_CD_SYSTEM
import dev.neolao.omniretro.rom.baseName

internal const val SAVE_EXTENSION = ".srm"

/** The backup RAM of a Sega CD, named as RetroArch does for one file per game. */
private const val CD_SAVE_EXTENSION = ".brm"

/** The save folders of a PSP game packed in one file (see [packSaveData]); only for backups and set-aside copies. */
private const val PSP_ARCHIVE_EXTENSION = ".zip"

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

/** `.srm`, or `.brm` on Sega CD. On PSP, whose saves are folders ([savesInFolders]), `.zip`: only backups and set-aside copies have it. */
fun saveFileName(
    gameName: String,
    system: String,
): String {
    val extension =
        when (system) {
            SEGA_CD_SYSTEM -> CD_SAVE_EXTENSION
            PSP_SYSTEM -> PSP_ARCHIVE_EXTENSION
            else -> SAVE_EXTENSION
        }
    return gameName + extension
}

/** Whether the emulator of [system] keeps the in-game saves itself, as folders of files, instead of a save RAM (ADR 046). */
fun savesInFolders(system: String): Boolean = system == PSP_SYSTEM

internal fun hasSaveExtension(name: String): Boolean = name.endsWith(SAVE_EXTENSION) || name.endsWith(CD_SAVE_EXTENSION)
