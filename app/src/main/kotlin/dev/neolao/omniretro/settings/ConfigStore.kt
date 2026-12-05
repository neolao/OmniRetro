package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.options.GameOverrides
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** The outcome of a [ConfigStore] operation: the value, or the config folder could not be used. */
sealed interface ConfigResult<out T> {
    data class Ready<T>(
        val value: T,
    ) : ConfigResult<T>

    /** The config folder is not available or failed; [cause] is null when it is not even available. Nothing is written elsewhere. */
    data class Unreachable(
        val cause: IOException?,
    ) : ConfigResult<Nothing>
}

/** A game as the config stores know it: [key] names it in the local store, [romName] (the ROM file name) in the config folder. */
data class GameId(
    val system: String,
    val key: String,
    val romName: String,
    val name: String,
    val core: String,
)

/**
 * Where the per-system and per-game settings live: core option values and picture settings of a system, overrides of
 * a game. The core option catalog is device and core data and stays in [CoreOptionsStore] either way.
 */
interface ConfigStore {
    suspend fun systemValues(system: String): ConfigResult<Map<String, String>>

    /** Sets the system's value of [key]; a null [value] goes back to the core default. */
    suspend fun setSystemValue(
        system: String,
        key: String,
        value: String?,
    ): ConfigResult<Unit>

    suspend fun systemDisplay(system: String): ConfigResult<DisplaySettings>

    suspend fun setSystemDisplay(
        system: String,
        value: DisplaySettings,
    ): ConfigResult<Unit>

    suspend fun game(game: GameId): ConfigResult<GameOverrides>

    suspend fun changeGame(
        game: GameId,
        edit: (GameOverrides) -> GameOverrides,
    ): ConfigResult<Unit>

    /** Takes back every override of the game, core and display. */
    suspend fun resetGame(game: GameId): ConfigResult<Unit>
}

/** Today's behaviour: the settings file, and the display functions of [Settings], read and written off the main thread. Always ready. */
class LocalConfigStore(
    private val options: CoreOptionsStore,
    private val display: (String) -> DisplaySettings,
    private val setDisplay: (String, DisplaySettings) -> Unit,
) : ConfigStore {
    override suspend fun systemValues(system: String) = io { ConfigResult.Ready(options.systemValues(system)) }

    override suspend fun setSystemValue(
        system: String,
        key: String,
        value: String?,
    ): ConfigResult<Unit> =
        io {
            options.setSystemValue(system, key, value)
            ConfigResult.Ready(Unit)
        }

    override suspend fun systemDisplay(system: String) = io { ConfigResult.Ready(display(system)) }

    override suspend fun setSystemDisplay(
        system: String,
        value: DisplaySettings,
    ): ConfigResult<Unit> =
        io {
            setDisplay(system, value)
            ConfigResult.Ready(Unit)
        }

    override suspend fun game(game: GameId) = io { ConfigResult.Ready(options.game(game.key)) }

    override suspend fun changeGame(
        game: GameId,
        edit: (GameOverrides) -> GameOverrides,
    ): ConfigResult<Unit> =
        io {
            options.changeGame(game.key, edit)
            ConfigResult.Ready(Unit)
        }

    override suspend fun resetGame(game: GameId): ConfigResult<Unit> =
        io {
            options.resetGame(game.key)
            ConfigResult.Ready(Unit)
        }
}

private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }
