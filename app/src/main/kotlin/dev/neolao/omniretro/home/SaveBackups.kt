package dev.neolao.omniretro.home

import dev.neolao.omniretro.library.Game

data class BackupRow(
    val name: String,
    val date: String,
    val size: Int,
)

sealed interface BackupsLoad {
    class Rows(
        val rows: List<BackupRow>,
    ) : BackupsLoad

    /** The backups cannot be listed. */
    data object Unreachable : BackupsLoad
}

enum class RestoreOutcome { Restored, Failed, Unreachable }

/** Where the Restore previous save screen lists a game's backups and restores one; both run off the main thread. */
interface GameBackupsSource {
    suspend fun load(game: Game): BackupsLoad

    suspend fun restore(
        game: Game,
        backupName: String,
    ): RestoreOutcome
}
