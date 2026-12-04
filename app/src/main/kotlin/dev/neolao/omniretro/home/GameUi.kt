package dev.neolao.omniretro.home

import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.key

/** What every game card and row needs besides the game: its star state, its cover options and its three actions: launch, star, menu. */
class GameUi(
    private val favorites: Set<GameKey>,
    val download: Boolean,
    val missing: MissingCovers,
    val onLaunch: (Game) -> Unit,
    val onToggleFavorite: (Game) -> Unit,
    val onMenu: (Game) -> Unit,
) {
    fun isFavorite(game: Game): Boolean = game.key in favorites
}
