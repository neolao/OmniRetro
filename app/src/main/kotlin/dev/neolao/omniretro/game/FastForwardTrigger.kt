package dev.neolao.omniretro.game

private const val PRESS_THRESHOLD = 0.6f
private const val RELEASE_THRESHOLD = 0.3f

/**
 * Decides when a pull of a gamepad trigger counts (fast forward, rewind), from key events and analog axis values.
 * A pad that reports the trigger as a key is served by the key alone: once a key was seen, the axis is ignored.
 */
class FastForwardTrigger {
    private var pulled = false
    private var keyCapable = false

    /** The last axis reading ended a pull: a key-served pad never reports it. */
    var released = false
        private set

    /** A key event of the shortcut arrived: true when it is a new press that must toggle. */
    fun onKeyDown(repeatCount: Int): Boolean {
        keyCapable = true
        return repeatCount == 0
    }

    /** The trigger axis now reads [value]: true when this reading is a new pull that must toggle. */
    fun onAxis(value: Float): Boolean {
        released = false
        if (keyCapable) {
            return false
        }
        if (pulled) {
            if (value <= RELEASE_THRESHOLD) {
                pulled = false
                released = true
            }
            return false
        }
        if (value >= PRESS_THRESHOLD) {
            pulled = true
            return true
        }
        return false
    }
}
