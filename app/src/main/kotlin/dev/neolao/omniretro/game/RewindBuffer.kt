package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS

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

/** The last [capacity] snapshots, fewer when together they exceed the memory budget: the oldest go first. The newest comes out first. */
class RewindBuffer(
    val capacity: Int,
) {
    private val slots = arrayOfNulls<ByteArray>(capacity)
    private var oldest = 0
    private var heldBytes = 0L

    var size = 0
        private set

    fun push(snapshot: ByteArray) {
        if (capacity == 0) {
            return
        }
        while (size > 0 && (size == capacity || heldBytes + snapshot.size > BUDGET_BYTES)) {
            dropOldest()
        }
        if (snapshot.size > BUDGET_BYTES) {
            return
        }
        slots[(oldest + size) % capacity] = snapshot
        size++
        heldBytes += snapshot.size
    }

    private fun dropOldest() {
        heldBytes -= slots[oldest]?.size ?: 0
        slots[oldest] = null
        oldest = (oldest + 1) % capacity
        size--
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
        heldBytes -= newest.size
        return newest
    }

    fun clear() {
        slots.fill(null)
        oldest = 0
        size = 0
        heldBytes = 0
    }
}

/** The snapshot size, in bytes, a system's core takes, and the system it belongs to. */
data class RewindEstimate(
    val system: String,
    val snapshotBytes: Int,
)

/**
 * The snapshot size of each system's core.
 * nes, snes, gb and gbc: state sizes measured on the emulator (fceumm 13726, snes9x 823407, gambatte 35050 and 84202 bytes).
 * md, sms and gg: 1036288 bytes measured on the emulator, the same state size for the three (Genesis Plus GX).
 * atari2600, atari7800 and lynx: measured on the emulator (stella 3059, prosystem 49221, handy 134422 bytes).
 * pcecd: measured on the emulator (mednafen_pce_fast 415222 bytes with a disc; a game that uses the Arcade Card adds 2 MB while it runs).
 * pce, ngp, ngc, ws and wsc: measured on the emulator (mednafen_pce_fast 80586, mednafen_ngp 31743, mednafen_wswan 86923 bytes).
 * arcade: measured on the emulator with Gridlee (fbneo 36773 bytes); the state size of FBNeo depends on the game's board.
 */
val REWIND_SNAPSHOT_BYTES: Map<String, Int> =
    mapOf(
        "gba" to 400 * 1024,
        "nes" to 14 * 1024,
        "snes" to 805 * 1024,
        "gb" to 35 * 1024,
        "gbc" to 83 * 1024,
        "md" to 1012 * 1024,
        "segacd" to 1012 * 1024,
        "psx" to 4352 * 1024,
        "pcecd" to 406 * 1024,
        "sms" to 1012 * 1024,
        "gg" to 1012 * 1024,
        "atari2600" to 3 * 1024,
        "atari7800" to 49 * 1024,
        "lynx" to 132 * 1024,
        "pce" to 79 * 1024,
        "ngp" to 31 * 1024,
        "ngc" to 31 * 1024,
        "ws" to 85 * 1024,
        "wsc" to 85 * 1024,
        "arcade" to 36 * 1024,
    )

/** The systems that cannot be rewound: their core's state is too slow to snapshot ten times a second. */
private val SYSTEMS_WITHOUT_REWIND = setOf("nds", "n64", "psp")

/** True when [system] can be rewound; only these have a snapshot estimate. */
fun rewinds(system: String): Boolean = system !in SYSTEMS_WITHOUT_REWIND

/** The system whose snapshots are the largest, the first of the known systems on a tie. */
fun largestRewindEstimate(): RewindEstimate {
    val largest = KNOWN_SYSTEMS.filter { rewinds(it) }.maxBy { REWIND_SNAPSHOT_BYTES.getValue(it) }
    return RewindEstimate(largest, REWIND_SNAPSHOT_BYTES.getValue(largest))
}
