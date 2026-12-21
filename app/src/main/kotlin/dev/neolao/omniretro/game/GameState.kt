package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.state.StateFile

internal sealed interface GameState {
    data object Loading : GameState

    data object Running : GameState

    /** The pause panel is open and the emulation is stopped. */
    data object Paused : GameState

    /** The autosave and the save RAM differ: the player picks which progress to play on, [loaded] being the save RAM. */
    data class ChooseProgress(
        val autosave: StateFile,
        val saveModified: Long?,
        val loaded: ByteArray?,
    ) : GameState

    /** No save but a valid DeSmuME `.dsv` in [saves]: the player decides whether to convert it to [raw]. */
    class ConvertDsv(
        val saves: Folder,
        val raw: ByteArray,
    ) : GameState

    data object Error : GameState

    /** The existing save cannot be read: play without saving, or go back. */
    data object SaveUnreadable : GameState

    /** The save could not be written: retry, choose another folder, or quit and lose it. */
    data object SaveWriteFailed : GameState

    /** The chosen save folder cannot be reached: choose it again, play without saving, or go back. */
    data object FolderUnavailable : GameState

    /** The save was changed on another device: it was kept and the session's progress set aside. */
    data object SaveConflict : GameState

    data object SaveBackupFailed : GameState

    /** The emulator did not take the loaded save ([wiped] false) or the game erased it: the original file is kept. */
    data class SaveRejected(
        val wiped: Boolean,
        val fileSize: Int,
        val coreSize: Int,
    ) : GameState
}

/** Why a save was rejected, which picks the text shown. */
internal enum class SaveRejectionReason { WIPED, TOO_LARGE, CHANGED }

/** The game erased the save, the file is larger than the core memory, or the core changed it when reading it. */
internal fun GameState.SaveRejected.reason(): SaveRejectionReason {
    if (wiped) {
        return SaveRejectionReason.WIPED
    }
    if (fileSize > coreSize) {
        return SaveRejectionReason.TOO_LARGE
    }
    return SaveRejectionReason.CHANGED
}

/** Only a running game reads the gamepad: in every other state the keys and sticks drive the screen shown. */
internal fun GameState.forwardsToCore(): Boolean = this == GameState.Running

/** The game stops reading the pad: the core must not keep a button or a stick held from before. */
internal fun releasesPad(
    from: GameState,
    to: GameState,
): Boolean = from.forwardsToCore() && !to.forwardsToCore()

/** The engine renders and plays only for the game itself and while it loads; every screen that replaces it freezes it. */
internal fun GameState.runsEngine(): Boolean = this == GameState.Running || this == GameState.Loading
