package dev.neolao.omniretro.settings

import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.decodeCatalog
import dev.neolao.omniretro.options.decodeGameOverrides
import dev.neolao.omniretro.options.decodeValues
import dev.neolao.omniretro.options.encodeCatalog
import dev.neolao.omniretro.options.encodeGameOverrides
import dev.neolao.omniretro.options.encodeValues

private const val CATALOG_KEY = "core_catalog_v1_"
private const val VALUES_KEY = "core_values_v1_"
private const val GAME_KEY = "game_overrides_v1_"

/**
 * The core options: the catalog each core declared the last time it ran, the values the user set per system (only the
 * keys they changed) and what each game overrides, named by its [dev.neolao.omniretro.library.GameKey] text. Read
 * fresh at every call; every change is an atomic read-modify-write. A stored text that cannot be read reads as empty.
 */
class CoreOptionsStore(
    private val store: SettingsFile,
) {
    fun catalog(core: String): List<CoreOption> = decodeCatalog(store.get(CATALOG_KEY + core))

    fun saveCatalog(
        core: String,
        catalog: List<CoreOption>,
    ) = store.set(CATALOG_KEY + core, encodeCatalog(catalog))

    fun systemValues(system: String): Map<String, String> = decodeValues(store.get(VALUES_KEY + system))

    /** Sets the system's value of [key]; a null [value] goes back to the core default. */
    fun setSystemValue(
        system: String,
        key: String,
        value: String?,
    ) {
        store.update(VALUES_KEY + system) { stored ->
            val values = decodeValues(stored).toMutableMap()
            if (value == null) {
                values.remove(key)
            } else {
                values[key] = value
            }
            encodeValues(values)
        }
    }

    fun game(gameKey: String): GameOverrides = decodeGameOverrides(store.get(GAME_KEY + gameKey))

    fun changeGame(
        gameKey: String,
        edit: (GameOverrides) -> GameOverrides,
    ) {
        store.update(GAME_KEY + gameKey) { stored ->
            encodeGameOverrides(edit(decodeGameOverrides(stored)))
        }
    }

    /** Takes back every override of the game, core and display. */
    fun resetGame(gameKey: String) = store.set(GAME_KEY + gameKey, null)
}
