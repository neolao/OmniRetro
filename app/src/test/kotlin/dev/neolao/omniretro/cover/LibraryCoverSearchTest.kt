package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections

class LibraryCoverSearchTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var clock = 1_000_000_000_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val complete = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("", ""))
    private val memory by lazy { LookupMemory(File(folder.root, "lookups.tsv"), { clock }) }
    private val missing = MissingCovers()
    private val asked = Collections.synchronizedList(mutableListOf<GameKey>())
    private val checked = Collections.synchronizedList(mutableListOf<String>())
    private val stored = Collections.synchronizedMap(mutableMapOf<GameKey, ByteArray>())
    private var access: ScreenScraperAccess? = complete
    private var library = listOf(game("a", 1), game("b", 2), game("c", 3))
    private var libretro: (String) -> LibretroCover = { LibretroCover.Absent }
    private var answer: (GameKey) -> ScreenScraperResult = { ScreenScraperResult.Found("https://x/${it.crc}.png") }
    private var beforeAnswer: suspend (GameKey) -> Unit = {}
    private var beforeStore: suspend (GameKey) -> Unit = {}

    @After
    fun tearDown() = scope.cancel()

    private fun game(
        title: String,
        crc: Long,
        system: String = "gba",
    ) = Game(title, "folder", "$title.gba", "$title.gba", system, crc)

    private fun search() =
        LibraryCoverSearch(
            scope = scope,
            access = { access },
            games = { library },
            missing = missing,
            checkLibretro = {
                checked.add(it)
                libretro(it)
            },
            asker =
                CoverAsker(
                    isKept = { it in stored },
                    lookup = { _, system, crc ->
                        val key = GameKey(system, crc)
                        asked.add(key)
                        beforeAnswer(key)
                        answer(key)
                    },
                    download = { ImageResult.Image(byteArrayOf(7)) },
                    store = { key, bytes ->
                        beforeStore(key)
                        stored[key] = bytes
                        true
                    },
                    gate = RequestGate {},
                    memory = memory,
                ),
        )

    private fun finished(search: LibraryCoverSearch) =
        runBlocking {
            withTimeout(5000) { search.state.first { it is LibrarySearchState.Ended || it == LibrarySearchState.Idle } }
        }

    private fun running(
        search: LibraryCoverSearch,
        expected: LibrarySearchState.Running,
    ) = runBlocking { withTimeout(5000) { search.state.first { it == expected } } }

    private fun keys(vararg crcs: Long) = crcs.map { GameKey("gba", it) }

    @Test
    fun `every missing cover of the library is asked in order and counted`() {
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(3), finished(search))
        assertEquals(keys(1, 2, 3), asked.toList())
        assertEquals(keys(1, 2, 3).toSet(), stored.keys)
    }

    @Test
    fun `an empty library ends with no cover found`() {
        library = emptyList()
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0), finished(search))
    }

    @Test
    fun `nothing starts without an access`() {
        access = null
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Idle, search.state.value)
        assertTrue(asked.isEmpty())
        assertTrue(checked.isEmpty())
    }

    @Test
    fun `a game with a kept cover is neither checked nor asked`() {
        stored[GameKey("gba", 2)] = byteArrayOf(1)
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(2), finished(search))
        assertEquals(keys(1, 3), asked.toList())
        assertEquals(2, checked.size)
    }

    @Test
    fun `a game remembered with no cover or no answer is neither checked nor asked`() {
        memory.rememberNoCover(GameKey("gba", 1))
        memory.rememberNoAnswer(GameKey("gba", 2))
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(1), finished(search))
        assertEquals(keys(3), asked.toList())
        assertEquals(1, checked.size)
    }

    @Test
    fun `a game of a console ScreenScraper does not know is skipped`() {
        library = listOf(game("a", 1, "arcade"), game("b", 2))
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(1), finished(search))
        assertEquals(keys(2), asked.toList())
        assertEquals(1, checked.size)
    }

    @Test
    fun `a game with a libretro cover is not asked`() {
        libretro = { LibretroCover.Present }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0), finished(search))
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a game whose libretro cover is not known is not asked`() {
        library = listOf(game("a", 1), game("b", 2))
        libretro = { LibretroCover.Unknown }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0), finished(search))
        assertTrue(asked.isEmpty())
        assertTrue(checked.all { it !in missing })
    }

    @Test
    fun `three libretro checks in a row that fail end the search as unreachable`() {
        library = listOf(game("a", 1), game("b", 2), game("c", 3), game("d", 4))
        libretro = { LibretroCover.Unknown }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0, FetchProblem.Unreachable), finished(search))
        assertEquals(3, checked.size)
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a libretro check that works between failures resets their count`() {
        library = listOf(game("a", 1), game("b", 2), game("c", 3), game("d", 4))
        var checks = 0
        libretro = {
            checks++
            if (checks == 2) LibretroCover.Present else LibretroCover.Unknown
        }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0), finished(search))
        assertEquals(4, checked.size)
    }

    @Test
    fun `a libretro address not found is remembered as missing and the game asked`() {
        val search = search()
        search.start()
        finished(search)
        assertEquals(3, checked.size)
        assertTrue(checked.all { it in missing })
    }

    @Test
    fun `an address already known missing is asked without being checked`() {
        val address = coverUrl("gba", "b")!!
        missing.add(address)
        val search = search()
        search.start()
        finished(search)
        assertFalse(address in checked)
        assertEquals(keys(1, 2, 3), asked.toList())
    }

    @Test
    fun `the progress counts each game gone through with or without a cover`() {
        library = listOf(game("a", 1), game("b", 2), game("c", 3))
        answer = { if (it.crc == 1L) ScreenScraperResult.NoCover else ScreenScraperResult.Found("https://x") }
        val third = CompletableDeferred<Unit>()
        beforeAnswer = { if (it.crc == 3L) third.await() }
        val search = search()
        search.start()
        running(search, LibrarySearchState.Running(2, 3, 1))
        third.complete(Unit)
        assertEquals(LibrarySearchState.Ended(2), finished(search))
    }

    @Test
    fun `the progress starts at zero with the total`() {
        val first = CompletableDeferred<Unit>()
        beforeAnswer = { first.await() }
        val search = search()
        search.start()
        running(search, LibrarySearchState.Running(0, 3, 0))
        first.complete(Unit)
        finished(search)
    }

    /** Waits for the end of every coroutine the search launched, stopped or not. */
    private fun joinRuns() =
        runBlocking {
            withTimeout(5000) {
                scope.coroutineContext[Job]!!
                    .children
                    .toList()
                    .forEach { it.join() }
            }
        }

    @Test
    fun `stopping keeps the covers found and a stopped run asks no more and never publishes`() {
        val inSecond = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()
        beforeAnswer = {
            if (it.crc == 2L) {
                inSecond.complete(Unit)
                // The run goes on after the stop, as one that does not see it at once would.
                withContext(NonCancellable) { second.await() }
            }
        }
        val search = search()
        search.start()
        runBlocking { withTimeout(5000) { inSecond.await() } }
        search.stop()
        assertEquals(LibrarySearchState.Ended(1), search.state.value)
        second.complete(Unit)
        joinRuns()
        assertEquals(LibrarySearchState.Ended(1), search.state.value)
        assertEquals(keys(1, 2), asked.toList())
        assertEquals(setOf(GameKey("gba", 1)), stored.keys)
    }

    @Test
    fun `stopping while a cover is stored shows what the row showed`() {
        val inStore = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        beforeStore = {
            if (it.crc == 2L) {
                inStore.complete(Unit)
                release.await()
            }
        }
        val search = search()
        search.start()
        runBlocking { withTimeout(5000) { inStore.await() } }
        val shown = search.state.value as LibrarySearchState.Running
        search.stop()
        joinRuns()
        assertEquals(LibrarySearchState.Ended(shown.found), search.state.value)
    }

    @Test
    fun `an exception of a libretro check ends the search as unreachable and keeps the count`() {
        libretro = { if (it == coverUrl("gba", "b")) error("broken") else LibretroCover.Absent }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(1, FetchProblem.Unreachable), finished(search))
        assertEquals(keys(1), asked.toList())
    }

    @Test
    fun `starting without an access after a search ended gives idle`() {
        val search = search()
        search.start()
        finished(search)
        access = null
        search.start()
        assertEquals(LibrarySearchState.Idle, search.state.value)
    }

    @Test
    fun `turning ScreenScraper off during a libretro check sends no request and ends idle`() {
        libretro = {
            if (it == coverUrl("gba", "b")) access = null
            LibretroCover.Absent
        }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Idle, finished(search))
        assertEquals(keys(1), asked.toList())
    }

    @Test
    fun `a game kept while the search checked its libretro cover is not asked`() {
        libretro = {
            if (it == coverUrl("gba", "b")) stored[GameKey("gba", 2)] = byteArrayOf(1)
            LibretroCover.Absent
        }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(2), finished(search))
        assertEquals(keys(1, 3), asked.toList())
    }

    @Test
    fun `starting again skips what is kept and remembered`() {
        answer = { if (it.crc == 2L) ScreenScraperResult.NoCover else ScreenScraperResult.Found("https://x") }
        val search = search()
        search.start()
        finished(search)
        asked.clear()
        library = library + game("d", 4)
        search.start()
        assertEquals(LibrarySearchState.Ended(1), finished(search))
        assertEquals(keys(4), asked.toList())
    }

    @Test
    fun `starting while it runs does not start a second search`() {
        val first = CompletableDeferred<Unit>()
        beforeAnswer = { first.await() }
        val search = search()
        search.start()
        running(search, LibrarySearchState.Running(0, 3, 0))
        search.start()
        first.complete(Unit)
        finished(search)
        assertEquals(keys(1, 2, 3), asked.toList())
    }

    @Test
    fun `each problem ends the search with the games left unasked`() {
        val problems =
            mapOf(
                ScreenScraperResult.TooFast to FetchProblem.TooFast,
                ScreenScraperResult.DailyLimit to FetchProblem.DailyLimit,
                ScreenScraperResult.Refused to FetchProblem.Refused,
                ScreenScraperResult.Unreachable to FetchProblem.Unreachable,
            )
        for ((result, problem) in problems) {
            asked.clear()
            answer = { if (it.crc == 2L) result else ScreenScraperResult.Found("https://x") }
            clock += 2 * 24 * 60 * 60 * 1000L
            val search = search()
            search.start()
            assertEquals("$result", LibrarySearchState.Ended(1, problem), finished(search))
            assertEquals("$result", keys(1, 2), asked.toList())
            stored.clear()
        }
    }

    @Test
    fun `a daily limit met earlier ends the search before asking`() {
        memory.rememberDailyLimit("")
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0, FetchProblem.DailyLimit), finished(search))
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `three games in a row without an answer end the search`() {
        library = listOf(game("a", 1), game("b", 2), game("c", 3), game("d", 4))
        answer = { ScreenScraperResult.NoAnswer }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0, FetchProblem.Unreachable), finished(search))
        assertEquals(keys(1, 2, 3), asked.toList())
    }

    @Test
    fun `a game answered between two without an answer resets the count`() {
        library = listOf(game("a", 1), game("b", 2), game("c", 3), game("d", 4))
        answer = { if (it.crc == 3L) ScreenScraperResult.NoCover else ScreenScraperResult.NoAnswer }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Ended(0), finished(search))
        assertEquals(keys(1, 2, 3, 4), asked.toList())
    }

    @Test
    fun `the search stops when the access goes away`() {
        beforeAnswer = { if (it.crc == 1L) access = null }
        val search = search()
        search.start()
        assertEquals(LibrarySearchState.Idle, finished(search))
        assertEquals(keys(1), asked.toList())
    }
}
