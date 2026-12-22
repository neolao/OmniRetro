package dev.neolao.omniretro.sync

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow

/** Keeps the saves and save states current with the other devices of the player; only a build that has such a service gives one (ADR 044). */
interface SaveSync {
    /** What the library tells the player: a sync before a game, a failure, a conflict; null when there is nothing to say. */
    val notice: StateFlow<String?>

    /** Fetches the newer saves of the game about to start; returns after a while whatever happens, so the game always starts. */
    suspend fun beforeGame(
        system: String,
        saveBaseName: String,
    )

    /** Syncs every save in the background. */
    fun syncAll()

    /** String resource id of the settings group title; [Settings] draws its content. */
    val settingsTitle: Int

    @Composable
    fun Settings()
}
