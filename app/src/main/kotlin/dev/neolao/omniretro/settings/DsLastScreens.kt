package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DsScreen
import dev.neolao.omniretro.display.dsScreenOf
import java.io.IOException

private const val KEY_PREFIX = "ds_last_screen_"

/** The screen each Nintendo DS game last showed on one screen, named by its [dev.neolao.omniretro.library.GameKey] text. */
class DsLastScreens(
    private val store: SettingsFile,
) {
    /** The screen last shown; the top one for a game never switched or a stored value that is no screen. */
    fun get(gameKey: String): DsScreen = dsScreenOf(store.get(KEY_PREFIX + gameKey))

    /** Stores the screen; false when the file cannot be written, the preference being non-critical. */
    fun set(
        gameKey: String,
        screen: DsScreen,
    ): Boolean {
        try {
            store.set(KEY_PREFIX + gameKey, screen.id)
        } catch (_: IOException) {
            return false
        }
        return true
    }
}
