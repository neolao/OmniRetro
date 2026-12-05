package dev.neolao.omniretro.game

import android.opengl.GLSurfaceView
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val LOG_TAG = "OmniRetro"
private const val REWIND_STEP_MS = 100L
private const val NORMAL_FRAME_SPEED = 1

/**
 * Rewind for one game view: takes snapshots while the game runs and, while rewinding, puts them back one every
 * [REWIND_STEP_MS], drawing a frame for each. Snapshots and restores all run on one worker thread, never on the
 * main thread; the game screen only exists with rewind on, so rewind off costs nothing. [isRunning] is true
 * while the game plays (no pause, no dialog); [frameSpeed] is what the game runs at when not rewinding.
 */
class RewindDriver(
    private val scope: CoroutineScope,
    val view: GLRetroView,
    val windowSeconds: Int,
    private val isRunning: () -> Boolean,
    private val frameSpeed: () -> Int,
    private val drawOneFrame: suspend () -> Unit,
    private val onSnapshotSize: (Int) -> Unit,
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private val rewinder = Rewinder(windowSeconds)
    private val pacer = CapturePacer()
    private val captureBusy = AtomicBoolean(false)
    private var sizeReported = false
    private var rewindJob: Job? = null
    private val watchJob =
        scope.launch {
            view.getGLRetroEvents().collect { event ->
                if (event is GLRetroView.GLRetroEvents.FrameRendered) {
                    onFrame()
                }
            }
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
        view.frameSpeed = NORMAL_FRAME_SPEED
        view.audioEnabled = false
        view.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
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
     * (save, screenshot) see the picture it shows. The game plays on only if it is still running, and not rewinding again.
     */
    suspend fun stopAndJoin() {
        val job = rewindJob
        if (rewinding) {
            rewinder.stop()
            rewinding = false
            job?.cancel()
        }
        job?.join()
        if (rewinding || !isRunning()) {
            return
        }
        view.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        view.audioEnabled = true
        view.frameSpeed = frameSpeed()
    }

    fun close() {
        watchJob.cancel()
        rewindJob?.cancel()
        rewinder.stop()
        rewinding = false
        executor.shutdown()
    }

    private suspend fun step() {
        val snapshot = rewinder.tick()
        if (snapshot == null) {
            return
        }
        val restored = withContext(dispatcher) { restore(snapshot) }
        if (restored) {
            drawOneFrame()
        }
    }

    private fun restore(snapshot: ByteArray): Boolean {
        try {
            return view.unserializeState(snapshot)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Cannot rewind to a snapshot", e)
            return false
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
        executor.execute { capture(epoch) }
    }

    private fun capture(epoch: Int) {
        try {
            val snapshot = view.serializeState()
            rewinder.push(snapshot, epoch)
            reportSize(snapshot.size)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Cannot take a rewind snapshot", e)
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
