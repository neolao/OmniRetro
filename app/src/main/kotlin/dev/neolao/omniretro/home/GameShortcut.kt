package dev.neolao.omniretro.home

import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.library.parseCrc
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS

const val ACTION_PLAY_GAME = "dev.neolao.omniretro.action.PLAY_GAME"

const val SHORTCUT_EXTRA_SYSTEM = "dev.neolao.omniretro.extra.SYSTEM"

/** CRC32, 8 hex digits. */
const val SHORTCUT_EXTRA_CRC = "dev.neolao.omniretro.extra.CRC"

/** The game a shortcut intent's [system] and [crc] extras name; null when one is missing, unknown or malformed. */
fun shortcutKeyOf(
    system: String?,
    crc: String?,
): GameKey? {
    if (system == null || crc == null) {
        return null
    }
    if (system !in KNOWN_SYSTEMS) {
        return null
    }
    val value = parseCrc(crc)
    if (value == null) {
        return null
    }
    return GameKey(system, value)
}

sealed interface ShortcutLookup {
    data class Found(
        val game: Game,
    ) : ShortcutLookup

    /** The index may still be missing the game: no scan has finished since the shortcut was opened. */
    data object Wait : ShortcutLookup

    data object Gone : ShortcutLookup
}

/** [scansBefore] is [LibraryState.completedScans] when the shortcut was opened. */
fun lookupShortcutGame(
    key: GameKey,
    state: LibraryState,
    scansBefore: Int,
): ShortcutLookup {
    val game = state.games.firstOrNull { it.key == key }
    if (game != null) {
        return ShortcutLookup.Found(game)
    }
    if (!state.loaded || state.completedScans <= scansBefore) {
        return ShortcutLookup.Wait
    }
    return ShortcutLookup.Gone
}
