package dev.neolao.omniretro.cover

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val TAGS = Regex("\\([^)]*\\)|\\[[^]]*]")
private val SPACES = Regex("\\s+")

/** [title] without its (…) and […] tags; the whole title when nothing would remain. */
fun suggestedName(title: String): String {
    val name = title.replace(TAGS, " ").replace(SPACES, " ").trim()
    if (name.isEmpty()) {
        return title
    }
    return name
}

sealed interface ImageState {
    data object Waiting : ImageState

    class Loaded(
        val bytes: ByteArray,
    ) : ImageState

    data object Unavailable : ImageState
}

data class SearchHit(
    val name: String,
    val console: String,
    val image: ImageState,
)

sealed interface SearchState {
    data object Idle : SearchState

    data object Searching : SearchState

    data object Empty : SearchState

    data class Problem(
        val kind: FetchProblem,
    ) : SearchState

    /** [problem] is set when the images stopped before the end. */
    data class Results(
        val hits: List<SearchHit>,
        val problem: FetchProblem? = null,
    ) : SearchState
}

/**
 * Searches ScreenScraper by name for the player: the games found at once, then their images one after the other in
 * that order. Every request goes through [gate]. Nothing is asked while [memory] says the login is daily limited, and
 * the daily limit is remembered when met; what is remembered about games without a cover is neither read nor written.
 * A new [search] or [close] cancels the one running, which can no longer change the state. Calls block on [memory]'s
 * file: [scope] runs on the IO dispatcher.
 */
class CoverSearch(
    private val scope: CoroutineScope,
    private val access: () -> ScreenScraperAccess?,
    private val gate: RequestGate,
    private val memory: LookupMemory,
    private val searchGames: suspend (ScreenScraperAccess, String, String) -> SearchResult,
    private val download: suspend (String) -> ImageResult,
) {
    private val current = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = current
    private var currentRun: Run? = null

    /** Searches [text] among the games of [system], or of every system when ScreenScraper has no id for it. */
    @Synchronized
    fun search(
        system: String,
        text: String,
    ) {
        currentRun?.cancel()
        val used = access()
        if (used == null) {
            currentRun = null
            current.value = SearchState.Idle
            return
        }
        current.value = SearchState.Searching
        val run = Run(used, system, text)
        currentRun = run
        run.start()
    }

    /** Cancels the search running and forgets what it found. */
    @Synchronized
    fun close() {
        currentRun?.cancel()
        currentRun = null
        current.value = SearchState.Idle
    }

    /** One search, writing the state only while it is the current one. */
    private inner class Run(
        private val used: ScreenScraperAccess,
        private val system: String,
        private val text: String,
    ) {
        private var job: Job? = null
        private val login = used.account.login

        fun start() {
            job = scope.launch { execute() }
        }

        fun cancel() {
            job?.cancel()
        }

        private fun publish(change: (SearchState) -> SearchState) {
            synchronized(this@CoverSearch) {
                if (currentRun === this) {
                    current.update(change)
                }
            }
        }

        /** [runSearch], with anything unexpected a problem: the screen must never wait for a search that died. */
        private suspend fun execute() {
            try {
                runSearch()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                publish { SearchState.Problem(FetchProblem.Unreachable) }
            }
        }

        private suspend fun runSearch() {
            if (memory.isDailyLimited(login)) {
                publish { SearchState.Problem(FetchProblem.DailyLimit) }
                return
            }
            when (val result = gate.takeTurn { searchGames(used, system, text) }) {
                is SearchResult.Problem -> {
                    if (result.kind == FetchProblem.DailyLimit) {
                        memory.rememberDailyLimit(login)
                    }
                    publish { SearchState.Problem(result.kind) }
                }
                is SearchResult.Games -> loadImages(result.games)
            }
        }

        private suspend fun loadImages(games: List<FoundGame>) {
            if (games.isEmpty()) {
                publish { SearchState.Empty }
                return
            }
            val waiting = games.map { SearchHit(it.name, it.console, ImageState.Waiting) }
            publish { SearchState.Results(waiting) }
            for ((index, game) in games.withIndex()) {
                val problem = loadImage(index, game)
                if (problem != null) {
                    stopImages(problem)
                    return
                }
            }
        }

        /** The problem that stops the images, null when they can go on. */
        private suspend fun loadImage(
            index: Int,
            game: FoundGame,
        ): FetchProblem? {
            if (memory.isDailyLimited(login)) {
                return FetchProblem.DailyLimit
            }
            when (val image = gate.takeTurn { download(game.coverAddress) }) {
                is ImageResult.Image -> setImage(index, ImageState.Loaded(image.bytes))
                ImageResult.NoImage, ImageResult.Failed -> setImage(index, ImageState.Unavailable)
                ImageResult.TooFast -> return FetchProblem.TooFast
                ImageResult.DailyLimit -> {
                    memory.rememberDailyLimit(login)
                    return FetchProblem.DailyLimit
                }
            }
            return null
        }

        private fun setImage(
            index: Int,
            image: ImageState,
        ) {
            publish { state ->
                if (state !is SearchState.Results) {
                    return@publish state
                }
                val hits = state.hits.toMutableList()
                hits[index] = hits[index].copy(image = image)
                state.copy(hits = hits)
            }
        }

        /** The images not loaded yet will not be: they show as unavailable beside the [problem]. */
        private fun stopImages(problem: FetchProblem) {
            publish { state ->
                if (state !is SearchState.Results) {
                    return@publish state
                }
                SearchState.Results(state.hits.map { it.unavailableIfWaiting() }, problem)
            }
        }

        private fun SearchHit.unavailableIfWaiting(): SearchHit {
            if (image != ImageState.Waiting) {
                return this
            }
            return copy(image = ImageState.Unavailable)
        }
    }
}
