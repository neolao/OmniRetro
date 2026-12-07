package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.defaultDisplayOf
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.share.MadeOn
import java.io.IOException

/** Where the per-system and per-game settings live: app storage, the folder the user chose, or a chosen folder that cannot be reached. */
sealed interface ConfigRoot {
    data object AppStorage : ConfigRoot

    data class Chosen(
        val folder: Folder,
        val displayName: String,
    ) : ConfigRoot

    /** Never replaced by app storage: settings written there would drift from the folder. */
    data object Unavailable : ConfigRoot
}

/**
 * The root for the stored folder [storedUri]: app storage when none was chosen, else the folder opened by
 * [openChosen] (which throws [IOException] when its root cannot be queried). [permitted] tells whether the app still
 * holds read and write access to it.
 */
fun resolveConfigRoot(
    storedUri: String?,
    permitted: Boolean,
    openChosen: (String) -> ConfigRoot.Chosen,
): ConfigRoot {
    if (storedUri == null) {
        return ConfigRoot.AppStorage
    }
    if (!permitted) {
        return ConfigRoot.Unavailable
    }
    try {
        return openChosen(storedUri)
    } catch (e: IOException) {
        return ConfigRoot.Unavailable
    }
}

/** The store to use for [root]: [local] for app storage, else the folder, which is unreachable when [root] is. */
fun configStoreOf(
    root: ConfigRoot,
    local: ConfigStore,
    madeOn: MadeOn,
): ConfigStore {
    if (root is ConfigRoot.AppStorage) {
        return local
    }
    if (root is ConfigRoot.Chosen) {
        return FolderConfigStore(root.folder, madeOn)
    }
    return FolderConfigStore(null, madeOn)
}

/**
 * The local data a first choice of the folder may copy: the systems with core option values or a display other
 * than the default, and the library [games] (one per key) that have overrides, named by their ROM file.
 */
fun localConfigOf(
    systems: List<String>,
    values: (String) -> Map<String, String>,
    display: (String) -> DisplaySettings,
    games: List<Game>,
    overridesOf: (String) -> GameOverrides,
    coreOf: (String) -> String?,
): LocalConfig {
    val configs = LinkedHashMap<String, SystemConfig>()
    for (system in systems) {
        val shown = display(system)
        val config = SystemConfig(values(system), shown.takeIf { it != defaultDisplayOf(system) })
        if (!config.isEmpty) {
            configs[system] = config
        }
    }
    val entries = ArrayList<LocalGame>()
    for (game in games.distinctBy { it.key }) {
        val overrides = overridesOf(game.key.text)
        if (overrides != GameOverrides.NONE) {
            val id = GameId(game.system, game.key.text, game.fileName, game.title, coreOf(game.system).orEmpty())
            entries.add(LocalGame(id, overrides))
        }
    }
    return LocalConfig(configs, entries)
}

/** What a game starts with: the system's option values and display, the game's overrides, and whether the store was reached. */
data class GameStart(
    val values: Map<String, String>,
    val systemDisplay: DisplaySettings,
    val overrides: GameOverrides,
    val reached: Boolean,
)

/** The settings [game] starts with from [store]; the core defaults and the default display when any read is unreachable. */
suspend fun loadGameStart(
    store: ConfigStore,
    game: GameId,
): GameStart {
    val values = store.systemValues(game.system)
    val display = store.systemDisplay(game.system)
    val overrides = store.game(game)
    if (values is ConfigResult.Ready && display is ConfigResult.Ready && overrides is ConfigResult.Ready) {
        return GameStart(values.value, display.value, overrides.value, true)
    }
    return GameStart(emptyMap(), defaultDisplayOf(game.system), GameOverrides.NONE, false)
}
