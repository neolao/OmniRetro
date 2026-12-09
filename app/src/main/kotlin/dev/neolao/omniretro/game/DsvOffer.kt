package dev.neolao.omniretro.game

import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.save.SaveRead

/** Only a DS game whose save is known to be missing may be offered a DeSmuME save: an unreadable save is no missing save. */
internal fun looksForDsv(
    system: String,
    read: SaveRead,
): Boolean = system == DS_SYSTEM && read == SaveRead.Missing
