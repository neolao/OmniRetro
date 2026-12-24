package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FetchProblem { OverQuota, Refused, Unreachable }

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
 * its cover [isKept]. A problem pauses the queue, with the game it met still first.
 */
class CoverFetcher(
    private val scope: CoroutineScope,
    private val access: () -> ScreenScraperAccess?,
    private val isKept: suspend (GameKey) -> Boolean,
    private val lookup: suspend (ScreenScraperAccess, String, Long) -> ScreenScraperResult,
    private val download: suspend (String) -> ByteArray?,
    private val store: suspend (GameKey, ByteArray) -> Boolean,
    private val delayBetween: suspend () -> Unit,
) {
    private val lock = Any()
    private val queue = ArrayDeque<GameKey>()
    private val requested = mutableSetOf<GameKey>()
    private var running = false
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
    ): FetchProblem? =
        when (val result = lookup(access, key.system, key.crc)) {
            is ScreenScraperResult.Found -> {
                keep(key, result.coverAddress)
                null
            }
            ScreenScraperResult.NoCover -> null
            ScreenScraperResult.OverQuota -> FetchProblem.OverQuota
            ScreenScraperResult.Refused -> FetchProblem.Refused
            ScreenScraperResult.Unreachable -> FetchProblem.Unreachable
        }

    /** One image that fails is skipped, and not asked again until [startOver]. */
    private suspend fun keep(
        key: GameKey,
        address: String,
    ) {
        val image = download(address)
        if (image != null && store(key, image)) {
            current.update { it.copy(found = it.found + 1) }
        }
    }
}
