package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.SaveSession
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.saveLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

private const val SERIALIZE_TIMEOUT_MS = 5_000L

/**
 * Takes a value from the core: its serialize calls block and ignore cancellation, so [read] runs in its
 * own scope and the wait times out; null when the core did not answer in time.
 */
internal suspend fun <T : Any> readFromCore(read: suspend () -> T): T? {
    val pending = CoroutineScope(Dispatchers.IO).async { read() }
    val value = withTimeoutOrNull(SERIALIZE_TIMEOUT_MS) { pending.await() }
    if (value == null) {
        pending.cancel()
    }
    return value
}

/** What the game screen must show after a save. */
sealed interface SaveOutcome {
    /** Nothing to show: saved, unchanged, or not saving at all. */
    data object Saved : SaveOutcome

    data class ShowWriteFailed(
        val cause: Exception,
    ) : SaveOutcome

    /** The save was changed elsewhere; only the first one of the session is shown. */
    data object ShowConflict : SaveOutcome

    /** The save could not be backed up before being written: it was kept and the progress set aside; shown once. */
    data object ShowBackupFailed : SaveOutcome

    /** The game erased the loaded save during the wipe window: the original is kept and the blank bytes were not written. */
    data class ShowWiped(
        val fileSize: Int,
        val coreSize: Int,
    ) : SaveOutcome
}

/** What one [GameSaves.save] did, with the [saveRam] it took from the core (null when it took none). */
class SaveResult(
    val outcome: SaveOutcome,
    val saveRam: ByteArray?,
)

/**
 * The saves of one game screen: the [SaveSession] and every rule around taking the save RAM from
 * the core and writing it. [name] is the save file name, [setAside] where a conflicting session's bytes go, [backups] where saves are copied before being overwritten.
 */
class GameSaves(
    private val name: String,
    private val setAside: Folder,
    private val backups: Folder,
) {
    private var session: SaveSession? = null
    var started = false
        private set

    private var conflictShown = false
    private var loaded: ByteArray? = null

    // Read under the save lock by a save, set from the main thread.
    @Volatile
    private var wipeWindowOpen = false

    /** Saves go to [folder]; [loaded] is the save read from it, if any. */
    fun start(
        folder: Folder,
        loaded: ByteArray?,
    ) {
        this.loaded = loaded
        session = SaveSession(folder, name, loaded, setAside, backups)
    }

    /** Nothing is read from or written to any folder. */
    fun playWithoutSaving() {
        session = null
    }

    /** The save of the folder must not be written again this game: progress goes to the set-aside folder. */
    fun keepOriginal() {
        session?.keepOriginal()
        wipeWindowOpen = false
    }

    /** From now on, a save of bytes the game wiped is never written over the original, until [closeWipeWindow]. */
    fun openWipeWindow() {
        wipeWindowOpen = true
    }

    fun closeWipeWindow() {
        wipeWindowOpen = false
    }

    /** The core rendered a frame: its save RAM is now worth taking. */
    fun markStarted() {
        started = true
    }

    /** Carries the session on in [folder]; false when there is no session to carry. */
    fun moveTo(folder: Folder): Boolean {
        val current = session
        if (current == null) {
            return false
        }
        session = current.movedTo(folder)
        return true
    }

    /** Takes the save RAM from [readSram] and writes it, whatever the main thread does meanwhile. */
    suspend fun save(readSram: suspend () -> ByteArray): SaveResult {
        val current = session
        if (current == null || !started) {
            return SaveResult(SaveOutcome.Saved, null)
        }
        // Not cancellable: the activity may be destroyed while the save is being taken.
        return withContext(NonCancellable) {
            saveLock.withLock { serializeAndWrite(current, readSram) }
        }
    }

    private suspend fun serializeAndWrite(
        current: SaveSession,
        readSram: suspend () -> ByteArray,
    ): SaveResult {
        val sram: ByteArray?
        try {
            sram = readFromCore(readSram)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SaveResult(SaveOutcome.ShowWriteFailed(e), null)
        }
        if (sram == null) {
            val timeout = IOException("Timed out reading the save memory from the core")
            return SaveResult(SaveOutcome.ShowWriteFailed(timeout), null)
        }
        val wiped = wipedOutcome(sram)
        if (wiped != null) {
            return SaveResult(wiped, sram)
        }
        try {
            val result = withContext(Dispatchers.IO) { current.save(sram) }
            return SaveResult(outcomeOf(result), sram)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SaveResult(SaveOutcome.ShowWriteFailed(e), sram)
        }
    }

    /** Keeps the original and reports the wipe when [sram] is blank while the wipe window is open; else null. */
    private fun wipedOutcome(sram: ByteArray): SaveOutcome? {
        val original = loaded
        if (!wipeWindowOpen || original == null || !gameErased(original, sram)) {
            return null
        }
        keepOriginal()
        return SaveOutcome.ShowWiped(original.size, sram.size)
    }

    private fun outcomeOf(result: SaveWrite): SaveOutcome {
        if (result is SaveWrite.Failed) {
            return SaveOutcome.ShowWriteFailed(result.cause)
        }
        if (result == SaveWrite.BackupFailed) {
            return SaveOutcome.ShowBackupFailed
        }
        if (result == SaveWrite.Conflict && !conflictShown && session?.originalKept != true) {
            conflictShown = true
            return SaveOutcome.ShowConflict
        }
        return SaveOutcome.Saved
    }
}
