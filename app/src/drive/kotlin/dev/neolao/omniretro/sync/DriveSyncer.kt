package dev.neolao.omniretro.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** Longer, the game starts with the saves of this device. */
private const val GAME_WAIT_MS = 20_000L

/** Where the player stands with Google. */
sealed interface SignInState {
    /** The build holds no Google client. */
    data object NotConfigured : SignInState

    /** [failure] tells why the last sign-in ended, null when there was none. */
    data class SignedOut(
        val failure: SignInResult? = null,
    ) : SignInState

    data object AskingCode : SignInState

    data class WaitingForPlayer(
        val code: SignInCode,
    ) : SignInState

    data object SignedIn : SignInState
}

/** Why the last sync did not bring everything up to date. */
enum class SyncProblem { NoNetwork, AccessLost, StorageFull, DriveError, SaveFolder, SomeFiles, TooSlow }

data class DriveStatus(
    val signIn: SignInState,
    val syncing: Boolean = false,
    val waitingForGame: Boolean = false,
    val lastSyncAt: Long? = null,
    val problem: SyncProblem? = null,
    /** Changed on both sides, until a game started once with them shown. */
    val conflicts: List<SavePath> = emptyList(),
)

/** The save folder of the moment; [id] tells it from another one. */
class OpenedSaves(
    val id: String,
    val saves: LocalSaves,
)

/** One sync asked for: [stopped] makes it end before its next file. */
private class Run {
    @Volatile
    var stopped = false
}

/**
 * Signs in and runs the syncs, one at a time, in [scope]; [status] says where it stands. [openSaves] gives null when the
 * save folder cannot be reached.
 */
class DriveSyncer(
    private val files: DriveFiles,
    private val client: GoogleClient?,
    private val systems: Collection<String>,
    private val http: Http,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val gameWaitMs: Long = GAME_WAIT_MS,
    private val openSaves: suspend () -> OpenedSaves?,
) {
    private val oneAtATime = Mutex()

    // A sign-out and the end of a sync both change the account file: one at a time, so a sign-out is never undone.
    private val accountLock = Any()
    private val runs = mutableSetOf<Run>()
    private var signInJob: Job? = null

    // A sync of every game may find a conflict just as a game starts: it is dropped only at the start after that one.
    private var shownConflicts = emptySet<SavePath>()
    private val mutableStatus = MutableStateFlow(initialStatus())
    val status: StateFlow<DriveStatus> = mutableStatus.asStateFlow()

    private fun initialStatus(): DriveStatus {
        if (client == null) {
            return DriveStatus(SignInState.NotConfigured)
        }
        val account = files.account()
        if (account == null) {
            return DriveStatus(SignInState.SignedOut())
        }
        return DriveStatus(SignInState.SignedIn, lastSyncAt = account.lastSyncAt)
    }

    private val signedIn get() = status.value.signIn == SignInState.SignedIn

    fun startSignIn() {
        if (client == null) {
            return
        }
        signInJob?.cancel()
        mutableStatus.value = DriveStatus(SignInState.AskingCode)
        signInJob =
            scope.launch {
                val result =
                    GoogleSignIn(http, client, now).signIn { code ->
                        ensureActive()
                        mutableStatus.value = DriveStatus(SignInState.WaitingForPlayer(code))
                    }
                ensureActive()
                finishSignIn(result)
            }
    }

    private fun finishSignIn(result: SignInResult) {
        if (result !is SignInResult.SignedIn) {
            mutableStatus.value = DriveStatus(SignInState.SignedOut(result))
            return
        }
        files.clear()
        try {
            files.keepAccount(DriveAccount(result.refreshToken))
        } catch (e: IOException) {
            mutableStatus.value = DriveStatus(SignInState.SignedOut(SignInResult.Rejected))
            return
        }
        mutableStatus.value = DriveStatus(SignInState.SignedIn)
        syncAll()
    }

    fun cancelSignIn() {
        signInJob?.cancel()
        mutableStatus.value = DriveStatus(SignInState.SignedOut())
    }

    /** Forgets the account here and asks Google to forget the app; no save is deleted on either side. */
    fun signOut() {
        val account = files.account()
        stopRuns()
        synchronized(accountLock) {
            files.clear()
            mutableStatus.value = DriveStatus(SignInState.SignedOut())
        }
        if (client != null && account != null) {
            scope.launch { GoogleSignIn(http, client, now).revoke(account.refreshToken) }
        }
    }

    /** Syncs every game in the background, from the start when a sync is already running. */
    fun syncAll() {
        if (!signedIn) {
            return
        }
        stopRuns()
        start(game = null)
    }

    /** Syncs [game] before it starts; returns after a while whatever happens, and the sync then writes nothing more here. */
    suspend fun beforeGame(game: GameFiles) {
        if (!signedIn) {
            return
        }
        stopRuns()
        val shown = shownConflicts
        mutableStatus.update { it.copy(waitingForGame = true, conflicts = it.conflicts - shown) }
        val (run, job) = start(game)
        try {
            val ended =
                withTimeoutOrNull(gameWaitMs) {
                    job.join()
                    true
                }
            if (ended == null) {
                mutableStatus.update { it.copy(problem = SyncProblem.TooSlow) }
            }
        } finally {
            run.stopped = true
            shownConflicts = status.value.conflicts.toSet()
            mutableStatus.update { it.copy(waitingForGame = false) }
        }
    }

    private fun stopRuns() {
        synchronized(runs) { runs.forEach { it.stopped = true } }
    }

    private fun start(game: GameFiles?): Pair<Run, Job> {
        val run = Run()
        synchronized(runs) { runs.add(run) }
        val job =
            scope.launch {
                try {
                    oneAtATime.withLock { sync(run, game) }
                } finally {
                    synchronized(runs) { runs.remove(run) }
                }
            }
        return Pair(run, job)
    }

    private suspend fun sync(
        run: Run,
        game: GameFiles?,
    ) {
        val account = files.account()
        if (run.stopped || client == null || account == null) {
            return
        }
        mutableStatus.update { it.copy(syncing = true) }
        var problem: SyncProblem? = null
        var report: SyncReport? = null
        try {
            report = syncSaves(run, client, account, game)
            if (report == null) {
                problem = SyncProblem.SaveFolder
            } else if (report.failed.isNotEmpty()) {
                problem = SyncProblem.SomeFiles
            }
        } catch (e: DriveException) {
            problem = problemOf(e.problem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            problem = SyncProblem.SaveFolder
        } catch (e: SecurityException) {
            // The grant of the picked save folder was taken back.
            problem = SyncProblem.SaveFolder
        } catch (e: RuntimeException) {
            problem = SyncProblem.DriveError
        }
        settle(run, game, account, report, problem)
    }

    /** Null when the save folder cannot be reached. */
    private suspend fun syncSaves(
        run: Run,
        client: GoogleClient,
        account: DriveAccount,
        game: GameFiles?,
    ): SyncReport? {
        val opened = openSaves()
        if (opened == null) {
            return null
        }
        val google = GoogleSignIn(http, client, now)
        val drive = DriveSaves(http, systems) { google.accessToken(account.refreshToken) }
        val record = files.record(opened.id)
        try {
            return runSync(drive, opened.saves, record, game) { run.stopped }
        } finally {
            keepRecordOf(account, opened.id, record)
        }
    }

    /** Not when the player signed out, or in another account, meanwhile: the record went with the account. A write failure only costs a new comparison of every file. */
    private fun keepRecordOf(
        account: DriveAccount,
        folderId: String,
        record: SyncRecord,
    ) {
        synchronized(accountLock) {
            if (files.account()?.refreshToken != account.refreshToken) {
                return
            }
            try {
                files.keepRecord(folderId, record)
            } catch (e: IOException) {
                // Nothing else can be done: the next sync compares the files again.
            }
        }
    }

    private fun settle(
        run: Run,
        game: GameFiles?,
        account: DriveAccount,
        report: SyncReport?,
        problem: SyncProblem?,
    ) {
        synchronized(accountLock) {
            if (files.account()?.refreshToken != account.refreshToken) {
                return
            }
            if (problem == SyncProblem.AccessLost) {
                files.clear()
                mutableStatus.value = DriveStatus(SignInState.SignedOut(), problem = problem)
                return
            }
            val conflicts = report?.conflicts.orEmpty()
            mutableStatus.update { it.copy(syncing = false, conflicts = (it.conflicts + conflicts).distinct()) }
            if (run.stopped) {
                return
            }
            mutableStatus.update { it.copy(problem = problem) }
            if (problem == null && game == null) {
                val time = now()
                try {
                    files.keepAccount(account.copy(lastSyncAt = time))
                } catch (e: IOException) {
                    // Only the time shown in the settings is lost after a restart.
                }
                mutableStatus.update { it.copy(lastSyncAt = time) }
            }
        }
    }

    private fun problemOf(problem: DriveProblem): SyncProblem =
        when (problem) {
            DriveProblem.NoNetwork -> SyncProblem.NoNetwork
            DriveProblem.AccessLost -> SyncProblem.AccessLost
            DriveProblem.StorageFull -> SyncProblem.StorageFull
            DriveProblem.DriveError -> SyncProblem.DriveError
        }
}
