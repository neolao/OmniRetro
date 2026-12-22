package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.AppSaveData
import dev.neolao.omniretro.save.GameSaveSession
import dev.neolao.omniretro.save.SaveDataSession
import dev.neolao.omniretro.save.SaveSession
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.saveLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

internal const val SERIALIZE_TIMEOUT_MS = 5_000L

/** Takes a value from the core: null when [read] gives none or does not answer within [timeoutMillis]. */
internal suspend fun <T : Any> readFromCore(
    timeoutMillis: Long = SERIALIZE_TIMEOUT_MS,
    read: suspend () -> T?,
): T? = withTimeoutOrNull(timeoutMillis) { read() }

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

    /** The game erased the loaded save in the wipe window: the original is kept, the blank bytes are not written. */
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
 * The saves of one game screen: the [GameSaveSession] and every rule around taking the save RAM from
 * the core and writing it. [name] is the save file name, [setAside] where a conflicting session's bytes go,
 * [backups] where saves are copied before being overwritten. A core read that gives nothing within
 * [serializeTimeoutMs] fails the save; an empty read (a game without save RAM) writes nothing and succeeds.
 */
class GameSaves(
    private val name: String,
    private val setAside: Folder,
    private val backups: Folder,
    private val serializeTimeoutMs: Long = SERIALIZE_TIMEOUT_MS,
) {
    private var session: GameSaveSession? = null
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

    /** [start] for a game whose saves are folders, those of [app]; the session, which also tells what the game holds now. */
    fun startSaveData(
        game: String,
        folder: Folder,
        app: AppSaveData,
    ): SaveDataSession {
        val started = SaveDataSession(game, app, folder, setAside, backups)
        session = started
        return started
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
    suspend fun save(readSram: suspend () -> ByteArray?): SaveResult {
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
        current: GameSaveSession,
        readSram: suspend () -> ByteArray?,
    ): SaveResult {
        val sram: ByteArray?
        try {
            sram = readFromCore(serializeTimeoutMs, readSram)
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
