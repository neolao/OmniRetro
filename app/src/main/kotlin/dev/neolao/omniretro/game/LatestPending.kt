package dev.neolao.omniretro.game

/**
 * Keeps the latest of the requests that arrive while one is being applied: each replaces the one before, and the
 * last is applied after the running one. [offer] says whether the caller must start a run, which calls [take] until it
 * returns null; [stop] ends a run that failed or never started.
 */
class LatestPending<T> {
    private var pending: T? = null
    private var running = false

    fun offer(value: T): Boolean {
        pending = value
        if (running) {
            return false
        }
        running = true
        return true
    }

    fun take(): T? {
        val value = pending
        pending = null
        if (value == null) {
            running = false
        }
        return value
    }

    fun stop() {
        pending = null
        running = false
    }
}
