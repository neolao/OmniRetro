package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.key
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface LibrarySearchState {
    /** Nothing started, or the search stopped because ScreenScraper was turned off. */
    data object Idle : LibrarySearchState

    /** [done] games of the [total] gone through, with or without a cover. */
    data class Running(
        val done: Int,
        val total: Int,
        val found: Int,
    ) : LibrarySearchState

    /** [problem] is set when the search stopped on it before the end. */
    data class Ended(
        val found: Int,
        val problem: FetchProblem? = null,
    ) : LibrarySearchState
}

/**
 * Looks on ScreenScraper through the [asker], one game at a time, for the cover of every game of the library as listed
 * when [start] is called that the asker may ask, whose libretro cover is missing ([checkLibretro]; the addresses found
 * missing are added to [missing]). A problem, [stop], or ScreenScraper turned off ([access] null) ends it. A search
 * stopped never changes the state.
 */
class LibraryCoverSearch(
    private val scope: CoroutineScope,
    private val access: () -> ScreenScraperAccess?,
    private val games: () -> List<Game>,
    private val missing: MissingCovers,
    private val checkLibretro: suspend (String) -> LibretroCover,
    private val asker: CoverAsker,
) {
    private val current = MutableStateFlow<LibrarySearchState>(LibrarySearchState.Idle)
    val state: StateFlow<LibrarySearchState> = current
    private var currentRun: Run? = null

    /** Does nothing while a search runs. */
    @Synchronized
    fun start() {
        if (current.value is LibrarySearchState.Running) {
            return
        }
        if (access() == null) {
            current.value = LibrarySearchState.Idle
            return
        }
        val listed = games()
        val run = Run(listed)
        currentRun = run
        current.value = LibrarySearchState.Running(0, listed.size, 0)
        run.start()
    }

    /** Ends the search running, keeping the covers it found. */
    @Synchronized
    fun stop() {
        currentRun?.cancel()
        currentRun = null
        val running = current.value
        if (running is LibrarySearchState.Running) {
            current.value = LibrarySearchState.Ended(running.found)
        }
    }

    /** One search, writing the state only while it is the current one. */
    private inner class Run(
        private val listed: List<Game>,
    ) {
        private var job: Job? = null
        private var found = 0
        private val noAnswers = FailuresInARow()
        private val failedChecks = FailuresInARow()

        fun start() {
            job = scope.launch { execute() }
        }

        fun cancel() {
            job?.cancel()
        }

        private fun publish(next: LibrarySearchState) {
            synchronized(this@LibraryCoverSearch) {
                if (currentRun === this) {
                    current.value = next
                }
            }
        }

        /** [runAll], with anything unexpected a problem: the screen must never wait for a search that died. */
        private suspend fun execute() {
            try {
                publish(runAll())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                publish(LibrarySearchState.Ended(found, FetchProblem.Unreachable))
            }
        }

        private suspend fun runAll(): LibrarySearchState {
            for ((index, game) in listed.withIndex()) {
                val ended = searchGame(game)
                if (ended != null) {
                    return ended
                }
                publish(LibrarySearchState.Running(index + 1, listed.size, found))
            }
            return LibrarySearchState.Ended(found)
        }

        /** The state that ends the search, null when it goes on. */
        private suspend fun searchGame(game: Game): LibrarySearchState? {
            if (access() == null) {
                return LibrarySearchState.Idle
            }
            if (!asker.mayAsk(game.key)) {
                return null
            }
            val cover = checkedLibretroCover(game)
            if (cover == LibretroCover.Unknown) {
                return endedBy(failedChecks.failed())
            }
            failedChecks.reset()
            if (cover == LibretroCover.Present) {
                return null
            }
            val asked = asker.ask(game.key, access)
            if (asked == Asked.NoAccess) {
                return LibrarySearchState.Idle
            }
            if (asked == Asked.Stored) {
                found++
            }
            return endedBy(noAnswers.problemAfter(asked))
        }

        private fun endedBy(problem: FetchProblem?): LibrarySearchState? {
            if (problem == null) {
                return null
            }
            return LibrarySearchState.Ended(found, problem)
        }

        /** The libretro cover of the game, asked to the network unless its address is known missing. */
        private suspend fun checkedLibretroCover(game: Game): LibretroCover {
            val address = missing.possibleAddress(game.coverUrl())
            if (address == null) {
                return LibretroCover.Absent
            }
            val cover = checkLibretro(address)
            if (cover == LibretroCover.Absent) {
                missing.add(address)
            }
            return cover
        }
    }
}
