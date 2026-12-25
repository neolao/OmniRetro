package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections
import java.util.concurrent.CountDownLatch

class CoverSearchTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val clock = 1_000_000_000_000L
    private val account = ScreenScraperAccount("me", "pw")
    private var access: ScreenScraperAccess? = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), account)
    private val entered = CountDownLatch(1)
    private val release = CountDownLatch(1)
    private var blockingClock = false
    private val memory by lazy {
        LookupMemory(
            File(folder.root, "lookups.tsv"),
            {
                if (blockingClock) {
                    entered.countDown()
                    release.await()
                }
                clock
            },
        )
    }
    private val asked = Collections.synchronizedList(mutableListOf<String>())
    private var answer: suspend (String, String) -> SearchResult = { _, _ -> games("Metroid", "Zero Mission") }
    private var image: suspend (String) -> ImageResult = { ImageResult.Image(byteArrayOf(it.length.toByte())) }

    @After
    fun tearDown() = scope.cancel()

    private fun games(vararg names: String) =
        SearchResult.Games(names.map { FoundGame(it, "GBA", "https://x/$it.png") })

    private fun search() =
        CoverSearch(
            scope = scope,
            access = { access },
            gate = RequestGate {},
            memory = memory,
            searchGames = { _, system, text ->
                asked.add("search $system $text")
                answer(system, text)
            },
            download = {
                asked.add("image $it")
                image(it)
            },
        )

    private fun settled(search: CoverSearch) =
        runBlocking {
            withTimeout(5000) {
                search.state.first { it.isSettled() }
            }
        }

    private fun SearchState.isSettled(): Boolean =
        when (this) {
            SearchState.Searching -> false
            is SearchState.Results -> hits.none { it.image == ImageState.Waiting }
            else -> true
        }

    private fun runningRuns() = scope.coroutineContext[Job]!!.children.toList()

    private fun finished(runs: List<Job>) = runBlocking { withTimeout(5000) { runs.joinAll() } }

    private fun SearchState.names() = (this as SearchState.Results).hits.map { it.name }

    @Test
    fun `nothing is asked before a search starts`() {
        val search = search()
        assertEquals(SearchState.Idle, search.state.value)
        assertEquals(emptyList<String>(), asked.toList())
    }

    @Test
    fun `the games found come with their images, loaded one after the other in order`() {
        val search = search()
        search.search("gba", "metroid")
        val state = settled(search)
        assertEquals(listOf("Metroid", "Zero Mission"), state.names())
        val hits = (state as SearchState.Results).hits
        assertEquals("GBA", hits[0].console)
        assertEquals(listOf<Byte>(21), (hits[0].image as ImageState.Loaded).bytes.toList())
        assertEquals(
            listOf("search gba metroid", "image https://x/Metroid.png", "image https://x/Zero Mission.png"),
            asked.toList(),
        )
    }

    @Test
    fun `the games show at once, their images waiting`() {
        val release = CompletableDeferred<Unit>()
        image = {
            release.await()
            ImageResult.Image(byteArrayOf(1))
        }
        val search = search()
        search.search("gba", "metroid")
        val state = runBlocking { withTimeout(5000) { search.state.first { it is SearchState.Results } } }
        assertEquals(
            listOf(ImageState.Waiting, ImageState.Waiting),
            (state as SearchState.Results).hits.map { it.image },
        )
        release.complete(Unit)
        assertTrue(settled(search) is SearchState.Results)
    }

    @Test
    fun `an image that is not one is unavailable and the others still load`() {
        image = { if (it.contains("Metroid")) ImageResult.NoImage else ImageResult.Image(byteArrayOf(2)) }
        val search = search()
        search.search("gba", "metroid")
        val hits = (settled(search) as SearchState.Results).hits
        assertEquals(ImageState.Unavailable, hits[0].image)
        assertEquals(listOf<Byte>(2), (hits[1].image as ImageState.Loaded).bytes.toList())
    }

    @Test
    fun `an image that failed is unavailable and the others still load`() {
        image = { if (it.contains("Metroid")) ImageResult.Failed else ImageResult.Image(byteArrayOf(2)) }
        val search = search()
        search.search("gba", "metroid")
        val hits = (settled(search) as SearchState.Results).hits
        assertEquals(ImageState.Unavailable, hits[0].image)
        assertEquals(listOf<Byte>(2), (hits[1].image as ImageState.Loaded).bytes.toList())
    }

    @Test
    fun `no game found is empty`() {
        answer = { _, _ -> SearchResult.Games(emptyList()) }
        val search = search()
        search.search("gba", "zzz")
        assertEquals(SearchState.Empty, settled(search))
    }

    @Test
    fun `each problem of the search is shown`() {
        for (kind in listOf(FetchProblem.TooFast, FetchProblem.Refused, FetchProblem.Unreachable)) {
            answer = { _, _ -> SearchResult.Problem(kind) }
            val search = search()
            search.search("gba", "metroid")
            assertEquals(SearchState.Problem(kind), settled(search))
        }
    }

    @Test
    fun `an unexpected failure is a problem and the next search works`() {
        answer = { _, _ -> error("boom") }
        val search = search()
        search.search("gba", "metroid")
        assertEquals(SearchState.Problem(FetchProblem.Unreachable), settled(search))
        answer = { _, _ -> games("Metroid") }
        search.search("gba", "metroid")
        assertEquals(listOf("Metroid"), settled(search).names())
    }

    @Test
    fun `the daily limit met on the search is remembered`() {
        answer = { _, _ -> SearchResult.Problem(FetchProblem.DailyLimit) }
        val search = search()
        search.search("gba", "metroid")
        settled(search)
        assertTrue(memory.isDailyLimited("me"))
    }

    @Test
    fun `nothing is asked while the daily limit holds`() {
        memory.rememberDailyLimit("me")
        val search = search()
        search.search("gba", "metroid")
        assertEquals(SearchState.Problem(FetchProblem.DailyLimit), settled(search))
        assertEquals(emptyList<String>(), asked.toList())
    }

    @Test
    fun `the daily limit of another login does not hold`() {
        memory.rememberDailyLimit("someone else")
        val search = search()
        search.search("gba", "metroid")
        assertEquals(listOf("Metroid", "Zero Mission"), settled(search).names())
    }

    @Test
    fun `the daily limit on an image stops the images, keeps what is loaded and is remembered`() {
        answer = { _, _ -> games("One", "Two", "Three") }
        image = { if (it.contains("Two")) ImageResult.DailyLimit else ImageResult.Image(byteArrayOf(3)) }
        val search = search()
        search.search("gba", "x")
        val state = settled(search) as SearchState.Results
        assertEquals(FetchProblem.DailyLimit, state.problem)
        assertTrue(state.hits[0].image is ImageState.Loaded)
        assertEquals(ImageState.Unavailable, state.hits[1].image)
        assertEquals(ImageState.Unavailable, state.hits[2].image)
        assertTrue(memory.isDailyLimited("me"))
        assertEquals(listOf("search gba x", "image https://x/One.png", "image https://x/Two.png"), asked.toList())
    }

    @Test
    fun `too fast on an image stops the images, keeps what is loaded and remembers nothing`() {
        answer = { _, _ -> games("One", "Two") }
        image = { if (it.contains("Two")) ImageResult.TooFast else ImageResult.Image(byteArrayOf(3)) }
        val search = search()
        search.search("gba", "x")
        val state = settled(search) as SearchState.Results
        assertEquals(FetchProblem.TooFast, state.problem)
        assertTrue(state.hits[0].image is ImageState.Loaded)
        assertEquals(ImageState.Unavailable, state.hits[1].image)
        assertEquals(false, memory.isDailyLimited("me"))
    }

    @Test
    fun `the images stop when the daily limit is met meanwhile by another request`() {
        answer = { _, _ -> games("One", "Two") }
        image = {
            memory.rememberDailyLimit("me")
            ImageResult.Image(byteArrayOf(3))
        }
        val search = search()
        search.search("gba", "x")
        val state = settled(search) as SearchState.Results
        assertEquals(FetchProblem.DailyLimit, state.problem)
        assertTrue(state.hits[0].image is ImageState.Loaded)
        assertEquals(ImageState.Unavailable, state.hits[1].image)
    }

    @Test
    fun `a search ignores and never writes what a game has no cover for`() {
        val key = GameKey("gba", 1)
        memory.rememberNoCover(key)
        memory.rememberNoAnswer(key)
        val search = search()
        search.search("gba", "metroid")
        settled(search)
        assertTrue(memory.hasNoCover(key))
        assertEquals(false, memory.hasNoCover(GameKey("gba", 2)))
        assertEquals(false, memory.isDailyLimited("me"))
    }

    @Test
    fun `a new search cancels the one running`() {
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        answer = { _, text ->
            if (text == "first") {
                started.complete(Unit)
                release.await()
            }
            games(text)
        }
        val search = search()
        search.search("gba", "first")
        runBlocking { withTimeout(5000) { started.await() } }
        val firstRun = runningRuns()
        search.search("gba", "second")
        release.complete(Unit)
        assertEquals(listOf("second"), settled(search).names())
        finished(firstRun)
        assertEquals(listOf("second"), search.state.value.names())
    }

    @Test
    fun `closing cancels the search, forgets the images and asks no later image`() {
        answer = { _, _ -> games("One", "Two", "Three") }
        val held = CompletableDeferred<Unit>()
        val letGo = CompletableDeferred<Unit>()
        image = {
            held.complete(Unit)
            letGo.await()
            ImageResult.Image(byteArrayOf(1))
        }
        val search = search()
        search.search("gba", "x")
        runBlocking { withTimeout(5000) { held.await() } }
        val run = runningRuns()
        search.close()
        letGo.complete(Unit)
        finished(run)
        assertEquals(SearchState.Idle, search.state.value)
        assertEquals(listOf("search gba x", "image https://x/One.png"), asked.toList())
    }

    @Test
    fun `after close a search that was checking the daily limit writes nothing`() {
        memory.rememberDailyLimit("me")
        blockingClock = true
        val search = search()
        search.search("gba", "metroid")
        entered.await()
        val run = runningRuns()
        search.close()
        blockingClock = false
        release.countDown()
        finished(run)
        assertEquals(SearchState.Idle, search.state.value)
    }

    @Test
    fun `a search replaced while checking the daily limit writes nothing`() {
        memory.rememberDailyLimit("me")
        blockingClock = true
        val search = search()
        search.search("gba", "first")
        entered.await()
        val run = runningRuns()
        blockingClock = false
        access = null
        search.search("gba", "second")
        release.countDown()
        finished(run)
        assertEquals(SearchState.Idle, search.state.value)
    }

    @Test
    fun `a search without access shows nothing`() {
        access = null
        val search = search()
        search.search("gba", "metroid")
        assertEquals(SearchState.Idle, search.state.value)
        assertEquals(emptyList<String>(), asked.toList())
    }

    @Test
    fun `the suggested name drops the tags in parentheses and brackets`() {
        assertEquals("Super Mario Bros.", suggestedName("Super Mario Bros. (USA) (Rev 1) [!]"))
        assertEquals("Final Fantasy VII", suggestedName("Final Fantasy VII [Disc 1]"))
    }

    @Test
    fun `the suggested name closes the gap a tag in the middle leaves`() {
        assertEquals("Mega Man X", suggestedName("Mega Man (Japan) X"))
    }

    @Test
    fun `the suggested name is the whole title when nothing would remain`() {
        assertEquals("(Unknown)", suggestedName("(Unknown)"))
        assertEquals("[BIOS] (World)", suggestedName("[BIOS] (World)"))
    }

    @Test
    fun `the suggested name keeps a title with no tag`() {
        assertEquals("Tetris", suggestedName("Tetris"))
    }
}
