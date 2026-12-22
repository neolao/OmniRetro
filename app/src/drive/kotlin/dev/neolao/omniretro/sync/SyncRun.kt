package dev.neolao.omniretro.sync

import java.io.IOException

/** A file on Drive; [modified] is the time the save was written, whichever device sent it. */
data class RemoteFile(
    val id: String,
    val system: String,
    val name: String,
    val md5: String,
    val modified: Long,
)

/** The saves on Drive. Blocking; every failure is a [DriveException]. */
interface RemoteSaves {
    fun list(): List<RemoteFile>

    fun download(file: RemoteFile): ByteArray

    /** Sends [bytes] as [path], in place of [replaced] when it is already there. */
    fun upload(
        path: SavePath,
        bytes: ByteArray,
        modified: Long?,
        replaced: RemoteFile?,
    )
}

/** [conflicts] were changed on both sides, [failed] could not be read or written here; not [complete] when asked to stop. */
class SyncReport(
    val conflicts: List<SavePath>,
    val failed: List<SavePath>,
    val complete: Boolean,
)

/**
 * Brings the files of [game] (of every game when null) up to date on both sides, one by one, and notes each in [record].
 * A file that cannot be read or written here is reported and skipped; a failure of Drive ends the sync with a [DriveException], and a save
 * folder that cannot be listed with another [IOException].
 * [stopped] is asked before each file, and before anything is written here.
 */
suspend fun runSync(
    remote: RemoteSaves,
    local: LocalSaves,
    record: SyncRecord,
    game: GameFiles?,
    stopped: () -> Boolean,
): SyncReport {
    val there = remote.list().associateBy { SavePath(it.system, it.name) }.filterKeys { game == null || game.holds(it) }
    val conflicts = mutableListOf<SavePath>()
    val failed = mutableListOf<SavePath>()
    for (path in (local.paths(game) + there.keys).distinct()) {
        if (stopped()) {
            return SyncReport(conflicts, failed, complete = false)
        }
        val file = FileSync(remote, local, record, path, there[path], stopped)
        when (file.run()) {
            FileOutcome.Done -> Unit
            FileOutcome.Conflict -> conflicts.add(path)
            FileOutcome.Failed -> failed.add(path)
        }
    }
    return SyncReport(conflicts, failed, complete = !stopped())
}

private enum class FileOutcome { Done, Conflict, Failed }

private class FileSync(
    private val remote: RemoteSaves,
    private val local: LocalSaves,
    private val record: SyncRecord,
    private val path: SavePath,
    private val there: RemoteFile?,
    private val stopped: () -> Boolean,
) {
    suspend fun run(): FileOutcome {
        val known = record.known(path)
        val here: LocalFile?
        try {
            here = local.look(path, known)
        } catch (e: IOException) {
            return FileOutcome.Failed
        }
        val action = decideSync(here?.md5, here?.modified, there?.md5, there?.modified ?: 0, known?.md5)
        return when (action) {
            SyncAction.Skip -> {
                if (here != null && here.md5 == there?.md5) {
                    record.remember(path, SyncedFile(here.md5, here.modified))
                }
                FileOutcome.Done
            }
            SyncAction.Upload -> upload(FileOutcome.Done)
            SyncAction.Download -> download(there!!, here, FileOutcome.Done)
            SyncAction.ConflictKeepRemote -> download(there!!, here, FileOutcome.Conflict)
            SyncAction.ConflictKeepLocal -> keepLocal(there!!)
        }
    }

    private suspend fun keepLocal(loser: RemoteFile): FileOutcome {
        val bytes = fetch(loser)
        try {
            if (!local.keepLoser(path, bytes, stopped)) {
                return FileOutcome.Done
            }
        } catch (e: IOException) {
            return FileOutcome.Failed
        }
        return upload(FileOutcome.Conflict)
    }

    private suspend fun upload(outcome: FileOutcome): FileOutcome {
        val content: LocalContent?
        try {
            content = local.read(path)
        } catch (e: IOException) {
            return FileOutcome.Failed
        }
        // Deleted meanwhile, or never written to: there is nothing to send.
        if (content == null || content.bytes.isEmpty()) {
            return FileOutcome.Done
        }
        remote.upload(path, content.bytes, content.modified, there)
        record.remember(path, SyncedFile(content.md5, content.modified))
        return outcome
    }

    private suspend fun download(
        file: RemoteFile,
        here: LocalFile?,
        outcome: FileOutcome,
    ): FileOutcome {
        val bytes = fetch(file)
        val written: SyncedFile?
        try {
            written = local.replace(path, here?.md5, bytes, keepState = outcome == FileOutcome.Conflict, stopped)
        } catch (e: IOException) {
            return FileOutcome.Failed
        }
        // Left alone: the game was played meanwhile, or the sync stopped. The next one looks at it again.
        if (written == null) {
            return FileOutcome.Done
        }
        record.remember(path, written)
        return outcome
    }

    private fun fetch(file: RemoteFile): ByteArray {
        val bytes = remote.download(file)
        if (md5Of(bytes) != file.md5) {
            throw DriveException(DriveProblem.DriveError, "${file.name} was damaged on its way from Drive")
        }
        return bytes
    }
}
