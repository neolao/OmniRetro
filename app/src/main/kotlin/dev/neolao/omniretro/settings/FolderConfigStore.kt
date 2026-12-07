package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.defaultDisplayOf
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.save.writeSave
import dev.neolao.omniretro.share.GameConfig
import dev.neolao.omniretro.share.MadeOn
import dev.neolao.omniretro.share.decodeConfig
import dev.neolao.omniretro.share.encodeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

private const val SYSTEMS = "systems"
private const val GAMES = "games"

/**
 * The settings kept in the config folder [root] (null when there is none available): `systems/<system>.json` and
 * `games/<system>/<rom file name without extension>.json`, the latter in the format of a shared game config, made on
 * [madeOn]. Every call reads the files fresh, so a file another device changed is what the next read gives; the folder
 * is never replaced by local data, an unusable one gives [ConfigResult.Unreachable].
 *
 * Files are written like saves (temp, complete, rename) under the save lock, which is also held across processes:
 * a game process and the settings screen change the same files. A file that cannot be read as a config reads as empty;
 * a change then replaces it, as the rest of the file is lost anyway. Names that are not exactly the expected
 * one (Syncthing conflict copies, scratch files) are never read.
 */
class FolderConfigStore(
    private val root: Folder?,
    private val madeOn: MadeOn,
) : ConfigStore {
    override suspend fun systemValues(system: String) = inFolder { loadSystem(it, system).values }

    override suspend fun setSystemValue(
        system: String,
        key: String,
        value: String?,
    ) = inFolder {
        val current = loadSystem(it, system)
        val values = current.values.toMutableMap()
        if (value == null) {
            values.remove(key)
        } else {
            values[key] = value
        }
        storeSystem(it, system, current.copy(values = values))
    }

    override suspend fun systemDisplay(system: String) =
        inFolder { loadSystem(it, system).display ?: defaultDisplayOf(system) }

    override suspend fun setSystemDisplay(
        system: String,
        value: DisplaySettings,
    ) = inFolder { storeSystem(it, system, loadSystem(it, system).copy(display = value)) }

    override suspend fun game(game: GameId) = inFolder { loadGame(it, game) }

    override suspend fun changeGame(
        game: GameId,
        edit: (GameOverrides) -> GameOverrides,
    ) = inFolder { storeGame(it, game, edit(loadGame(it, game))) }

    override suspend fun resetGame(game: GameId) =
        inFolder {
            val dir = gamesFolder(it, game.system, create = false)
            if (dir != null) {
                val entry = dir.find(fileName(game))
                if (entry != null) {
                    dir.delete(entry)
                }
            }
        }

    /**
     * First choice of the folder: copies the [local] data that has no file in the folder, leaves every file already
     * there as it is. Gives the number of files written.
     */
    suspend fun adopt(local: LocalConfig): ConfigResult<Int> =
        inFolder {
            val plan = copyPlan(existingKeys(it, local), local)
            for ((system, config) in plan.systems) {
                storeSystem(it, system, config)
            }
            for (entry in plan.games) {
                storeGame(it, entry.game, entry.overrides)
            }
            plan.systems.size + plan.games.size
        }

    private suspend fun <T> inFolder(block: (Folder) -> T): ConfigResult<T> {
        val folder = root
        if (folder == null) {
            return ConfigResult.Unreachable(null)
        }
        return saveLock.withLock {
            withContext(Dispatchers.IO) {
                try {
                    ConfigResult.Ready(block(folder))
                } catch (e: IOException) {
                    ConfigResult.Unreachable(e)
                }
            }
        }
    }

    private fun fileName(game: GameId): String = configFileName(gameKey(game).rom.orEmpty())

    private fun loadSystem(
        folder: Folder,
        system: String,
    ): SystemConfig {
        val dir = folder.subfolder(SYSTEMS, create = false)
        if (dir == null) {
            return SystemConfig.EMPTY
        }
        val text = readText(dir, configFileName(system))
        if (text == null) {
            return SystemConfig.EMPTY
        }
        return decodeSystemConfig(system, text) ?: SystemConfig.EMPTY
    }

    private fun storeSystem(
        folder: Folder,
        system: String,
        config: SystemConfig,
    ) {
        val dir = folder.subfolder(SYSTEMS, create = true)
        if (dir == null) {
            throw IOException("Cannot create $SYSTEMS")
        }
        writeText(dir, configFileName(system), encodeSystemConfig(system, config))
    }

    private fun gamesFolder(
        folder: Folder,
        system: String,
        create: Boolean,
    ): Folder? {
        val games = folder.subfolder(GAMES, create)
        if (games == null) {
            return null
        }
        return games.subfolder(system, create)
    }

    private fun loadGame(
        folder: Folder,
        game: GameId,
    ): GameOverrides {
        val dir = gamesFolder(folder, game.system, create = false)
        if (dir == null) {
            return GameOverrides.NONE
        }
        val text = readText(dir, fileName(game))
        if (text == null) {
            return GameOverrides.NONE
        }
        val config = decodeConfig(text)
        if (config == null) {
            return GameOverrides.NONE
        }
        return config.overrides
    }

    private fun storeGame(
        folder: Folder,
        game: GameId,
        overrides: GameOverrides,
    ) {
        val dir = gamesFolder(folder, game.system, create = true)
        if (dir == null) {
            throw IOException("Cannot create the folder of ${game.system}")
        }
        val config = GameConfig(game.system, game.core, game.name, game.key, madeOn, overrides)
        writeText(dir, fileName(game), encodeConfig(config))
    }

    /** The config files of the systems and games of [local] already in the folder. */
    private fun existingKeys(
        folder: Folder,
        local: LocalConfig,
    ): Set<ConfigKey> {
        val keys = mutableSetOf<ConfigKey>()
        val systems = folder.subfolder(SYSTEMS, create = false)
        if (systems != null) {
            for (name in systems.names().filter(::isConfigName)) {
                keys.add(ConfigKey(name.removeSuffix(".json"), null))
            }
        }
        for (system in local.games.map { it.game.system }.distinct()) {
            val dir = gamesFolder(folder, system, create = false)
            if (dir != null) {
                for (name in dir.names().filter(::isConfigName)) {
                    keys.add(ConfigKey(system, name.removeSuffix(".json")))
                }
            }
        }
        return keys
    }

    /** The text of the file [name], or null when absent; an existing file that cannot be read is an [IOException]. */
    private fun readText(
        dir: Folder,
        name: String,
    ): String? {
        val read = readSave(dir, name)
        if (read is SaveRead.Unreadable) {
            throw read.cause
        }
        if (read is SaveRead.Loaded) {
            return String(read.bytes, Charsets.UTF_8)
        }
        return null
    }

    private fun writeText(
        dir: Folder,
        name: String,
        text: String,
    ) {
        val result = writeSave(dir, name, text.toByteArray(Charsets.UTF_8))
        if (result is SaveWrite.Failed) {
            throw result.cause
        }
    }
}
