package dev.neolao.omniretro.sync

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.neolao.omniretro.R
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.save.SaveRoot
import dev.neolao.omniretro.save.backupsFolder
import dev.neolao.omniretro.save.isSaveName
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.settings.saveRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.io.IOException
import dev.neolao.omniretro.settings.Settings as AppSettings

private const val APP_STORAGE = "app"

/** [SaveSync] with the Google Drive of the player, over the save folder of the moment. */
class DriveSync(
    private val context: Context,
) : SaveSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncer =
        DriveSyncer(
            DriveFiles(File(context.filesDir, "drive")),
            clientOf(context),
            KNOWN_SYSTEMS,
            NetworkHttp(),
            scope,
        ) {
            openSaves()
        }

    override val notice: StateFlow<String?> = syncer.status.map(::noticeOf).stateIn(scope, SharingStarted.Eagerly, null)

    override val settingsTitle = R.string.drive_title

    @Composable
    override fun Settings() {
        val status by syncer.status.collectAsState()
        DriveSection(status, syncer::startSignIn, syncer::cancelSignIn, syncer::syncAll, syncer::signOut)
    }

    override suspend fun beforeGame(
        system: String,
        saveBaseName: String,
    ) {
        syncer.beforeGame(GameFiles(system, saveBaseName))
        // The library, where the notice shows, is about to be covered by the game.
        val text = noticeOf(syncer.status.value)
        if (text != null) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        }
    }

    override fun syncAll() = syncer.syncAll()

    private fun noticeOf(status: DriveStatus): String? {
        if (status.waitingForGame) {
            return context.getString(R.string.drive_before_game)
        }
        val lines = mutableListOf<String>()
        if (status.problem != null) {
            lines.add(context.getString(problemText(status.problem)))
        }
        val (saves, states) = status.conflicts.partition { isSaveName(it.name) }
        if (saves.isNotEmpty()) {
            lines.add(context.getString(R.string.drive_conflict_saves, saves.joinToString { it.name }))
        }
        if (states.isNotEmpty()) {
            lines.add(context.getString(R.string.drive_conflict_states, states.joinToString { it.name }))
        }
        if (lines.isEmpty()) {
            return null
        }
        return lines.joinToString("\n")
    }

    private fun openSaves(): OpenedSaves? {
        val id = AppSettings(context).saveFolderUri ?: APP_STORAGE
        val folder =
            when (val root = saveRoot(context)) {
                is SaveRoot.AppStorage -> root.folder
                is SaveRoot.Chosen -> root.folder
                SaveRoot.Unavailable -> return null
            }
        val saves =
            LocalSaves(folder, KNOWN_SYSTEMS.toList(), saveLock) { system ->
                val backups = backupsFolder(context.filesDir, system, create = true)
                if (backups == null) {
                    throw IOException("Cannot create the folder of the previous saves")
                }
                backups
            }
        return OpenedSaves(id, saves)
    }
}

/** Null when the build was made without one. */
private fun clientOf(context: Context): GoogleClient? {
    val id = context.getString(R.string.drive_client_id)
    if (id.isEmpty()) {
        return null
    }
    return GoogleClient(id, context.getString(R.string.drive_client_secret))
}

fun problemText(problem: SyncProblem): Int =
    when (problem) {
        SyncProblem.NoNetwork -> R.string.drive_problem_network
        SyncProblem.AccessLost -> R.string.drive_problem_access
        SyncProblem.StorageFull -> R.string.drive_problem_full
        SyncProblem.DriveError -> R.string.drive_problem_drive
        SyncProblem.SaveFolder -> R.string.drive_problem_folder
        SyncProblem.SomeFiles -> R.string.drive_problem_files
        SyncProblem.TooSlow -> R.string.drive_problem_slow
    }
