package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
 * Fetches the covers of the requested games from ScreenScraper through the [asker], one at a time in the order
 * requested. [access] is null when covers are not to be asked on their own. A game is asked once until [startOver], and
 * not at all when the [asker] says it may not be. A problem pauses the queue, with the game it met still first; with the daily limit the lookups of that
 * login are refused for 24 hours, so [resume] tries again by itself once they are over.
 */
class CoverFetcher(
    private val scope: CoroutineScope,
    private val access: () -> ScreenScraperAccess?,
    private val asker: CoverAsker,
) {
    private val lock = Any()
    private val queue = ArrayDeque<GameKey>()
    private val requested = mutableSetOf<GameKey>()
    private var running = false

    // Kept when the queue empties: games are often requested one by one.
    private val noAnswers = FailuresInARow()
    private val current = MutableStateFlow(FetchStatus(FetchState.Idle, 0))
    val status: StateFlow<FetchStatus> = current

    /** Queues [key] unless it was already requested. */
    fun request(key: GameKey) {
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
            noAnswers.reset()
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
            if (!asker.mayAsk(key)) {
                continue
            }
            val asked = asker.ask(key, access)
            if (asked == Asked.NoAccess) {
                // Covers went off while queued: forget the game so that turning them on asks again.
                forget(key)
                continue
            }
            if (asked == Asked.Stored) {
                current.update { it.copy(found = it.found + 1) }
            }
            val problem = noAnswers.problemAfter(asked)
            if (problem != null) {
                pause(key, problem)
                return
            }
        }
    }

    private fun forget(key: GameKey) {
        synchronized(lock) { requested.remove(key) }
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
}
