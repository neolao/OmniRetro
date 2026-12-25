package dev.neolao.omniretro.cover

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One request to ScreenScraper at a time, whoever sends it, with [gap] after each, even a failed or cancelled one:
 * the service limits the rate per minute.
 */
class RequestGate(
    private val gap: suspend () -> Unit,
) {
    private val turn = Mutex()

    suspend fun <T> takeTurn(request: suspend () -> T): T =
        turn.withLock {
            val answer: T
            try {
                answer = request()
            } finally {
                withContext(NonCancellable) { gap() }
            }
            // A caller cancelled meanwhile gets no answer to act on.
            currentCoroutineContext().ensureActive()
            answer
        }
}
