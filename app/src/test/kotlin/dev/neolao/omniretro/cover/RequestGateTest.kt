package dev.neolao.omniretro.cover

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class RequestGateTest {
    @Test
    fun `a request gives its answer`() {
        val gate = RequestGate {}
        assertEquals("answer", runBlocking { gate.takeTurn { "answer" } })
    }

    @Test
    fun `requests never overlap`() {
        val gate = RequestGate {}
        val running = AtomicInteger()
        val most = AtomicInteger()
        runBlocking {
            List(5) {
                async(Dispatchers.Default) {
                    gate.takeTurn {
                        most.set(maxOf(most.get(), running.incrementAndGet()))
                        delay(10)
                        running.decrementAndGet()
                    }
                }
            }.awaitAll()
        }
        assertEquals(1, most.get())
    }

    @Test
    fun `the gap comes after each request, before the next one starts`() {
        val events = mutableListOf<String>()
        val gate = RequestGate { events.add("gap") }
        runBlocking {
            gate.takeTurn { events.add("first") }
            gate.takeTurn { events.add("second") }
        }
        assertEquals(listOf("first", "gap", "second", "gap"), events)
    }

    @Test
    fun `the gap comes after a request that failed too`() {
        var gaps = 0
        val gate = RequestGate { gaps++ }
        runBlocking {
            try {
                gate.takeTurn { error("boom") }
            } catch (_: IllegalStateException) {
            }
        }
        assertEquals(1, gaps)
    }

    @Test
    fun `a request waiting for its turn can be cancelled and frees the gate`() {
        val gate = RequestGate {}
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        runBlocking {
            val first =
                async(Dispatchers.Default) {
                    gate.takeTurn {
                        started.complete(Unit)
                        release.await()
                    }
                }
            started.await()
            val waiting = async(Dispatchers.Default) { gate.takeTurn { "never" } }
            waiting.cancel()
            release.complete(Unit)
            first.await()
            assertEquals("after", withTimeout(5000) { gate.takeTurn { "after" } })
        }
    }

    @Test
    fun `a caller cancelled during its request leaves the gap, gets no answer and the next request works`() {
        var gaps = 0
        val gate = RequestGate { gaps++ }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var received: String? = null
        runBlocking {
            val caller =
                launch(Dispatchers.Default) {
                    received =
                        gate.takeTurn {
                            started.complete(Unit)
                            withContext(NonCancellable) { release.await() }
                            "answer"
                        }
                }
            started.await()
            caller.cancel()
            release.complete(Unit)
            caller.join()
            assertEquals(null, received)
            assertEquals(1, gaps)
            assertEquals("next", withTimeout(5000) { gate.takeTurn { "next" } })
        }
    }
}
