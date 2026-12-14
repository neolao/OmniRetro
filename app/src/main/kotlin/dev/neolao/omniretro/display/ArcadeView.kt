package dev.neolao.omniretro.display

import dev.neolao.omniretro.library.ArcadeGame
import dev.neolao.omniretro.rom.ARCADE_DEFAULT_SIZE
import dev.neolao.omniretro.rom.ARCADE_SYSTEM
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.touch.verticalPadId

/** What an arcade game means for the picture: its displayed size, its touch pad id and whether the pad keeps clear of the picture. */
data class ArcadeView(
    val gameSize: GameSize,
    val padId: String,
    val keepClear: Boolean,
)

/**
 * The view of the arcade [game]. Its size is the displayed one (already rotated for a vertical game). The platform's
 * size and the horizontal pad serve a game the list does not know.
 */
fun arcadeView(game: ArcadeGame?): ArcadeView {
    if (game == null) {
        return ArcadeView(ARCADE_DEFAULT_SIZE, ARCADE_SYSTEM, false)
    }
    val size = GameSize(game.width, game.height)
    if (game.vertical) {
        // The tall picture shrinks in portrait to leave room for the controls below it.
        return ArcadeView(size, verticalPadId(ARCADE_SYSTEM), true)
    }
    return ArcadeView(size, ARCADE_SYSTEM, false)
}
