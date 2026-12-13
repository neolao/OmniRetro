package dev.neolao.omniretro.game

/** What the core was told is still held: the keys as sent, and the ports whose sticks moved. */
class HeldKeys {
    private val keys = mutableSetOf<RetroKey>()
    private val stickPorts = mutableSetOf<Int>()

    /** Records [keyCode] of a pad as held or lifted, and returns what to send the core; null when it takes no such key. */
    fun key(
        keyCode: Int,
        controllerNumber: Int,
        down: Boolean,
    ): RetroKey? {
        val key = retroKeyOf(keyCode, controllerNumber)
        if (key == null) {
            return null
        }
        if (down) {
            keys.add(key)
        } else {
            keys.remove(key)
        }
        return key
    }

    /** Records the port of each stick move of a joystick, and returns the moves to send the core. */
    fun sticks(
        source: Int,
        controllerNumber: Int,
        axis: (Int) -> Float,
    ): List<StickMove> {
        val moves = stickMovesOf(source, controllerNumber, axis)
        for (move in moves) {
            stickPorts.add(move.port)
        }
        return moves
    }

    /** Forgets and returns everything still held, to be released as the core received it. */
    fun releaseAll(): Released {
        val released = Released(keys.toList(), stickPorts.toList())
        keys.clear()
        stickPorts.clear()
        return released
    }

    class Released(
        val keys: List<RetroKey>,
        val stickPorts: List<Int>,
    )
}
