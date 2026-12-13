package dev.neolao.omniretro.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

private const val REWIND_STEP_MS = 100L
private const val NORMAL_FRAME_SPEED = 1

/** What the rewind needs of the emulator: a step event per frame, the state and the picture. */
interface RewindCore {
    /** One event per core step. */
    val frames: Flow<Unit>
    var frameSpeed: Int
    var running: Boolean

    suspend fun serializeState(): ByteArray?

    suspend fun unserializeState(bytes: ByteArray): Boolean

    suspend fun drawFrame(timeoutMillis: Long): Boolean
}

/**
 * Rewind for one game view: takes snapshots while the game runs and, while rewinding, puts them back one every
 * [REWIND_STEP_MS], drawing a frame for each. Snapshots are taken and restored on the engine's thread and kept on a
 * background one, never on the main thread; the game screen only exists with rewind on, so rewind off costs nothing.
 * [isRunning] is true while the game plays (no pause, no dialog); [frameSpeed] is what the game runs at when not
 * rewinding.
 */
class RewindDriver(
    private val scope: CoroutineScope,
    val core: RewindCore,
    val windowSeconds: Int,
    private val isRunning: () -> Boolean,
    private val frameSpeed: () -> Int,
    private val onSnapshotSize: (Int) -> Unit,
) {
    private val rewinder = Rewinder(windowSeconds)
    private val pacer = CapturePacer()
    private val captureBusy = AtomicBoolean(false)
    private var sizeReported = false
    private var rewindJob: Job? = null
    private val watchJob =
        scope.launch {
            core.frames.collect { onFrame() }
        }

    var rewinding by mutableStateOf(false)
        private set

    /** Forgets the past: the game was moved somewhere else, or memory is short. */
    fun clear() = rewinder.clear()

    /** Begins rewinding; nothing happens while the game is not running or has no past yet. */
    fun start() {
        if (rewinding || !isRunning() || !rewinder.start()) {
            return
        }
        rewinding = true
        core.frameSpeed = NORMAL_FRAME_SPEED
        core.running = false
        rewindJob =
            scope.launch {
                while (isActive && isRunning()) {
                    step()
                    delay(REWIND_STEP_MS)
                }
                // Left Running (problem screen, pause): the rewind is over, the screen that took over keeps the view.
                stop()
            }
    }

    /** Ends the rewind; the game plays on once the restore in flight, if any, is over. */
    fun stop() {
        if (!rewinding) {
            return
        }
        scope.launch { stopAndJoin() }
    }

    /**
     * Ends the rewind and returns once no restore is running any more: the callers that read the game right after
     * (save, screenshot) see the picture it shows. When a rewind was over, the game plays on only if it is still
     * running, and not rewinding again; with no rewind the engine is left as it is (a restart drops the held keys).
     */
    suspend fun stopAndJoin() {
        val job = rewindJob
        if (job == null) {
            return
        }
        if (rewinding) {
            rewinder.stop()
            rewinding = false
            job.cancel()
        }
        job.join()
        if (rewindJob === job) {
            rewindJob = null
        }
        if (rewinding || !isRunning()) {
            return
        }
        core.running = true
        core.frameSpeed = frameSpeed()
    }

    fun close() {
        watchJob.cancel()
        rewindJob?.cancel()
        rewinder.stop()
        rewinding = false
    }

    private suspend fun step() {
        val snapshot = rewinder.tick()
        if (snapshot == null) {
            return
        }
        val restored = core.unserializeState(snapshot)
        if (restored) {
            core.drawFrame(REDRAW_TIMEOUT_MS)
        }
    }

    private fun onFrame() {
        if (rewinding || !isRunning()) {
            return
        }
        if (!pacer.onFrame(frameSpeed()) || !rewinder.capturing()) {
            return
        }
        if (!captureBusy.compareAndSet(false, true)) {
            return
        }
        val epoch = rewinder.epoch()
        scope.launch(Dispatchers.Default) { capture(epoch) }
    }

    private suspend fun capture(epoch: Int) {
        try {
            val snapshot = core.serializeState()
            if (snapshot != null) {
                rewinder.push(snapshot, epoch)
                reportSize(snapshot.size)
            }
        } finally {
            captureBusy.set(false)
        }
    }

    // Once per game: the settings show what the last game needs.
    private fun reportSize(bytes: Int) {
        if (sizeReported) {
            return
        }
        sizeReported = true
        onSnapshotSize(bytes)
    }
}
