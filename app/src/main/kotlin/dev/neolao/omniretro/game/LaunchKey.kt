package dev.neolao.omniretro.game

import java.io.File

/**
 * The text naming the played game for its per-game choices: the library key of the launch, else the ROM file name
 * (a ROM opened from outside the library, or a crash marker written before the key was kept).
 */
fun launchKey(
    libraryKey: String?,
    romPath: String,
): String {
    if (libraryKey != null) {
        return libraryKey
    }
    return File(romPath).name
}
