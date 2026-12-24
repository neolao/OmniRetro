package dev.neolao.omniretro

import android.content.Context
import android.os.Process
import dev.neolao.omniretro.home.GameStatesSource
import dev.neolao.omniretro.home.StateContent
import dev.neolao.omniretro.home.StateEntry
import dev.neolao.omniretro.home.StateRow
import dev.neolao.omniretro.home.StatesLoad
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.save.StateDeletion
import dev.neolao.omniretro.save.StatesOpening
import dev.neolao.omniretro.save.openStatesFolder
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.settings.saveRoot
import dev.neolao.omniretro.state.deleteState
import dev.neolao.omniretro.state.listStates
import dev.neolao.omniretro.state.stateOwnerOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads and deletes a game's save states in the save folder, on the IO dispatcher under the save lock. */
class LibraryStates(
    private val context: Context,
) : GameStatesSource {
    override suspend fun load(game: Game): StatesLoad {
        val core = Settings(context).chosenCore(game.system)
        if (core == null) {
            return StatesLoad.Unreachable
        }
        return withContext(Dispatchers.IO) {
            saveLock.withLock {
                when (val opening = openStatesFolder(saveRoot(context), game.system)) {
                    is StatesOpening.Unreachable -> StatesLoad.Unreachable
                    StatesOpening.NoStates ->
                        StatesLoad.Rows(
                            StateEntry.entries.map { StateRow(it, StateContent.Empty) },
                        )
                    is StatesOpening.Ready -> {
                        val listed =
                            listStates(opening.folder, game.saveBaseName(), stateOwnerOf(core, Process.is64Bit()))
                        StatesLoad.Rows(stateRows(listed) { formatTakenAt(it) })
                    }
                }
            }
        }
    }

    override suspend fun delete(
        game: Game,
        entry: StateEntry,
    ): Boolean =
        withContext(Dispatchers.IO) {
            saveLock.withLock {
                when (val opening = openStatesFolder(saveRoot(context), game.system)) {
                    is StatesOpening.Unreachable -> false
                    StatesOpening.NoStates -> true
                    is StatesOpening.Ready -> {
                        val result = deleteState(opening.folder, game.saveBaseName(), entry.kind())
                        result == StateDeletion.Deleted || result == StateDeletion.Missing
                    }
                }
            }
        }
}
