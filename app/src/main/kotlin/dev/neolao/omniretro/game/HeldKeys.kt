package dev.neolao.omniretro.game

/** The gamepad keys the core was told are down, so they can be released when the game stops reading the pad. */
class HeldKeys {
    private val keys = mutableSetOf<Int>()

    fun down(keyCode: Int) {
        keys.add(keyCode)
    }

    fun up(keyCode: Int) {
        keys.remove(keyCode)
    }

    /** Forgets and returns every key still down. */
    fun releaseAll(): List<Int> {
        val released = keys.toList()
        keys.clear()
        return released
    }
}
