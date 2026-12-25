package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

class CoverFetcherTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val complete = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("", ""))
    private val first = GameKey("gba", 1)
    private val second = GameKey("nes", 2)
    private val third = GameKey("snes", 3)
    private val asked = Collections.synchronizedList(mutableListOf<GameKey>())
    private val stored = Collections.synchronizedMap(mutableMapOf<GameKey, ByteArray>())
    private var access: ScreenScraperAccess? = complete
    private var storeWorks = true
    private var image: ByteArray? = byteArrayOf(7)
    private var answer: (GameKey) -> ScreenScraperResult = { ScreenScraperResult.Found("https://x/${it.crc}.png") }

    @After
    fun tearDown() = scope.cancel()

    private fun fetcher() =
        CoverFetcher(
            scope = scope,
            access = { access },
            isKept = { it in stored },
            lookup = { _, system, crc ->
                val key = GameKey(system, crc)
                asked.add(key)
                answer(key)
            },
            download = { image },
            store = { key, bytes ->
                if (storeWorks) {
                    stored[key] = bytes
                }
                storeWorks
            },
            delayBetween = {},
        )

    private fun finished(fetcher: CoverFetcher) =
        runBlocking {
            withTimeout(5000) { fetcher.status.first { it.state != FetchState.Working } }
        }

    private fun problem(kind: FetchProblem) = FetchState.Problem(kind)

    @Test
    fun `a found cover is stored and counted`() {
        val fetcher = fetcher()
        fetcher.request(first)
        val status = finished(fetcher)
        assertEquals(FetchState.Idle, status.state)
        assertEquals(1, status.found)
        assertArrayEquals(byteArrayOf(7), stored.getValue(first))
    }

    @Test
    fun `games are asked in the order they were requested`() {
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        fetcher.request(third)
        val status = finished(fetcher)
        assertEquals(listOf(first, second, third), asked.toList())
        assertEquals(3, status.found)
    }

    @Test
    fun `a game requested twice is asked once`() {
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(first)
        finished(fetcher)
        fetcher.request(first)
        finished(fetcher)
        assertEquals(listOf(first), asked.toList())
    }

    @Test
    fun `a game with no cover is not asked again`() {
        answer = { ScreenScraperResult.NoCover }
        val fetcher = fetcher()
        fetcher.request(first)
        val status = finished(fetcher)
        fetcher.request(first)
        finished(fetcher)
        assertEquals(listOf(first), asked.toList())
        assertEquals(0, status.found)
        assertTrue(stored.isEmpty())
    }

    @Test
    fun `a cover that cannot be stored is not counted and the next game is still asked`() {
        storeWorks = false
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        val status = finished(fetcher)
        assertEquals(listOf(first, second), asked.toList())
        assertEquals(FetchStatus(FetchState.Idle, 0), status)
    }

    @Test
    fun `nothing is asked without an access`() {
        access = null
        val fetcher = fetcher()
        fetcher.request(first)
        assertEquals(FetchStatus(FetchState.Idle, 0), finished(fetcher))
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a game whose system the service cannot know is ignored`() {
        val fetcher = fetcher()
        fetcher.request(GameKey("arcade", 4))
        assertEquals(FetchStatus(FetchState.Idle, 0), fetcher.status.value)
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a game whose cover is already kept is not asked`() {
        stored[first] = byteArrayOf(1)
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        finished(fetcher)
        assertEquals(listOf(second), asked.toList())
    }

    @Test
    fun `each problem pauses the queue`() {
        val problems =
            mapOf(
                ScreenScraperResult.OverQuota to FetchProblem.OverQuota,
                ScreenScraperResult.Refused to FetchProblem.Refused,
                ScreenScraperResult.Unreachable to FetchProblem.Unreachable,
            )
        for ((result, kind) in problems) {
            asked.clear()
            answer = { result }
            val fetcher = fetcher()
            fetcher.request(first)
            assertEquals(problem(kind), finished(fetcher).state)
            fetcher.request(second)
            assertEquals(problem(kind), fetcher.status.value.state)
            assertEquals(kind.name, listOf(first), asked.toList())
        }
    }

    @Test
    fun `resuming asks the game that met the problem first, then the others`() {
        answer = { ScreenScraperResult.Unreachable }
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        fetcher.request(second)
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        fetcher.resume()
        val status = finished(fetcher)
        assertEquals(listOf(first, first, second), asked.toList())
        assertEquals(FetchStatus(FetchState.Idle, 2), status)
    }

    @Test
    fun `a refused access is not tried again by resuming but is by starting over`() {
        answer = { ScreenScraperResult.Refused }
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        fetcher.resume()
        assertEquals(problem(FetchProblem.Refused), fetcher.status.value.state)
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        fetcher.startOver()
        assertEquals(FetchState.Idle, fetcher.status.value.state)
        fetcher.request(first)
        assertEquals(1, finished(fetcher).found)
        assertEquals(listOf(first, first), asked.toList())
    }

    @Test
    fun `a problem met with a replaced access does not pause the queue`() {
        answer = {
            if (access == complete) {
                access = complete.copy(developer = ScreenScraperDeveloper("dev", "corrected"))
                ScreenScraperResult.Refused
            } else {
                ScreenScraperResult.NoCover
            }
        }
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        assertEquals(FetchState.Idle, finished(fetcher).state)
        assertEquals(listOf(first, second), asked.toList())
    }

    @Test
    fun `an image that fails is skipped and the next game is still asked`() {
        image = null
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        val status = finished(fetcher)
        assertEquals(listOf(first, second), asked.toList())
        assertEquals(FetchStatus(FetchState.Idle, 0), status)
    }

    @Test
    fun `a game queued while covers went off is asked once they are on again`() {
        access = null
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        access = complete
        fetcher.request(first)
        assertEquals(1, finished(fetcher).found)
        assertEquals(listOf(first), asked.toList())
    }

    @Test
    fun `an unexpected failure pauses the worker instead of killing it`() {
        answer = { error("boom") }
        val fetcher = fetcher()
        fetcher.request(first)
        assertEquals(problem(FetchProblem.Unreachable), finished(fetcher).state)
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        fetcher.resume()
        assertEquals(1, finished(fetcher).found)
    }

    @Test
    fun `starting over during a lookup ends idle and asks a game requested afterwards`() {
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val gate =
            CoverFetcher(
                scope = scope,
                access = { access },
                isKept = { false },
                lookup = { _, system, crc ->
                    asked.add(GameKey(system, crc))
                    started.complete(Unit)
                    release.await()
                    ScreenScraperResult.NoCover
                },
                download = { image },
                store = { _, _ -> true },
                delayBetween = {},
            )
        gate.request(first)
        gate.request(second)
        runBlocking { withTimeout(5000) { started.await() } }
        gate.startOver()
        gate.request(second)
        release.complete(Unit)
        assertEquals(FetchState.Idle, finished(gate).state)
        assertEquals(listOf(first, second), asked.toList())
    }
}
