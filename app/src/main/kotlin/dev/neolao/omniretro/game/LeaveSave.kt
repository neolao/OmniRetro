package dev.neolao.omniretro.game

/**
 * Lets one leave of the screen save once: Android calls onPause then onStop for the same leave. [claim] says whether the
 * caller saves; [shown] starts a new leave when the game is on screen again.
 */
class LeaveSave {
    private var claimed = false

    fun claim(): Boolean {
        if (claimed) {
            return false
        }
        claimed = true
        return true
    }

    fun shown() {
        claimed = false
    }
}
