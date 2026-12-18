package dev.neolao.omniretro.game

/**
 * The keys held on each device, to tell when the pause combination completes. It completes on a fresh press only, so a
 * combination still held when the game resumes does not open pause again until one of its keys is pressed afresh.
 */
class PauseChordDetector {
    private val held = mutableMapOf<Int, MutableSet<Int>>()

    /** True when [keyCode] going down completes [chord] on [deviceId]: both keys of the chord held on that device. */
    fun down(
        deviceId: Int,
        keyCode: Int,
        repeat: Boolean,
        chord: Pair<Int, Int>?,
    ): Boolean {
        if (repeat) {
            return false
        }
        val keys = held.getOrPut(deviceId) { mutableSetOf() }
        keys += keyCode
        if (chord == null || keyCode !in chord.toList()) {
            return false
        }
        return chord.first in keys && chord.second in keys
    }

    fun up(
        deviceId: Int,
        keyCode: Int,
    ) {
        held[deviceId]?.remove(keyCode)
    }
}
