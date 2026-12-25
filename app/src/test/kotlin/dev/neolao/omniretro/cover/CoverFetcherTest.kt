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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections

class CoverFetcherTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var clock = 1_000_000_000_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val complete = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("", ""))
    private val first = GameKey("gba", 1)
    private val second = GameKey("nes", 2)
    private val third = GameKey("snes", 3)
    private val fourth = GameKey("gb", 4)
    private val asked = Collections.synchronizedList(mutableListOf<GameKey>())
    private val stored = Collections.synchronizedMap(mutableMapOf<GameKey, ByteArray>())
    private var access: ScreenScraperAccess? = complete
    private var storeWorks = true
    private var image: ImageResult = ImageResult.Image(byteArrayOf(7))
    private var answer: (GameKey) -> ScreenScraperResult = { ScreenScraperResult.Found("https://x/${it.crc}.png") }

    @After
    fun tearDown() = scope.cancel()

    private fun fetcher(memory: LookupMemory = LookupMemory(File(folder.root, "lookups.tsv"), { clock })) =
        CoverFetcher(
            scope = scope,
            access = { access },
            asker =
                CoverAsker(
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
                    gate = RequestGate {},
                    memory = memory,
                ),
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
        assertEquals(FetchStatus(FetchState.Idle, 0), finished(fetcher))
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
                ScreenScraperResult.TooFast to FetchProblem.TooFast,
                ScreenScraperResult.DailyLimit to FetchProblem.DailyLimit,
                ScreenScraperResult.Refused to FetchProblem.Refused,
                ScreenScraperResult.Unreachable to FetchProblem.Unreachable,
            )
        for ((result, kind) in problems) {
            asked.clear()
            answer = { result }
            val fetcher = fetcher(LookupMemory(File(folder.root, "$kind.tsv"), { clock }))
            fetcher.request(first)
            assertEquals(problem(kind), finished(fetcher).state)
            fetcher.request(second)
            assertEquals(problem(kind), fetcher.status.value.state)
            assertEquals(kind.name, listOf(first), asked.toList())
        }
    }

    private fun unanswered(vararg keys: GameKey) {
        answer = {
            if (it in keys) {
                ScreenScraperResult.NoAnswer
            } else {
                ScreenScraperResult.Found("https://x/${it.crc}.png")
            }
        }
    }

    @Test
    fun `an unanswered game does not stop the next ones`() {
        unanswered(first)
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        val status = finished(fetcher)
        assertEquals(FetchStatus(FetchState.Idle, 1), status)
        assertEquals(listOf(first, second), asked.toList())
        assertTrue(second in stored)
    }

    @Test
    fun `an unanswered game is not asked on resume nor after a restart nor after starting over within 24 hours`() {
        unanswered(first)
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        fetcher.resume()
        fetcher.startOver()
        fetcher.request(first)
        finished(fetcher)
        val restarted = fetcher()
        restarted.request(first)
        finished(restarted)
        assertEquals(listOf(first), asked.toList())
    }

    @Test
    fun `an unanswered game is asked again after 24 hours`() {
        unanswered(first)
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        clock += 86_400_000L
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        val restarted = fetcher()
        restarted.request(first)
        assertEquals(1, finished(restarted).found)
        assertEquals(listOf(first, first), asked.toList())
    }

    @Test
    fun `three unanswered games in a row pause until resume which goes on with the fourth`() {
        unanswered(first, second, third)
        val fetcher = fetcher()
        for (key in listOf(first, second, third, fourth)) {
            fetcher.request(key)
        }
        assertEquals(problem(FetchProblem.Unreachable), finished(fetcher).state)
        assertEquals(listOf(first, second, third), asked.toList())
        fetcher.resume()
        assertEquals(FetchStatus(FetchState.Idle, 1), finished(fetcher))
        assertEquals(listOf(first, second, third, fourth), asked.toList())
    }

    @Test
    fun `the count of unanswered games starts again after the pause`() {
        val fifth = GameKey("gbc", 5)
        unanswered(first, second, third, fourth, fifth)
        val fetcher = fetcher()
        for (key in listOf(first, second, third, fourth, fifth)) {
            fetcher.request(key)
        }
        finished(fetcher)
        fetcher.resume()
        assertEquals(FetchState.Idle, finished(fetcher).state)
        assertEquals(listOf(first, second, third, fourth, fifth), asked.toList())
    }

    @Test
    fun `an answer between unanswered games resets the count`() {
        unanswered(first, second, fourth)
        val fetcher = fetcher()
        for (key in listOf(first, second, third, fourth)) {
            fetcher.request(key)
        }
        assertEquals(FetchStatus(FetchState.Idle, 1), finished(fetcher))
        assertEquals(listOf(first, second, third, fourth), asked.toList())
    }

    @Test
    fun `a game with no cover between unanswered games resets the count`() {
        answer = {
            if (it == third) {
                ScreenScraperResult.NoCover
            } else {
                ScreenScraperResult.NoAnswer
            }
        }
        val fetcher = fetcher()
        for (key in listOf(first, second, third, fourth)) {
            fetcher.request(key)
        }
        assertEquals(FetchState.Idle, finished(fetcher).state)
        assertEquals(4, asked.size)
    }

    @Test
    fun `starting over resets the count of unanswered games`() {
        answer = { ScreenScraperResult.NoAnswer }
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        finished(fetcher)
        fetcher.startOver()
        fetcher.request(third)
        assertEquals(FetchState.Idle, finished(fetcher).state)
        assertEquals(listOf(first, second, third), asked.toList())
    }

    @Test
    fun `a game skipped by the memory does not reset the count`() {
        val memory = LookupMemory(File(folder.root, "lookups.tsv"), { clock })
        memory.rememberNoCover(second)
        unanswered(first, third, fourth)
        val fetcher = fetcher(memory)
        for (key in listOf(first, second, third, fourth)) {
            fetcher.request(key)
        }
        assertEquals(problem(FetchProblem.Unreachable), finished(fetcher).state)
        assertEquals(listOf(first, third, fourth), asked.toList())
    }

    @Test
    fun `a problem other than the daily limit is not remembered after a restart`() {
        for (result in listOf(
            ScreenScraperResult.TooFast,
            ScreenScraperResult.Refused,
            ScreenScraperResult.Unreachable,
        )) {
            asked.clear()
            stored.clear()
            answer = { result }
            val beforeRestart = fetcher()
            beforeRestart.request(first)
            finished(beforeRestart)
            answer = { ScreenScraperResult.Found("https://x/a.png") }
            val afterRestart = fetcher()
            afterRestart.request(first)
            assertEquals(result.toString(), 1, finished(afterRestart).found)
            assertEquals(listOf(first, first), asked.toList())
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
        image = ImageResult.Failed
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
        val blockedFetcher =
            CoverFetcher(
                scope = scope,
                access = { access },
                asker =
                    CoverAsker(
                        isKept = { false },
                        lookup = { _, system, crc ->
                            asked.add(GameKey(system, crc))
                            started.complete(Unit)
                            release.await()
                            ScreenScraperResult.NoCover
                        },
                        download = { image },
                        store = { _, _ -> true },
                        gate = RequestGate {},
                        memory = LookupMemory(File(folder.root, "gate.tsv"), { clock }),
                    ),
            )
        blockedFetcher.request(first)
        blockedFetcher.request(second)
        runBlocking { withTimeout(5000) { started.await() } }
        blockedFetcher.startOver()
        blockedFetcher.request(second)
        release.complete(Unit)
        assertEquals(FetchState.Idle, finished(blockedFetcher).state)
        assertEquals(listOf(first, second), asked.toList())
    }

    @Test
    fun `a game with no cover is not asked again by a fetcher started later`() {
        answer = { ScreenScraperResult.NoCover }
        val firstRun = fetcher()
        firstRun.request(first)
        finished(firstRun)
        val restarted = fetcher()
        restarted.request(first)
        restarted.request(second)
        finished(restarted)
        assertEquals(listOf(first, second), asked.toList())
    }

    @Test
    fun `a game with no cover is not asked again after starting over`() {
        answer = { ScreenScraperResult.NoCover }
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        fetcher.startOver()
        fetcher.request(first)
        finished(fetcher)
        assertEquals(listOf(first), asked.toList())
    }

    @Test
    fun `a game with no cover is asked again after 30 days`() {
        answer = { ScreenScraperResult.NoCover }
        val firstRun = fetcher()
        firstRun.request(first)
        finished(firstRun)
        clock += 30L * 24 * 60 * 60 * 1000
        val later = fetcher()
        later.request(first)
        finished(later)
        assertEquals(listOf(first, first), asked.toList())
    }

    @Test
    fun `after a daily limit nothing is asked on resume or by a new fetcher before 24 hours`() {
        answer = { ScreenScraperResult.DailyLimit }
        val fetcher = fetcher()
        fetcher.request(first)
        assertEquals(problem(FetchProblem.DailyLimit), finished(fetcher).state)
        fetcher.resume()
        assertEquals(problem(FetchProblem.DailyLimit), finished(fetcher).state)
        fetcher.startOver()
        fetcher.request(second)
        assertEquals(problem(FetchProblem.DailyLimit), finished(fetcher).state)
        val restarted = fetcher()
        restarted.request(third)
        assertEquals(problem(FetchProblem.DailyLimit), finished(restarted).state)
        assertEquals(listOf(first), asked.toList())
    }

    @Test
    fun `after a daily limit the first game is asked again once 24 hours are over`() {
        answer = { ScreenScraperResult.DailyLimit }
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        clock += 24L * 60 * 60 * 1000
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        fetcher.resume()
        val status = finished(fetcher)
        assertEquals(FetchState.Idle, status.state)
        assertEquals(listOf(first, first), asked.toList())
        assertEquals(1, status.found)
    }

    @Test
    fun `a daily limit of one login does not stop another login`() {
        answer = { ScreenScraperResult.DailyLimit }
        val fetcher = fetcher()
        fetcher.request(first)
        finished(fetcher)
        access = ScreenScraperAccess(complete.developer, ScreenScraperAccount("other", "pw"))
        answer = { ScreenScraperResult.Found("https://x/a.png") }
        fetcher.startOver()
        fetcher.request(first)
        assertEquals(1, finished(fetcher).found)
    }

    @Test
    fun `a daily limit is kept for the login used by the call even when the access changed meanwhile`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val memory = LookupMemory(File(folder.root, "slow.tsv"), { clock })
        val slow =
            CoverFetcher(
                scope = scope,
                access = { access },
                asker =
                    CoverAsker(
                        isKept = { false },
                        lookup = { _, _, _ ->
                            started.complete(Unit)
                            release.await()
                            ScreenScraperResult.DailyLimit
                        },
                        download = { image },
                        store = { _, _ -> true },
                        gate = RequestGate {},
                        memory = memory,
                    ),
            )
        slow.request(first)
        runBlocking { withTimeout(5000) { started.await() } }
        access = ScreenScraperAccess(complete.developer, ScreenScraperAccount("other", "pw"))
        release.complete(Unit)
        finished(slow)
        assertTrue(memory.isDailyLimited(""))
        assertTrue(!memory.isDailyLimited("other"))
    }

    @Test
    fun `an image that is not usable is remembered, skipped, and the next game is still asked`() {
        image = ImageResult.NoImage
        val run = fetcher()
        run.request(first)
        run.request(second)
        assertEquals(FetchState.Idle, finished(run).state)
        assertEquals(listOf(first, second), asked.toList())
        val restarted = fetcher()
        restarted.request(first)
        restarted.request(third)
        finished(restarted)
        assertEquals(listOf(first, second, third), asked.toList())
    }

    @Test
    fun `an image that fails to download or to store is asked again after a restart`() {
        image = ImageResult.Failed
        val run = fetcher()
        run.request(first)
        run.request(second)
        assertEquals(FetchState.Idle, finished(run).state)
        assertEquals(listOf(first, second), asked.toList())
        image = ImageResult.Image(byteArrayOf(7))
        storeWorks = false
        val restarted = fetcher()
        restarted.request(first)
        assertEquals(FetchState.Idle, finished(restarted).state)
        assertEquals(0, restarted.status.value.found)
        storeWorks = true
        val again = fetcher()
        again.request(first)
        assertEquals(1, finished(again).found)
        assertEquals(listOf(first, second, first, first), asked.toList())
    }

    @Test
    fun `an image answered too fast pauses the queue and resuming asks the game again`() {
        image = ImageResult.TooFast
        val fetcher = fetcher()
        fetcher.request(first)
        fetcher.request(second)
        assertEquals(problem(FetchProblem.TooFast), finished(fetcher).state)
        image = ImageResult.Image(byteArrayOf(7))
        fetcher.resume()
        val status = finished(fetcher)
        assertEquals(listOf(first, first, second), asked.toList())
        assertEquals(2, status.found)
        val restarted = fetcher()
        restarted.request(third)
        assertEquals(FetchState.Idle, finished(restarted).state)
    }

    @Test
    fun `an image answered with the daily limit stops every lookup of the login for 24 hours`() {
        image = ImageResult.DailyLimit
        val fetcher = fetcher()
        fetcher.request(first)
        assertEquals(problem(FetchProblem.DailyLimit), finished(fetcher).state)
        fetcher.resume()
        assertEquals(problem(FetchProblem.DailyLimit), finished(fetcher).state)
        val restarted = fetcher()
        restarted.request(second)
        assertEquals(problem(FetchProblem.DailyLimit), finished(restarted).state)
        assertEquals(listOf(first), asked.toList())
        clock += 24L * 60 * 60 * 1000
        image = ImageResult.Image(byteArrayOf(7))
        fetcher.resume()
        assertEquals(FetchState.Idle, finished(fetcher).state)
        assertEquals(listOf(first, first), asked.toList())
        assertEquals(1, fetcher.status.value.found)
    }

    @Test
    fun `each request of a game, the lookup then the image, goes through the gate with its gap`() {
        val events = Collections.synchronizedList(mutableListOf<String>())
        val fetcher =
            CoverFetcher(
                scope = scope,
                access = { access },
                asker =
                    CoverAsker(
                        isKept = { false },
                        lookup = { _, _, _ ->
                            events.add("lookup")
                            ScreenScraperResult.Found("https://x/a.png")
                        },
                        download = {
                            events.add("image")
                            image
                        },
                        store = { _, _ -> true },
                        gate = RequestGate { events.add("gap") },
                        memory = LookupMemory(File(folder.root, "events.tsv"), { clock }),
                    ),
            )
        fetcher.request(first)
        finished(fetcher)
        assertEquals(listOf("lookup", "gap", "image", "gap"), events.toList())
    }

    @Test
    fun `a game with no cover costs one gap, and a kept one none`() {
        var gaps = 0
        stored[second] = byteArrayOf(1)
        answer = { ScreenScraperResult.NoCover }
        val fetcher =
            CoverFetcher(
                scope = scope,
                access = { access },
                asker =
                    CoverAsker(
                        isKept = { it in stored },
                        lookup = { _, system, crc -> answer(GameKey(system, crc)) },
                        download = { image },
                        store = { _, _ -> true },
                        gate = RequestGate { gaps++ },
                        memory = LookupMemory(File(folder.root, "gaps.tsv"), { clock }),
                    ),
            )
        fetcher.request(first)
        fetcher.request(second)
        finished(fetcher)
        assertEquals(1, gaps)
    }
}
