package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val NO_ANSWERS_BEFORE_PAUSE = 3

enum class FetchProblem {
    /** The service asks to slow down; [CoverFetcher.resume] tries again. */
    TooFast,

    /** The quota of the day is spent: no lookup for 24 hours. */
    DailyLimit,
    Refused,
    Unreachable,
}

sealed interface FetchState {
    data object Idle : FetchState

    data object Working : FetchState

    /** Fetching waits for [CoverFetcher.resume] or [CoverFetcher.startOver]. */
    data class Problem(
        val kind: FetchProblem,
    ) : FetchState
}

/** [found] is the number of covers kept since the process started. */
data class FetchStatus(
    val state: FetchState,
    val found: Int,
)

/**
 * Fetches the covers of the requested games from ScreenScraper, one at a time in the order requested, [delayBetween]
 * each. [access] is null when covers are not wanted from it. A game is asked once until [startOver], and not at all when
 * its cover [isKept] or when [memory] says ScreenScraper has no usable cover for it or gave no answer for it lately. A
 * problem pauses the queue, with the game it met still first; with the daily limit [memory] also refuses every lookup
 * of that login for 24 hours, so [resume] tries again by itself once they are over.
 */
class CoverFetcher(
    private val scope: CoroutineScope,
    private val access: () -> ScreenScraperAccess?,
    private val isKept: suspend (GameKey) -> Boolean,
    private val lookup: suspend (ScreenScraperAccess, String, Long) -> ScreenScraperResult,
    private val download: suspend (String) -> ImageResult,
    private val store: suspend (GameKey, ByteArray) -> Boolean,
    private val delayBetween: suspend () -> Unit,
    private val memory: LookupMemory,
) {
    private val lock = Any()
    private val queue = ArrayDeque<GameKey>()
    private val requested = mutableSetOf<GameKey>()
    private var running = false

    // Kept when the queue empties: games are often requested one by one.
    private var noAnswersInARow = 0
    private val current = MutableStateFlow(FetchStatus(FetchState.Idle, 0))
    val status: StateFlow<FetchStatus> = current

    /** Queues [key] unless it was already requested or the service cannot know its system. */
    fun request(key: GameKey) {
        if (screenScraperSystemId(key.system) == null) {
            return
        }
        synchronized(lock) {
            if (requested.add(key)) {
                queue.addLast(key)
                if (current.value.state !is FetchState.Problem) {
                    startWorker()
                }
            }
        }
    }

    /** Tries the paused queue again after a problem that can pass by itself; a refused access needs [startOver]. */
    fun resume() {
        synchronized(lock) {
            val state = current.value.state
            if (state is FetchState.Problem && state.kind != FetchProblem.Refused) {
                startWorker()
            }
        }
    }

    /** Forgets the requests and the problem, after the access or the kept covers changed. */
    fun startOver() {
        synchronized(lock) {
            queue.clear()
            requested.clear()
            noAnswersInARow = 0
            current.update { it.copy(found = 0) }
            if (!running) {
                current.update { it.copy(state = FetchState.Idle) }
            }
        }
    }

    private fun startWorker() {
        if (running) {
            return
        }
        running = true
        current.update { it.copy(state = FetchState.Working) }
        scope.launch { work() }
    }

    private suspend fun work() {
        while (true) {
            val key = nextOrFinish()
            if (key == null) {
                return
            }
            if (isKept(key)) {
                continue
            }
            val used = access()
            if (used == null) {
                // Covers went off while queued: forget the game so that turning them on asks again.
                forget(key)
                continue
            }
            if (memory.hasNoCover(key) || memory.hasNoAnswer(key)) {
                continue
            }
            if (memory.isDailyLimited(used.account.login)) {
                pause(key, FetchProblem.DailyLimit)
                return
            }
            val problem = fetchOrFail(key, used)
            // A problem met with an access replaced since then says nothing of the new one.
            if (problem != null && access() == used) {
                pause(key, problem)
                return
            }
            delayBetween()
        }
    }

    private fun forget(key: GameKey) {
        synchronized(lock) { requested.remove(key) }
    }

    /** [fetch], with anything unexpected a pause too: the worker must never die with [running] still set. */
    private suspend fun fetchOrFail(
        key: GameKey,
        access: ScreenScraperAccess,
    ): FetchProblem? {
        try {
            return fetch(key, access)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return FetchProblem.Unreachable
        }
    }

    private fun nextOrFinish(): GameKey? =
        synchronized(lock) {
            val key = queue.removeFirstOrNull()
            if (key == null) {
                running = false
                current.update { it.copy(state = FetchState.Idle) }
            }
            key
        }

    private fun pause(
        key: GameKey,
        problem: FetchProblem,
    ) {
        synchronized(lock) {
            running = false
            queue.addFirst(key)
            current.update { it.copy(state = FetchState.Problem(problem)) }
        }
    }

    /** The problem that must pause the fetching, null when it can go on. */
    private suspend fun fetch(
        key: GameKey,
        access: ScreenScraperAccess,
    ): FetchProblem? {
        val result = lookup(access, key.system, key.crc)
        if (result != ScreenScraperResult.NoAnswer) {
            noAnswersInARow = 0
        }
        return when (result) {
            is ScreenScraperResult.Found -> keep(key, result.coverAddress, access)
            ScreenScraperResult.NoCover -> {
                memory.rememberNoCover(key)
                null
            }
            ScreenScraperResult.TooFast -> FetchProblem.TooFast
            ScreenScraperResult.DailyLimit -> dailyLimit(access)
            ScreenScraperResult.Refused -> FetchProblem.Refused
            ScreenScraperResult.NoAnswer -> noAnswer(key)
            ScreenScraperResult.Unreachable -> FetchProblem.Unreachable
        }
    }

    /** The game is skipped for 24 hours; three in a row mean the service is not answering at all. */
    private fun noAnswer(key: GameKey): FetchProblem? {
        memory.rememberNoAnswer(key)
        noAnswersInARow++
        if (noAnswersInARow < NO_ANSWERS_BEFORE_PAUSE) {
            return null
        }
        noAnswersInARow = 0
        return FetchProblem.Unreachable
    }

    private fun dailyLimit(access: ScreenScraperAccess): FetchProblem {
        memory.rememberDailyLimit(access.account.login)
        return FetchProblem.DailyLimit
    }

    /**
     * Downloads and stores the cover. An address with no usable image is remembered like a game with no cover; a failed
     * download or store is only skipped, so that a restart asks again.
     */
    private suspend fun keep(
        key: GameKey,
        address: String,
        access: ScreenScraperAccess,
    ): FetchProblem? {
        when (val image = download(address)) {
            is ImageResult.Image -> {
                if (store(key, image.bytes)) {
                    current.update { it.copy(found = it.found + 1) }
                }
                return null
            }
            ImageResult.NoImage -> {
                memory.rememberNoCover(key)
                return null
            }
            ImageResult.TooFast -> return FetchProblem.TooFast
            ImageResult.DailyLimit -> return dailyLimit(access)
            ImageResult.Failed -> return null
        }
    }
}
