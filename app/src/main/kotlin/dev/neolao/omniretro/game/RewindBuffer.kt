package dev.neolao.omniretro.game

private const val SNAPSHOTS_PER_SECOND = 10
private const val BUDGET_BYTES = 64L * 1024 * 1024
private const val MEGABYTE = 1024L * 1024

/** How many snapshots a [windowSeconds] window keeps: the window's worth, cut to fit the memory budget. */
fun rewindCapacity(
    windowSeconds: Int,
    snapshotBytes: Int,
): Int {
    if (snapshotBytes <= 0) {
        return 0
    }
    val fitting = (BUDGET_BYTES / snapshotBytes).toInt()
    return minOf(windowSeconds * SNAPSHOTS_PER_SECOND, fitting)
}

/** The memory, in whole megabytes, a [windowSeconds] window takes with snapshots of [snapshotBytes]. */
fun rewindMemoryMb(
    windowSeconds: Int,
    snapshotBytes: Int,
): Int {
    val total = rewindCapacity(windowSeconds, snapshotBytes).toLong() * snapshotBytes
    return ((total + MEGABYTE - 1) / MEGABYTE).toInt()
}

/** The last [capacity] snapshots, the oldest dropped to make room; the newest comes out first. */
class RewindBuffer(
    val capacity: Int,
) {
    private val slots = arrayOfNulls<ByteArray>(capacity)
    private var oldest = 0

    var size = 0
        private set

    fun push(snapshot: ByteArray) {
        if (capacity == 0) {
            return
        }
        if (size == capacity) {
            slots[oldest] = null
            oldest = (oldest + 1) % capacity
            size--
        }
        slots[(oldest + size) % capacity] = snapshot
        size++
    }

    fun peekNewest(): ByteArray? {
        if (size == 0) {
            return null
        }
        return slots[(oldest + size - 1) % capacity]
    }

    fun popNewest(): ByteArray? {
        val newest = peekNewest()
        if (newest == null) {
            return null
        }
        slots[(oldest + size - 1) % capacity] = null
        size--
        return newest
    }

    fun clear() {
        slots.fill(null)
        oldest = 0
        size = 0
    }
}
