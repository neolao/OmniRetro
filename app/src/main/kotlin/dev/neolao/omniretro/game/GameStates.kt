package dev.neolao.omniretro.game

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.state.StateFile
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateListing
import dev.neolao.omniretro.state.StateRead
import dev.neolao.omniretro.state.checkedCore
import dev.neolao.omniretro.state.listSlots
import dev.neolao.omniretro.state.listState
import dev.neolao.omniretro.state.readState
import dev.neolao.omniretro.state.saveRamHash
import dev.neolao.omniretro.state.writeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

sealed interface StateSaving {
    data object Saved : StateSaving

    /** Nothing was asked to be written. */
    data object Skipped : StateSaving

    /** The game is played without a save folder. */
    data object Unavailable : StateSaving

    data class Failed(
        val cause: Exception,
    ) : StateSaving
}

sealed interface StateLoading {
    class Loaded(
        val state: ByteArray,
        /** The disc that was in the drive, null when the state holds none. */
        val disc: Int?,
    ) : StateLoading

    data object Missing : StateLoading

    data class Unreadable(
        val cause: Exception,
    ) : StateLoading

    data object Unavailable : StateLoading
}

/**
 * The save states of one game screen: they go to the same folder as the save RAM. [coreId] is the core
 * that takes them; a state of another core is never loaded. [clock] gives epoch milliseconds.
 */
class GameStates(
    private val gameName: String,
    private val coreId: String,
    private val serializeTimeoutMs: Long = SERIALIZE_TIMEOUT_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var folder: Folder? = null
    private var srmAtStart: ByteArray? = null

    /** False when the game is played without a save folder. */
    val available: Boolean
        get() = folder != null

    /** States go to [folder]; [savedRam] is the save RAM the game starts from, if any. */
    fun start(
        folder: Folder,
        savedRam: ByteArray?,
    ) {
        this.folder = folder
        srmAtStart = hashOrNull(savedRam)
    }

    /** States are unavailable. */
    fun playWithoutSaving() {
        folder = null
    }

    /** Carries the states on in [other]; ignored when there is no folder. */
    fun moveTo(other: Folder) {
        if (folder != null) {
            folder = other
        }
    }

    /**
     * Takes the state from [readState] and writes it as [kind] with [png], whatever the main thread does
     * meanwhile. [saveRamNow] is the save RAM at this moment and [disc] the disc in the drive, null for a game of one disc.
     */
    suspend fun write(
        kind: StateKind,
        png: ByteArray,
        saveRamNow: ByteArray?,
        disc: Int?,
        readState: suspend () -> ByteArray?,
    ): StateSaving {
        val target = folder
        if (target == null) {
            return StateSaving.Unavailable
        }
        // Not cancellable: the activity may be destroyed while the state is being taken.
        return withContext(NonCancellable) { takeAndWrite(target, kind, png, saveRamNow, disc, readState) }
    }

    /** The autosave, without screenshot; nothing happens unless [enabled]. */
    suspend fun autosave(
        enabled: Boolean,
        saveRamNow: ByteArray?,
        disc: Int?,
        readState: suspend () -> ByteArray?,
    ): StateSaving {
        if (!enabled) {
            return StateSaving.Skipped
        }
        return write(StateKind.Auto, ByteArray(0), saveRamNow, disc, readState)
    }

    private suspend fun takeAndWrite(
        target: Folder,
        kind: StateKind,
        png: ByteArray,
        saveRamNow: ByteArray?,
        disc: Int?,
        readState: suspend () -> ByteArray?,
    ): StateSaving {
        try {
            val state = readFromCore(serializeTimeoutMs, readState)
            if (state == null) {
                return StateSaving.Failed(IOException("Timed out reading the state from the core"))
            }
            val file = StateFile(coreId, clock(), srmAtStart, hashOrNull(saveRamNow), png, state, disc)
            val result =
                withContext(Dispatchers.IO) { saveLock.withLock { writeState(target, gameName, kind, file) } }
            if (result is SaveWrite.Failed) {
                return StateSaving.Failed(result.cause)
            }
            return StateSaving.Saved
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return StateSaving.Failed(e)
        }
    }

    /** The state [kind] as stored, [StateRead.OtherCore] or unreadable when another core wrote it; null without a folder. */
    suspend fun read(kind: StateKind): StateRead? {
        val source = folder
        if (source == null) {
            return null
        }
        val read = withContext(Dispatchers.IO) { saveLock.withLock { readState(source, gameName, kind) } }
        return checkedCore(read, coreId)
    }

    /** The state [kind] as a list shows it, without the emulator state; null without a folder. */
    suspend fun listing(kind: StateKind): StateListing? {
        val source = folder
        if (source == null) {
            return null
        }
        return withContext(Dispatchers.IO) { saveLock.withLock { listState(source, gameName, kind, coreId) } }
    }

    /** The numbered slots in order, without their emulator states; null without a folder. */
    suspend fun slots(): List<StateListing>? {
        val source = folder
        if (source == null) {
            return null
        }
        return withContext(Dispatchers.IO) { saveLock.withLock { listSlots(source, gameName, coreId) } }
    }

    suspend fun load(kind: StateKind): StateLoading {
        val read = read(kind)
        return when (read) {
            null -> StateLoading.Unavailable
            StateRead.Missing -> StateLoading.Missing
            is StateRead.Unreadable -> StateLoading.Unreadable(read.cause)
            is StateRead.OtherCore -> StateLoading.Unreadable(IOException("State of another core, ${read.coreName}"))
            is StateRead.Loaded -> StateLoading.Loaded(read.file.state, read.file.disc)
        }
    }
}

/** No hash when there is no save RAM. */
private fun hashOrNull(bytes: ByteArray?): ByteArray? {
    if (bytes == null || bytes.isEmpty()) {
        return null
    }
    return saveRamHash(bytes)
}
