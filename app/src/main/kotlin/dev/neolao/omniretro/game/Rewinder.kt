package dev.neolao.omniretro.game

private const val CAPTURE_INTERVAL_FRAMES = 6

/** Tells which frames a snapshot is taken on: one in [CAPTURE_INTERVAL_FRAMES] emulated frames. */
class CapturePacer {
    private var frames = 0

    /** A frame was drawn that ran [frameSpeed] emulated frames: true when a snapshot is due. */
    fun onFrame(frameSpeed: Int): Boolean {
        frames += frameSpeed
        if (frames < CAPTURE_INTERVAL_FRAMES) {
            return false
        }
        frames -= CAPTURE_INTERVAL_FRAMES
        return true
    }
}

/**
 * The rewind history of one game and where a rewind is in it. The buffer is sized from the first snapshot.
 * Snapshots arrive from a worker thread and ticks from another, so every call is synchronized.
 */
class Rewinder(
    private val windowSeconds: Int,
) {
    private var buffer: RewindBuffer? = null
    private var epoch = 0
    private var heldOldest = false

    var rewinding = false
        private set

    /** Taken before a snapshot, handed back with it: a [clear] or a [start] in between drops the snapshot. */
    @Synchronized
    fun epoch(): Int = epoch

    /** False once the snapshots proved too big to keep any: capturing them again would be wasted. */
    @Synchronized
    fun capturing(): Boolean {
        val current = buffer
        if (current == null) {
            return true
        }
        return current.capacity > 0
    }

    @Synchronized
    fun push(
        snapshot: ByteArray,
        takenAt: Int,
    ) {
        if (rewinding || takenAt != epoch) {
            return
        }
        var current = buffer
        if (current == null) {
            current = RewindBuffer(rewindCapacity(windowSeconds, snapshot.size))
            buffer = current
        }
        current.push(snapshot)
    }

    @Synchronized
    fun clear() {
        epoch++
        buffer?.clear()
    }

    /** True when a rewind begins; false, and idle, when there is nothing to go back to. */
    @Synchronized
    fun start(): Boolean {
        val current = buffer
        if (current == null || current.size == 0) {
            return false
        }
        // A capture already queued began before the rewind: its snapshot is the present, not the past.
        epoch++
        rewinding = true
        heldOldest = false
        return true
    }

    /** The snapshot to show next, the newest first; the oldest is given once and then held (null). */
    @Synchronized
    fun tick(): ByteArray? {
        val current = buffer
        if (!rewinding || current == null) {
            return null
        }
        if (current.size > 1) {
            return current.popNewest()
        }
        if (heldOldest) {
            return null
        }
        heldOldest = true
        return current.peekNewest()
    }

    @Synchronized
    fun stop() {
        rewinding = false
    }
}
