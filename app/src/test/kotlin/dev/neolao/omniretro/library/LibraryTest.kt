package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private fun gameIndex(vararg games: Pair<String, String>): LibraryIndex =
    LibraryIndex(
        games.groupBy({ it.first }, { it.second }).mapValues { (_, names) ->
            FolderIndex(true, names.associateWith { LibraryEntry(1, 1, 1, "gba", "$it.gba") })
        },
    )

class LibraryTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var stored = LibraryIndex()
    private val saved = CopyOnWriteArrayList<LibraryIndex>()
    private var saveFailure: Exception? = null
    private val errors = CopyOnWriteArrayList<Throwable>()
    private var scanFailure: RuntimeException? = null
    private var loadFailure: RuntimeException? = null
    private var folders = listOf("A")
    private val scanned = CopyOnWriteArrayList<LibraryIndex>()
    private var scanResult = gameIndex("A" to "zelda")
    private var scanStarted = CountDownLatch(1)
    private var scanGate: CountDownLatch? = null
    private var scanScript: (onEntry: (FoundEntry) -> Unit) -> Unit = {}
    private var onSave: () -> Unit = {}
    private var gamesOfFailure: RuntimeException? = null
    private val snapshots = CopyOnWriteArrayList<Pair<List<String>, Int>>()

    @After
    fun tearDown() = scope.cancel()

    private fun library() =
        Library(
            scope = scope,
            load = {
                loadFailure?.let { failure -> throw failure }
                stored
            },
            save = {
                saved += it
                onSave()
                saveFailure?.let { failure -> throw failure }
            },
            romFolders = { folders.map { RomFolderSource(it, null) { "ROMs" } } },
            gamesOf = {
                gamesOfFailure?.let { failure -> throw failure }
                visibleGames(it, emptyMap(), emptyMap(), listOf("gba")) { _, _, _ -> false }
            },
            countOf = { countPlayable(it, listOf("gba")) { _, _, _ -> false } },
            scan = { _, previous, onEntry ->
                scanned += previous
                scanStarted.countDown()
                scanGate?.await(5, TimeUnit.SECONDS)
                scanScript(onEntry)
                scanFailure?.let { failure -> throw failure }
                scanResult
            },
            onError = { errors += it },
        )

    private fun Library.awaitState(predicate: (LibraryState) -> Boolean): LibraryState =
        runBlocking { withTimeout(5000) { state.first(predicate) } }

    private fun Library.awaitIdle(): LibraryState = awaitState { it.loaded && !it.scanning }

    @Test
    fun `shows the stored games before any scan`() {
        stored = gameIndex("A" to "metroid")
        val library = library()
        val state = library.awaitState { it.loaded }
        assertEquals(listOf("metroid"), state.games.map { it.title })
        assertTrue(scanned.isEmpty())
    }

    @Test
    fun `a scan starts from the stored index and publishes and saves its result`() {
        stored = gameIndex("A" to "metroid")
        val library = library()
        library.requestScan()
        val state = library.awaitIdle()
        assertEquals(listOf(stored), scanned.toList())
        assertEquals(listOf("zelda"), state.games.map { it.title })
        assertEquals(listOf(scanResult), saved.toList())
    }

    @Test
    fun `a request while a scan runs makes exactly one more scan`() {
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        library.requestScan()
        scanGate!!.countDown()
        library.awaitIdle()
        assertEquals(2, scanned.size)
    }

    @Test
    fun `several requests while a scan runs still make exactly one more scan`() {
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        library.requestScan()
        library.requestScan()
        library.requestScan()
        scanGate!!.countDown()
        library.awaitIdle()
        assertEquals(2, scanned.size)
    }

    @Test
    fun `counts each completed scan`() {
        val library = library()
        library.requestScan()
        library.awaitIdle()
        library.requestScan()
        library.awaitIdle()
        assertEquals(2, library.state.value.completedScans)
    }

    @Test
    fun `requests merged into a running scan end with one more count`() {
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        library.requestScan()
        library.requestScan()
        scanGate!!.countDown()
        library.awaitIdle()
        assertEquals(1, library.state.value.completedScans)
        assertEquals(2, scanned.size)
    }

    @Test
    fun `a request after a scan ended starts a new scan`() {
        val library = library()
        library.requestScan()
        library.awaitIdle()
        library.requestScan()
        library.awaitIdle()
        assertEquals(2, scanned.size)
    }

    @Test
    fun `the previous games stay shown during a scan`() {
        stored = gameIndex("A" to "metroid")
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        val during = library.state.value
        scanGate!!.countDown()
        assertTrue(during.scanning)
        assertEquals(listOf("metroid"), during.games.map { it.title })
    }

    @Test
    fun `a removed folder's games disappear at once, while a scan is still running`() {
        scanResult = gameIndex("A" to "zelda", "B" to "mario")
        folders = listOf("A", "B")
        val library = library()
        library.requestScan()
        assertEquals(listOf("mario", "zelda"), library.awaitIdle().games.map { it.title })
        scanGate = CountDownLatch(1)
        folders = listOf("A")
        library.foldersChanged()
        val state = library.awaitState { it.games.size == 1 }
        assertTrue(state.scanning)
        assertEquals(listOf("zelda"), state.games.map { it.title })
        scanGate!!.countDown()
        library.awaitIdle()
    }

    @Test
    fun `a scan that ends after a folder was removed does not bring its games back`() {
        scanResult = gameIndex("A" to "zelda", "B" to "mario")
        folders = listOf("A", "B")
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        folders = listOf("A")
        library.foldersChanged()
        scanGate!!.countDown()
        val state = library.awaitIdle()
        assertEquals(listOf("zelda"), state.games.map { it.title })
    }

    @Test
    fun `knows whether a folder is set`() {
        folders = emptyList()
        val library = library()
        assertFalse(library.awaitState { it.loaded }.hasFolders)
        folders = listOf("A")
        library.foldersChanged()
        assertTrue(library.awaitState { it.hasFolders }.hasFolders)
    }

    @Test
    fun `lists the folders the last scan could not reach and hides their games`() {
        scanResult =
            LibraryIndex(
                mapOf(
                    "A" to FolderIndex(true, mapOf("z.gba" to LibraryEntry(1, 1, 1, "gba", "z.gba"))),
                    "B" to FolderIndex(false, mapOf("m.gba" to LibraryEntry(1, 1, 1, "gba", "m.gba"))),
                ),
            )
        folders = listOf("A", "B")
        val library = library()
        library.requestScan()
        val state = library.awaitIdle()
        assertEquals(setOf("B"), state.unreachable)
        assertEquals(listOf("z"), state.games.map { it.title })
    }

    @Test
    fun `a failure to save the index is reported and the games are still shown`() {
        saveFailure = IOException("disk full")
        val library = library()
        library.requestScan()
        val state = library.awaitIdle()
        assertEquals(listOf("zelda"), state.games.map { it.title })
        assertEquals(listOf("disk full"), errors.map { it.message })
    }

    @Test
    fun `scans again after a failure to save the index`() {
        saveFailure = IOException("disk full")
        val library = library()
        library.requestScan()
        library.awaitIdle()
        saveFailure = null
        library.requestScan()
        library.awaitIdle()
        assertEquals(2, scanned.size)
        assertEquals(2, saved.size)
    }

    @Test
    fun `a scan that throws is reported and the next request scans again`() {
        scanFailure = IllegalStateException("boom")
        val library = library()
        library.requestScan()
        val failed = library.awaitIdle()
        assertFalse(failed.scanning)
        assertTrue(failed.showEmptyState)
        assertEquals(listOf("boom"), errors.map { it.message })

        scanFailure = null
        library.requestScan()
        val state = library.awaitIdle()
        assertEquals(2, scanned.size)
        assertEquals(listOf("zelda"), state.games.map { it.title })
    }

    @Test
    fun `an unexpected failure after a scan still frees the scanner for the next request`() {
        saveFailure = IllegalStateException("disk gone")
        val library = library()
        library.requestScan()
        val failed = library.awaitState { it.scanned }
        assertFalse(failed.scanning)

        saveFailure = null
        library.requestScan()
        library.awaitState { saved.size == 2 }
        assertEquals(2, scanned.size)
    }

    @Test
    fun `a failing load starts from an empty index and later scans still run`() {
        loadFailure = IllegalStateException("corrupt index")
        val library = library()
        library.requestScan()
        val state = library.awaitIdle()
        assertEquals(listOf("corrupt index"), errors.map { it.message })
        assertEquals(listOf(LibraryIndex()), scanned.toList())
        assertEquals(listOf("zelda"), state.games.map { it.title })
    }

    @Test
    fun `shows no empty state while a scan runs, even with nothing loaded`() {
        scanGate = CountDownLatch(1)
        val library = library()
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        val during = library.awaitState { it.loaded }
        scanGate!!.countDown()
        assertFalse(during.showEmptyState)
    }

    @Test
    fun `shows the empty state once a scan completed with no game`() {
        scanResult = LibraryIndex()
        val library = library()
        library.requestScan()
        assertTrue(library.awaitIdle().showEmptyState)
    }

    @Test
    fun `keeps the empty state during a rescan once a scan completed with no game`() {
        scanResult = LibraryIndex()
        val library = library()
        library.requestScan()
        library.awaitIdle()
        scanGate = CountDownLatch(1)
        scanStarted = CountDownLatch(1)
        library.requestScan()
        assertTrue(scanStarted.await(5, TimeUnit.SECONDS))
        val during = library.state.value
        scanGate!!.countDown()
        assertTrue(during.scanning)
        assertTrue(during.showEmptyState)
    }

    @Test
    fun `shows no empty state when there are games or before the index is loaded`() {
        assertFalse(LibraryState(loaded = false).showEmptyState)
        val game = Game("t", "A", "t.gba", "t.gba", "gba", 1)
        assertFalse(LibraryState(games = listOf(game), loaded = true).showEmptyState)
    }

    @Test
    fun `may still find games until the index is loaded, then only during the first scan`() {
        assertTrue(LibraryState(loaded = false).mayStillFindGames)
        assertTrue(LibraryState(loaded = true, scanning = true, scanned = false).mayStillFindGames)
        assertFalse(LibraryState(loaded = true, scanning = true, scanned = true).mayStillFindGames)
        assertFalse(LibraryState(loaded = true, scanning = false).mayStillFindGames)
    }

    private fun found(
        name: String,
        read: Boolean = true,
        folderId: String = "A",
    ) = FoundEntry(folderId, name, LibraryEntry(1, 1, 1, "gba", "$name.gba"), read)

    private fun Library.snapshot() {
        val state = state.value
        snapshots += state.games.map { it.title } to state.found
    }

    @Test
    fun `lists the games one by one while scanning and counts them`() {
        val library = library()
        scanResult = gameIndex("A" to "a", "A" to "b", "A" to "c")
        scanScript = { onEntry ->
            for (name in listOf("a", "b", "c")) {
                onEntry(found(name))
                library.snapshot()
            }
        }
        library.requestScan()
        val state = library.awaitIdle()

        assertEquals(
            listOf(listOf("a") to 1, listOf("a", "b") to 2, listOf("a", "b", "c") to 3),
            snapshots.toList(),
        )
        assertEquals(0, state.found)
        assertEquals(listOf("a", "b", "c"), state.games.map { it.title })
    }

    @Test
    fun `keeps a game whose file vanished until the scan ends`() {
        stored = gameIndex("A" to "kept", "A" to "gone")
        scanResult = gameIndex("A" to "kept")
        val library = library()
        scanScript = { onEntry ->
            onEntry(found("kept", read = true))
            library.snapshot()
        }
        library.requestScan()
        val state = library.awaitIdle()

        assertEquals(listOf(listOf("gone", "kept") to 1), snapshots.toList())
        assertEquals(listOf("kept"), state.games.map { it.title })
    }

    @Test
    fun `publishes unchanged entries only every 50`() {
        scanResult = gameIndex("A" to "g0")
        val library = library()
        scanScript = { onEntry ->
            for (number in 1..49) {
                onEntry(found("g$number", read = false))
            }
            library.snapshot()
            onEntry(found("g50", read = false))
            library.snapshot()
        }
        library.requestScan()
        library.awaitIdle()

        assertEquals(0, snapshots[0].second)
        assertEquals(50, snapshots[1].second)
        assertEquals(50, snapshots[1].first.size)
    }

    @Test
    fun `does not bring back the games of a folder removed during the scan`() {
        folders = listOf("A", "B")
        scanResult = gameIndex("A" to "a", "A" to "a2")
        val library = library()
        scanScript = { onEntry ->
            onEntry(found("a"))
            onEntry(found("b", folderId = "B"))
            folders = listOf("A")
            onEntry(found("a2"))
            library.snapshot()
        }
        library.requestScan()
        library.awaitIdle()

        assertEquals(listOf(listOf("a", "a2") to 2), snapshots.toList())
    }

    @Test
    fun `restarts the count at zero for a second round`() {
        val library = library()
        var round = 0
        scanResult = gameIndex("A" to "a", "A" to "b")
        scanScript = { onEntry ->
            round += 1
            if (round == 1) {
                library.requestScan()
            }
            library.snapshot()
            onEntry(found("a"))
            onEntry(found("b"))
            library.snapshot()
        }
        library.requestScan()
        library.awaitIdle()

        assertEquals(
            listOf(emptyList<String>() to 0, listOf("a", "b") to 2, listOf("a", "b") to 0, listOf("a", "b") to 2),
            snapshots.toList(),
        )
    }

    @Test
    fun `falls back to the last index when a scan fails after finding games`() {
        stored = gameIndex("A" to "old")
        scanFailure = IllegalStateException("boom")
        val library = library()
        scanScript = { onEntry ->
            onEntry(found("new"))
            library.snapshot()
        }
        library.requestScan()
        val state = library.awaitIdle()

        assertEquals(listOf(listOf("new", "old") to 1), snapshots.toList())
        assertEquals(listOf("old"), state.games.map { it.title })
        assertEquals(0, state.found)
        assertFalse(state.scanning)
        assertEquals(1, errors.size)
    }

    @Test
    fun `keeps the pass count while scanning until the scanner is released`() {
        val library = library()
        scanResult = gameIndex("A" to "a", "A" to "b")
        scanScript = { onEntry ->
            onEntry(found("a"))
            onEntry(found("b"))
        }
        onSave = { library.snapshot() }
        library.requestScan()
        val state = library.awaitIdle()

        assertEquals(listOf(listOf("a", "b") to 2), snapshots.toList())
        assertTrue(state.scanned)
        assertEquals(0, state.found)
    }

    @Test
    fun `clears scanning even when the final publish fails`() {
        val library = library()
        val seen = library.startRecordingStates()
        onSave = { gamesOfFailure = IllegalStateException("boom") }
        library.requestScan()
        val state = library.awaitIdle()
        seen.awaitRecorded(1)

        assertFalse(state.scanning)
        assertTrue(state.scanned)
        assertEquals(0, state.found)
        assertEquals(listOf(1), seen.endedCounts())
    }

    private fun Library.startRecordingStates(): List<LibraryState> {
        val seen = CopyOnWriteArrayList<LibraryState>()
        scope.launch(Dispatchers.Unconfined) { state.collect { seen += it } }
        return seen
    }

    /** Waits for the recorder itself, which may lag the flow's value. */
    private fun List<LibraryState>.awaitRecorded(count: Int) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (lastOrNull()?.completedScans != count) {
            assertTrue("no recorded state with count $count", System.nanoTime() < deadline)
            Thread.sleep(1)
        }
    }

    /** The count of each ended state, in order: a scan ending in two updates shows one with a stale count. */
    private fun List<LibraryState>.endedCounts() = filter { it.scanned && !it.scanning }.map { it.completedScans }

    @Test
    fun `ends a scan once, with its count`() {
        val library = library()
        val seen = library.startRecordingStates()
        library.requestScan()
        seen.awaitRecorded(1)
        assertEquals(listOf(1), seen.endedCounts())
    }

    @Test
    fun `ends two scans in a row with counts one and two`() {
        val library = library()
        val seen = library.startRecordingStates()
        library.requestScan()
        seen.awaitRecorded(1)
        library.requestScan()
        seen.awaitRecorded(2)
        assertEquals(listOf(1, 2), seen.endedCounts())
    }
}
