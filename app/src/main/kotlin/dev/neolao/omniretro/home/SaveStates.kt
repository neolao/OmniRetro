package dev.neolao.omniretro.home

import dev.neolao.omniretro.library.Game

/** The six save states of a game, in the order they are shown. */
enum class StateEntry { Slot1, Slot2, Slot3, Slot4, Quick, Auto }

/** The autosave is the only state the game resumes from: deleting it changes how the game starts. */
fun StateEntry.mentionsInGameSave(): Boolean = this == StateEntry.Auto

sealed interface StateContent {
    class Filled(
        val png: ByteArray,
        val date: String,
    ) : StateContent

    data object Empty : StateContent

    data object Unreadable : StateContent

    /** Written by another built-in emulator of the console, named [coreName]. */
    data class OtherCore(
        val coreName: String,
    ) : StateContent
}

class StateRow(
    val entry: StateEntry,
    val content: StateContent,
)

sealed interface StatesLoad {
    class Rows(
        val rows: List<StateRow>,
    ) : StatesLoad

    /** The save folder cannot be reached: no state is listed. */
    data object Unreachable : StatesLoad
}

/** Where the Save states screen reads a game's states and deletes one; both run off the main thread. */
interface GameStatesSource {
    suspend fun load(game: Game): StatesLoad

    /** True when the state is gone (deleted or already missing). */
    suspend fun delete(
        game: Game,
        entry: StateEntry,
    ): Boolean
}
