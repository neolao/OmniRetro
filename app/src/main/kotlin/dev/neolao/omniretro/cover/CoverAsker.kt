package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val FAILURES_BEFORE_PROBLEM = 3

/** What asking ScreenScraper for one game's cover came to. */
sealed interface Asked {
    data object Stored : Asked

    /** Nothing kept and nothing wrong: no usable cover, remembered, or a download or store failed, asked again later. */
    data object NotStored : Asked

    /** The access went away: nothing more was asked. */
    data object NoAccess : Asked

    /** The game is remembered as unanswered for 24 hours. */
    data object NoAnswer : Asked

    data class Problem(
        val kind: FetchProblem,
    ) : Asked
}

/** Failures of one user of [CoverAsker] in a row: three mean the service cannot be reached at all. */
class FailuresInARow {
    private var inARow = 0

    /** Records a failure; the problem that must stop the one asking once there are three in a row, else null. */
    fun failed(): FetchProblem? {
        inARow++
        if (inARow < FAILURES_BEFORE_PROBLEM) {
            return null
        }
        inARow = 0
        return FetchProblem.Unreachable
    }

    fun reset() {
        inARow = 0
    }
}

/** The problem that must stop the one asking after [asked], null when it can go on. */
fun FailuresInARow.problemAfter(asked: Asked): FetchProblem? {
    if (asked is Asked.Problem) {
        reset()
        return asked.kind
    }
    if (asked == Asked.NoAnswer) {
        return failed()
    }
    reset()
    return null
}

private sealed interface Turn {
    /** Nothing was asked. */
    class Stopped(
        val asked: Asked,
    ) : Turn

    class Looked(
        val used: ScreenScraperAccess,
        val result: ScreenScraperResult,
    ) : Turn
}

/**
 * Asks ScreenScraper for the cover of one game by its content and keeps it, each request through the [gate]. What is
 * learnt is written to [memory]: no usable cover, no answer, the daily limit of the login.
 */
class CoverAsker(
    private val isKept: suspend (GameKey) -> Boolean,
    private val lookup: suspend (ScreenScraperAccess, String, Long) -> ScreenScraperResult,
    private val download: suspend (String) -> ImageResult,
    private val store: suspend (GameKey, ByteArray) -> Boolean,
    private val gate: RequestGate,
    private val memory: LookupMemory,
) {
    // Lookup, image and store together: another caller must see the cover kept before it checks the same game.
    private val oneGame = Mutex()

    /** Whether the game can be asked: ScreenScraper knows its system, its cover is not kept, and it is not remembered. */
    suspend fun mayAsk(key: GameKey): Boolean {
        if (screenScraperSystemId(key.system) == null) {
            return false
        }
        if (isKept(key)) {
            return false
        }
        return !memory.hasNoCover(key) && !memory.hasNoAnswer(key)
    }

    /**
     * Asks for the cover of [key]. At its turn in the gate, before the lookup, the [access] is read and the game checked
     * again, since another user may have handled it while this one waited. A problem met with an access replaced since
     * says nothing of the new one: it is dropped. Anything unexpected is a problem: a caller must never die half done.
     */
    suspend fun ask(
        key: GameKey,
        access: () -> ScreenScraperAccess?,
    ): Asked {
        try {
            return oneGame.withLock { fetch(key, access) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return Asked.Problem(FetchProblem.Unreachable)
        }
    }

    private suspend fun fetch(
        key: GameKey,
        access: () -> ScreenScraperAccess?,
    ): Asked {
        val turn = gate.takeTurn { lookupTurn(key, access) }
        return when (turn) {
            is Turn.Stopped -> turn.asked
            is Turn.Looked -> afterLookup(key, turn, access)
        }
    }

    private suspend fun afterLookup(
        key: GameKey,
        turn: Turn.Looked,
        access: () -> ScreenScraperAccess?,
    ): Asked {
        val asked = answered(key, turn, access)
        if (asked is Asked.Problem && access() != turn.used) {
            return Asked.NotStored
        }
        return asked
    }

    /** At its turn: the checks that the wait may have changed, then the lookup. */
    private suspend fun lookupTurn(
        key: GameKey,
        access: () -> ScreenScraperAccess?,
    ): Turn {
        val used = access()
        if (used == null) {
            return Turn.Stopped(Asked.NoAccess)
        }
        if (!mayAsk(key)) {
            return Turn.Stopped(Asked.NotStored)
        }
        if (memory.isDailyLimited(used.account.login)) {
            return Turn.Stopped(Asked.Problem(FetchProblem.DailyLimit))
        }
        return Turn.Looked(used, lookup(used, key.system, key.crc))
    }

    private suspend fun answered(
        key: GameKey,
        turn: Turn.Looked,
        access: () -> ScreenScraperAccess?,
    ): Asked =
        when (val result = turn.result) {
            is ScreenScraperResult.Found -> keepIfWanted(key, result.coverAddress, turn.used, access)
            ScreenScraperResult.NoCover -> {
                memory.rememberNoCover(key)
                Asked.NotStored
            }
            ScreenScraperResult.DailyLimit -> dailyLimit(turn.used)
            ScreenScraperResult.NoAnswer -> {
                memory.rememberNoAnswer(key)
                Asked.NoAnswer
            }
            ScreenScraperResult.TooFast -> Asked.Problem(FetchProblem.TooFast)
            ScreenScraperResult.Refused -> Asked.Problem(FetchProblem.Refused)
            ScreenScraperResult.Unreachable -> Asked.Problem(FetchProblem.Unreachable)
        }

    private fun dailyLimit(access: ScreenScraperAccess): Asked {
        memory.rememberDailyLimit(access.account.login)
        return Asked.Problem(FetchProblem.DailyLimit)
    }

    private suspend fun keepIfWanted(
        key: GameKey,
        address: String,
        used: ScreenScraperAccess,
        access: () -> ScreenScraperAccess?,
    ): Asked {
        if (access() == null) {
            return Asked.NoAccess
        }
        return keep(key, address, used)
    }

    /** A failed download or store is not remembered: a restart asks again. */
    private suspend fun keep(
        key: GameKey,
        address: String,
        access: ScreenScraperAccess,
    ): Asked =
        when (val image = gate.takeTurn { download(address) }) {
            is ImageResult.Image -> stored(key, image.bytes)
            ImageResult.NoImage -> {
                memory.rememberNoCover(key)
                Asked.NotStored
            }
            ImageResult.TooFast -> Asked.Problem(FetchProblem.TooFast)
            ImageResult.DailyLimit -> dailyLimit(access)
            ImageResult.Failed -> Asked.NotStored
        }

    private suspend fun stored(
        key: GameKey,
        bytes: ByteArray,
    ): Asked {
        if (store(key, bytes)) {
            return Asked.Stored
        }
        return Asked.NotStored
    }
}
