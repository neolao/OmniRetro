package dev.neolao.omniretro.home

import dev.neolao.omniretro.cover.CustomCover
import dev.neolao.omniretro.cover.MissingCovers
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.key

/** What opened the menu of a game: a long press or tap, a key (Y on a gamepad, MENU on a remote), or a hold on OK. */
enum class MenuOpener { Touch, Key, HoldOk }

/** The menu of [game] that is open, and what opened it. */
data class OpenedMenu(
    val game: Game,
    val opener: MenuOpener,
)

/** What every game card and row needs besides the game: its star state, its cover options and custom covers and its three actions: launch, star, menu. */
class GameUi(
    private val favorites: Set<GameKey>,
    val download: Boolean,
    val missing: MissingCovers,
    private val customCovers: Map<GameKey, CustomCover>,
    val onLaunch: (Game) -> Unit,
    val onToggleFavorite: (Game) -> Unit,
    val onMenu: (Game, MenuOpener) -> Unit,
) {
    fun isFavorite(game: Game): Boolean = game.key in favorites

    fun customCoverOf(game: Game): CustomCover? = customCovers[game.key]
}
