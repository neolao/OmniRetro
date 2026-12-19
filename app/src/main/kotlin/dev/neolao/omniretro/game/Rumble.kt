package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.coreOf
import kotlin.math.roundToInt

val RUMBLE_CORES: Set<Core> = setOf(Core.GAMBATTE, Core.MGBA, Core.MUPEN64PLUS_NEXT, Core.PCSX_REARMED)

private const val MAX_PORTS = 4
private const val MAX_AMPLITUDE = 255

// Half the strength the core asks for, so the vibration stays moderate.
private const val STRENGTH_SCALE = 0.5f

fun collectsRumble(
    system: String,
    enabled: Boolean,
): Boolean = enabled && coreOf(system) in RUMBLE_CORES

sealed interface RumbleTarget {
    data class Pad(
        val deviceId: Int,
    ) : RumbleTarget

    data object Phone : RumbleTarget
}

/** A rumble request of the core: the strength of each motor of [port], from 0 to 1. */
data class RumbleRequest(
    val port: Int,
    val weak: Float,
    val strong: Float,
)

/** Last strength asked per port; kept because the core emits only on change, to resume after a pause or a pad change. */
class RumbleState {
    private val amplitudes = IntArray(MAX_PORTS)

    /** 0 on both motors = stop; port out of range ignored. */
    fun record(
        port: Int,
        weak: Float,
        strong: Float,
    ) {
        if (port !in 0 until MAX_PORTS) {
            return
        }
        val strength = maxOf(weak, strong)
        if (strength <= 0f) {
            amplitudes[port] = 0
            return
        }
        amplitudes[port] = maxOf(1, (strength * STRENGTH_SCALE * MAX_AMPLITUDE).roundToInt())
    }

    /** Forgets every request, for a game reset or a state loaded. */
    fun clear() {
        amplitudes.fill(0)
    }

    /** Amplitude (1..255) per target to vibrate. */
    fun wanted(
        padOf: (Int) -> Int?,
        touchOnPort0: Boolean,
    ): Map<RumbleTarget, Int> {
        val result = mutableMapOf<RumbleTarget, Int>()
        for (port in amplitudes.indices) {
            val target = targetOf(port, padOf(port), touchOnPort0)
            if (target != null && amplitudes[port] > 0) {
                result[target] = amplitudes[port]
            }
        }
        return result
    }

    private fun targetOf(
        port: Int,
        deviceId: Int?,
        touchOnPort0: Boolean,
    ): RumbleTarget? {
        if (deviceId != null) {
            return RumbleTarget.Pad(deviceId)
        }
        if (port == 0 && touchOnPort0) {
            return RumbleTarget.Phone
        }
        return null
    }
}

/** Stop [stop], start [start]; unchanged targets are in neither, so exactly the wanted ones vibrate. */
data class RumbleChanges(
    val stop: Set<RumbleTarget>,
    val start: Map<RumbleTarget, Int>,
)

fun rumbleChanges(
    running: Map<RumbleTarget, Int>,
    wanted: Map<RumbleTarget, Int>,
): RumbleChanges {
    val stop = running.keys.filter { wanted[it] != running[it] }.toSet()
    val start = wanted.filter { (target, amplitude) -> running[target] != amplitude }
    return RumbleChanges(stop, start)
}
