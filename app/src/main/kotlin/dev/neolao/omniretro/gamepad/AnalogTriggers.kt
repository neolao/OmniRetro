package dev.neolao.omniretro.gamepad

import android.view.KeyEvent

private val TRIGGER_KEYS = listOf(KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2)

/** An analog trigger crossing its press or release threshold, as the key it stands for. */
data class TriggerEdge(
    val keyCode: Int,
    val pressed: Boolean,
)

/**
 * Turns the two analog triggers of each pad into key presses; a trigger a pad also sends as a key is served by
 * the key alone, for that pad only.
 */
class AnalogTriggers {
    private val pulls = mutableMapOf<Pair<Int, Int>, TriggerPull>()

    fun keyDown(
        deviceId: Int,
        keyCode: Int,
        repeatCount: Int,
    ) {
        if (keyCode in TRIGGER_KEYS) {
            pullOf(deviceId, keyCode).onKeyDown(repeatCount)
        }
    }

    fun edges(
        deviceId: Int,
        leftValue: Float,
        rightValue: Float,
    ): List<TriggerEdge> {
        val edges = mutableListOf<TriggerEdge>()
        addEdge(edges, deviceId, TRIGGER_KEYS[0], leftValue)
        addEdge(edges, deviceId, TRIGGER_KEYS[1], rightValue)
        return edges
    }

    private fun addEdge(
        edges: MutableList<TriggerEdge>,
        deviceId: Int,
        keyCode: Int,
        value: Float,
    ) {
        val pull = pullOf(deviceId, keyCode)
        if (pull.onAxis(value)) {
            edges += TriggerEdge(keyCode, true)
        } else if (pull.released) {
            edges += TriggerEdge(keyCode, false)
        }
    }

    private fun pullOf(
        deviceId: Int,
        keyCode: Int,
    ): TriggerPull = pulls.getOrPut(deviceId to keyCode) { TriggerPull() }
}
