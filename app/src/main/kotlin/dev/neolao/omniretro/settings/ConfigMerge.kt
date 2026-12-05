package dev.neolao.omniretro.settings

import dev.neolao.omniretro.options.GameOverrides

/** One config file: the system file when [rom] is null, else the file of the game whose ROM file is called [rom] without its extension. */
data class ConfigKey(
    val system: String,
    val rom: String?,
)

data class LocalGame(
    val game: GameId,
    val overrides: GameOverrides,
)

/** The local data a first choice of the config folder may copy into it. */
data class LocalConfig(
    val systems: Map<String, SystemConfig>,
    val games: List<LocalGame>,
)

// Path separators, the characters FAT forbids (a provider may rename them) and control characters.
private val UNSAFE_NAME_CHARACTERS = Regex("[/\\\\:*?\"<>|\\u0000-\\u001f]")

/** The key of the file of [game]: its ROM file name without the extension, path and FAT-invalid characters replaced. */
fun gameKey(game: GameId): ConfigKey {
    val base = game.romName.substringBeforeLast('.', game.romName)
    return ConfigKey(game.system, base.replace(UNSAFE_NAME_CHARACTERS, "_"))
}

/**
 * What a first choice copies into the folder: the [local] systems and games with data and no file in [existing].
 * A file already in the folder wins, even one that cannot be read: it is never replaced by local data.
 */
fun copyPlan(
    existing: Set<ConfigKey>,
    local: LocalConfig,
): LocalConfig {
    val systems = local.systems.filter { (system, config) -> !config.isEmpty && ConfigKey(system, null) !in existing }
    val games = local.games.filter { gameKey(it.game) !in existing && it.overrides != GameOverrides.NONE }
    return LocalConfig(systems, games)
}
