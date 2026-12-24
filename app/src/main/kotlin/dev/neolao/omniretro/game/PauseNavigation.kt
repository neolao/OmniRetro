package dev.neolao.omniretro.game

import dev.neolao.omniretro.state.StateListing

enum class SlotMode {
    Save,
    Load,
    ;

    /** Loading always asks; saving asks only over an occupied slot. */
    fun asksConfirmation(occupied: Boolean): Boolean = this == SlotMode.Load || occupied

    /** Saving fits any slot; loading needs a state that can be read. */
    fun actionable(listing: StateListing?): Boolean = this == SlotMode.Save || listing is StateListing.Present
}

/** A slot holds a state when a file is there, even one that cannot be read: saving over it loses it. */
fun isOccupied(listing: StateListing?): Boolean =
    listing is StateListing.Present || listing is StateListing.Unreadable || listing is StateListing.OtherCore

/** Where the pause panel is. */
sealed interface PauseScreen {
    data object Menu : PauseScreen

    data class Grid(
        val mode: SlotMode,
    ) : PauseScreen

    data class Confirm(
        val mode: SlotMode,
        val slot: Int,
    ) : PauseScreen

    data object Display : PauseScreen

    data object ConfirmRestart : PauseScreen

    data object Profiles : PauseScreen

    data object GameOptions : PauseScreen

    data object ConfirmResetOptions : PauseScreen

    data object TouchEdit : PauseScreen

    data object ConfirmDiscard : PauseScreen

    /** [touchEditDirty] tells whether the touch editor holds changes, which Back must not lose silently. */
    fun back(touchEditDirty: Boolean = false): PauseBack =
        when (this) {
            Menu -> PauseBack.Resume
            Display, ConfirmRestart, Profiles, GameOptions -> PauseBack.Show(Menu)
            is Grid -> PauseBack.Show(Menu)
            is Confirm -> PauseBack.Show(Grid(mode))
            TouchEdit -> if (touchEditDirty) PauseBack.Show(ConfirmDiscard) else PauseBack.Show(Menu)
            ConfirmDiscard -> PauseBack.Show(TouchEdit)
            ConfirmResetOptions -> PauseBack.Show(GameOptions)
        }
}

/** What Back does in the pause panel. */
sealed interface PauseBack {
    data object Resume : PauseBack

    data class Show(
        val screen: PauseScreen,
    ) : PauseBack
}
