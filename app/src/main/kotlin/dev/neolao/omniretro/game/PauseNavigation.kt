package dev.neolao.omniretro.game

import dev.neolao.omniretro.state.StateRead

enum class SlotMode {
    Save,
    Load,
    ;

    /** Loading always asks; saving asks only over an occupied slot. */
    fun asksConfirmation(occupied: Boolean): Boolean = this == SlotMode.Load || occupied

    /** Saving fits any slot; loading needs a state that can be read. */
    fun actionable(read: StateRead?): Boolean = this == SlotMode.Save || read is StateRead.Loaded
}

/** Where the pause panel is. */
sealed interface PauseScreen {
    data object Menu : PauseScreen

    data class Grid(val mode: SlotMode) : PauseScreen

    data class Confirm(val mode: SlotMode, val slot: Int) : PauseScreen

    fun back(): PauseBack =
        when (this) {
            Menu -> PauseBack.Resume
            is Grid -> PauseBack.Show(Menu)
            is Confirm -> PauseBack.Show(Grid(mode))
        }
}

/** What Back does in the pause panel. */
sealed interface PauseBack {
    data object Resume : PauseBack

    data class Show(val screen: PauseScreen) : PauseBack
}
