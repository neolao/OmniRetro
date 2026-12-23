package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.folder.SCRATCH_PREFIX
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** One lock for every read and write of a save, shared by all game screens and processes of the app. */
val saveLock = SaveLock()

private const val PROBE_NAME = SCRATCH_PREFIX + "omniretro-probe" + SAVE_EXTENSION

sealed interface SaveRead {
    data class Loaded(
        val bytes: ByteArray,
    ) : SaveRead

    data object Missing : SaveRead

    /** The save exists but cannot be read: it must never be treated as [Missing]. */
    data class Unreadable(
        val cause: Exception,
    ) : SaveRead
}

sealed interface SaveWrite {
    data object Written : SaveWrite

    data object Skipped : SaveWrite

    /** The folder's save changed during the session: it was kept and the session's bytes were set aside. */
    data object Conflict : SaveWrite

    /** The save could not be backed up: it was kept and the session's bytes were set aside. */
    data object BackupFailed : SaveWrite

    data class Failed(
        val cause: Exception,
    ) : SaveWrite
}

/**
 * Scratch names of one save: [tempName] while being written, [completeName] once fully written and
 * synced, [previousName] for the old save while it is swapped. Syncthing never syncs names starting with `.syncthing.`; the hash
 * keeps them short, as the save name may already be close to the file name length limit.
 */
private fun scratchName(
    name: String,
    extension: String,
): String {
    val hash = MessageDigest.getInstance("SHA-256").digest(name.toByteArray())
    return SCRATCH_PREFIX + "omniretro-" + hash.take(4).joinToString("") { "%02x".format(it) } + extension
}

internal fun tempName(name: String) = scratchName(name, ".tmp")

internal fun completeName(name: String) = scratchName(name, ".new")

internal fun previousName(name: String) = scratchName(name, ".bak")

private fun deleteIfPresent(
    dir: Folder,
    name: String,
) {
    val entry = dir.find(name)
    if (entry != null) {
        dir.delete(entry)
    }
}

/** Gives back a save interrupted between its steps, then looks [name] up exactly. */
fun readSave(
    dir: Folder,
    name: String,
): SaveRead {
    try {
        recover(dir, name)
        val entry = dir.find(name)
        if (entry == null) {
            return SaveRead.Missing
        }
        return SaveRead.Loaded(dir.read(entry))
    } catch (e: IOException) {
        return SaveRead.Unreadable(e)
    }
}

/**
 * Renames [from] to [to] and checks the provider kept the name: a provider may pick another one,
 * in which case the document is put back under [from] and the move fails. Entries are found by name
 * each time: a provider may change the id of a renamed document.
 */
private fun move(
    dir: Folder,
    from: String,
    to: String,
) {
    val entry = dir.find(from)
    if (entry == null) {
        throw IOException("$from is missing")
    }
    val given = dir.rename(entry, to)
    if (given == to) {
        return
    }
    try {
        val stray = dir.find(given)
        if (stray != null) {
            dir.rename(stray, from)
        }
    } catch (e: IOException) {
        // The move already fails and is reported; the stray document cannot be helped further.
    }
    throw IOException("$from named $given instead of $to")
}

/**
 * Settles a save interrupted between its steps. A save in place stays authoritative: the interrupted
 * write is dropped. Without one, a complete copy is promoted, else the backup is restored; a temp file
 * never marked complete is dropped.
 */
private fun recover(
    dir: Folder,
    name: String,
) {
    val complete = completeName(name)
    val backup = previousName(name)
    if (dir.find(name) == null) {
        if (dir.find(complete) != null) {
            move(dir, complete, name)
        } else if (dir.find(backup) != null) {
            move(dir, backup, name)
        }
    }
    deleteIfPresent(dir, tempName(name))
    deleteIfPresent(dir, complete)
    deleteIfPresent(dir, backup)
}

sealed interface StateDeletion {
    data object Deleted : StateDeletion

    /** There was no such state: it is gone already. */
    data object Missing : StateDeletion

    /** [name] is not a state name: nothing was touched. */
    data object Refused : StateDeletion

    data class Failed(
        val cause: Exception,
    ) : StateDeletion
}

/**
 * Deletes the state file [name] and its scratch files, after [recover] so that a leftover complete copy
 * or backup is not renamed back by the next read. Any name that is not a state name is [StateDeletion.Refused],
 * so a save, a scratch file or a conflict copy can never be deleted through here.
 */
fun deleteStateFile(
    dir: Folder,
    name: String,
): StateDeletion {
    if (!isStateName(name)) {
        return StateDeletion.Refused
    }
    try {
        recover(dir, name)
        val entry = dir.find(name)
        if (entry == null) {
            return StateDeletion.Missing
        }
        dir.delete(entry)
        return StateDeletion.Deleted
    } catch (e: IOException) {
        return StateDeletion.Failed(e)
    }
}

/**
 * Writes [bytes] as [name] so that a failure or a crash at any step leaves the old or the new
 * content, never a partial one: temp written and synced, renamed to the complete name, old moved to
 * the previous name, complete copy moved to [name], previous deleted. A folder cannot rename over a file, hence
 * the previous name; the complete name tells [recover] a copy is whole.
 */
fun writeSave(
    dir: Folder,
    name: String,
    bytes: ByteArray,
): SaveWrite {
    try {
        replace(dir, name, bytes)
        return SaveWrite.Written
    } catch (e: IOException) {
        rollBack(dir, name)
        return SaveWrite.Failed(e)
    }
}

private fun replace(
    dir: Folder,
    name: String,
    bytes: ByteArray,
) {
    recover(dir, name)
    val temp = dir.create(tempName(name))
    dir.writeSynced(temp, bytes)
    move(dir, tempName(name), completeName(name))
    if (dir.find(name) != null) {
        move(dir, name, previousName(name))
    }
    move(dir, completeName(name), name)
    dropBackup(dir, name)
}

/** The new save is in place: a backup that cannot be deleted now is removed by the next [recover], and is no failure. */
private fun dropBackup(
    dir: Folder,
    name: String,
) {
    try {
        deleteIfPresent(dir, previousName(name))
    } catch (e: IOException) {
        // The new save is in place and an undeletable backup is left to the next recovery; reporting Failed would show a false write error.
    }
}

/**
 * After a failed write: the old save is put back when it was moved, and the scratch files are removed.
 * When the old save cannot be put back, the scratch files are kept: [recover] relies on them.
 */
private fun rollBack(
    dir: Folder,
    name: String,
) {
    try {
        if (dir.find(name) == null && dir.find(previousName(name)) != null) {
            move(dir, previousName(name), name)
        }
        if (dir.find(name) != null || dir.find(previousName(name)) == null) {
            deleteIfPresent(dir, tempName(name))
            deleteIfPresent(dir, completeName(name))
            deleteIfPresent(dir, previousName(name))
        }
    } catch (e: IOException) {
        // The write already failed and is reported; the next read settles what is left.
    }
}

/** Where the save of one play session is written, for a save of any shape. */
interface GameSaveSession {
    /** True once the save in the folder must not be written again by this session. */
    val originalKept: Boolean

    /** The save in the folder is never written again by this session: its bytes go aside, as after a conflict. */
    fun keepOriginal()

    /** Writes [bytes], the save as the game holds it now. */
    fun save(bytes: ByteArray): SaveWrite

    /** The session carried on in [other]: a save of the game already there is never replaced. */
    fun movedTo(other: Folder): GameSaveSession
}

/**
 * The save RAM of one play session: remembers the last bytes known in the folder so that an
 * unchanged or empty save memory is not written, and never replaces a save another device
 * changed meanwhile: the session's bytes go to its own file in [setAside] instead, named after
 * [startedAt] (UTC), so no session replaces what another one set aside. Before its first write over a
 * save, the save is copied to [backups]; when that fails the save is kept, as after a conflict.
 */
class SaveSession(
    private val folder: Folder,
    private val name: String,
    loaded: ByteArray?,
    private val setAside: Folder,
    private val backups: Folder,
    private val startedAt: Long = System.currentTimeMillis(),
) : GameSaveSession {
    private var asideName: String? = null
    private var known: ByteArray? = loaded
    private var attempted: ByteArray? = null
    private var conflicted = false
    private var backedUp = false
    private var backupFailureUnreported = false

    // Set from the main thread while a save runs on another one.
    @Volatile
    override var originalKept = false
        private set

    // False after a move until the folder is known to hold [known] (matching read or successful write): [known] then only tells a foreign save from the session's own.
    private var knownInFolder = true

    override fun keepOriginal() {
        originalKept = true
    }

    override fun save(bytes: ByteArray): SaveWrite {
        if (bytes.isEmpty() || (knownInFolder && bytes.contentEquals(known))) {
            return SaveWrite.Skipped
        }
        if (originalKept) {
            conflicted = true
        }
        if (!conflicted) {
            val early = checkFolderAndBackUp(bytes)
            if (early != null) {
                return early
            }
        }
        if (conflicted) {
            return setAside(bytes)
        }
        val result = writeSave(folder, name, bytes)
        if (result == SaveWrite.Written) {
            known = bytes.copyOf()
            knownInFolder = true
        } else {
            attempted = bytes.copyOf()
        }
        return result
    }

    /** Reads the folder's save, settles whether it is the session's own, and backs it up before the first write; the result to return now, or null to go on. */
    private fun checkFolderAndBackUp(sram: ByteArray): SaveWrite? {
        val current = readSave(folder, name)
        if (current is SaveRead.Unreadable) {
            return SaveWrite.Failed(current.cause)
        }
        // A write that failed late may have left its bytes in the folder: they are the session's own.
        if (current is SaveRead.Loaded && current.bytes.contentEquals(attempted)) {
            known = current.bytes
        }
        conflicted = current is SaveRead.Loaded && !current.bytes.contentEquals(known)
        var existing: ByteArray? = null
        if (!conflicted && current is SaveRead.Loaded) {
            knownInFolder = true
            existing = current.bytes
        }
        if (!conflicted && knownInFolder && sram.contentEquals(known)) {
            return SaveWrite.Skipped
        }
        if (conflicted || backedUp) {
            return null
        }
        backedUp = true
        if (existing == null || keepPreviousSave(backups, name, existing, startedAt)) {
            return null
        }
        return keepOriginalAfterBackupFailure(sram)
    }

    /** The save could not be backed up: it is kept as after a conflict, and the failure is reported at the first set-aside write that succeeds. */
    private fun keepOriginalAfterBackupFailure(sram: ByteArray): SaveWrite {
        originalKept = true
        conflicted = true
        backupFailureUnreported = true
        return setAside(sram)
    }

    override fun movedTo(other: Folder): SaveSession =
        SaveSession(other, name, known, setAside, backups, startedAt).also {
            it.asideName = asideName
            it.attempted = attempted
            it.originalKept = originalKept
            it.backupFailureUnreported = backupFailureUnreported
            it.knownInFolder = false
        }

    private fun setAside(sram: ByteArray): SaveWrite {
        val asideName: String
        try {
            asideName = asideNameOrChoose()
        } catch (e: IOException) {
            return SaveWrite.Failed(e)
        }
        val result = writeSave(setAside, asideName, sram)
        if (result != SaveWrite.Written) {
            return result
        }
        known = sram.copyOf()
        knownInFolder = true
        if (backupFailureUnreported) {
            backupFailureUnreported = false
            return SaveWrite.BackupFailed
        }
        return SaveWrite.Conflict
    }

    /** Chosen once per session: `<game>.<time>` with the extension of [name], or a numbered variant when a file already has that name. */
    private fun asideNameOrChoose(): String {
        val chosen = asideName
        if (chosen != null) {
            return chosen
        }
        val candidate = freeName(setAside, name, startedAt)
        asideName = candidate
        return candidate
    }
}

private const val BACKUPS_KEPT = 3

/** Copies [bytes] to [backups] as a backup of [name] taken at [time] without dropping any other; false when the copy failed. */
private fun copyBackup(
    backups: Folder,
    name: String,
    bytes: ByteArray,
    time: Long,
): Boolean {
    try {
        val file = freeName(backups, name, time)
        return writeSave(backups, file, bytes) == SaveWrite.Written
    } catch (e: IOException) {
        return false
    }
}

/** [copyBackup], then drops the older backups beyond [BACKUPS_KEPT]; false when the copy failed. */
internal fun keepPreviousSave(
    backups: Folder,
    name: String,
    bytes: ByteArray,
    time: Long,
): Boolean {
    if (!copyBackup(backups, name, bytes, time)) {
        return false
    }
    dropOldBackups(backups, name)
    return true
}

private fun dropOldBackups(
    backups: Folder,
    name: String,
) {
    try {
        for (old in listBackups(backups, name).drop(BACKUPS_KEPT)) {
            deleteIfPresent(backups, old.name)
        }
    } catch (e: IOException) {
        // The save is backed up; surplus backups are dropped by the next one.
    }
}

/** A backup of a save: its file [name], when it was taken ([takenAt], from the name) and its [size] in bytes. */
data class SaveBackup(
    val name: String,
    val takenAt: Long,
    val size: Int,
)

private const val BACKUP_TIME_FORMAT = "yyyyMMdd-HHmmss"

/** The digits [BACKUP_TIME_FORMAT] writes. */
private const val BACKUP_TIME_DIGITS = """\d{8}-\d{6}"""

private fun backupPattern(name: String) =
    Regex(
        Regex.escape(name.substringBeforeLast('.')) + """\.($BACKUP_TIME_DIGITS)(?:-(\d+))?\.""" +
            Regex.escape(name.substringAfterLast('.')),
    )

/** A backup and the number that tells apart backups of the same second (0 for the first). */
private class NumberedBackup(
    val backup: SaveBackup,
    val number: Int,
)

/** The backups of the save [name] in [backups], newest first; throws [IOException] when they cannot be listed or read. */
fun listBackups(
    backups: Folder,
    name: String,
): List<SaveBackup> {
    val pattern = backupPattern(name)
    val format = SimpleDateFormat(BACKUP_TIME_FORMAT, Locale.ROOT)
    format.timeZone = TimeZone.getTimeZone("UTC")
    val found = mutableListOf<NumberedBackup>()
    for (file in backups.names()) {
        val match = pattern.matchEntire(file)
        val entry = backups.find(file)
        if (match != null && entry != null) {
            val takenAt = format.parse(match.groupValues[1])!!.time
            val number = match.groupValues[2].toIntOrNull() ?: 0
            found.add(NumberedBackup(SaveBackup(file, takenAt, backups.read(entry).size), number))
        }
    }
    return found
        .sortedWith(compareByDescending<NumberedBackup> { it.backup.takenAt }.thenByDescending { it.number })
        .map { it.backup }
}

sealed interface SaveRestore {
    data object Restored : SaveRestore

    /** Nothing was changed in the save: [cause] tells why the restore could not start or finish. */
    data class Failed(
        val cause: Exception,
    ) : SaveRestore
}

/**
 * Puts the backup [backupName] back as the save [name] of [saves]. The current save is copied to the backups
 * first (as at [now]) and is not overwritten when it is unreadable or its copy fails. Surplus backups are
 * dropped only once the restored save is written, so a failed restore never loses the chosen backup.
 */
fun restoreSave(
    saves: Folder,
    backups: Folder,
    name: String,
    backupName: String,
    now: Long = System.currentTimeMillis(),
): SaveRestore =
    restoreBackup(
        backups,
        name,
        backupName,
        now,
        readCurrent = { readSave(saves, name) },
        write = { writeSave(saves, name, it) },
    )

/** The steps of [restoreSave] for a save of any shape: [readCurrent] and [write] are given the bytes of the backup. */
internal fun restoreBackup(
    backups: Folder,
    name: String,
    backupName: String,
    now: Long,
    readCurrent: (ByteArray) -> SaveRead,
    write: (ByteArray) -> SaveWrite,
): SaveRestore {
    try {
        val entry = backups.find(backupName)
        if (entry == null || !backupPattern(name).matches(backupName)) {
            return SaveRestore.Failed(IOException("$backupName is not a backup of $name"))
        }
        val bytes = backups.read(entry)
        val current = readCurrent(bytes)
        if (current is SaveRead.Unreadable) {
            return SaveRestore.Failed(current.cause)
        }
        if (current is SaveRead.Loaded && !copyBackup(backups, name, current.bytes, now)) {
            return SaveRestore.Failed(IOException("The current save could not be backed up"))
        }
        val written = write(bytes)
        if (written is SaveWrite.Failed) {
            return SaveRestore.Failed(written.cause)
        }
        dropOldBackups(backups, name)
        return SaveRestore.Restored
    } catch (e: IOException) {
        return SaveRestore.Failed(e)
    }
}

/** `<save>.<time>` with the extension of [name] (UTC), or a numbered variant when [dir] already has a file of that name. */
internal fun freeName(
    dir: Folder,
    name: String,
    time: Long,
): String {
    val format = SimpleDateFormat(BACKUP_TIME_FORMAT, Locale.ROOT)
    format.timeZone = TimeZone.getTimeZone("UTC")
    val base = name.substringBeforeLast('.') + "." + format.format(Date(time))
    val extension = "." + name.substringAfterLast('.')
    var candidate = base + extension
    var number = 1
    while (dir.find(candidate) != null) {
        candidate = "$base-$number$extension"
        number++
    }
    return candidate
}

data class CopyReport(
    val copied: List<String>,
    val skipped: List<String>,
    val failed: List<String>,
) {
    /** This report of a retry joined to the [earlier] tries: what they copied counts as copied, not as already there. */
    fun joinedTo(earlier: CopyReport): CopyReport =
        CopyReport(earlier.copied + copied, skipped - earlier.copied.toSet(), failed)
}

internal fun isSaveName(name: String): Boolean =
    hasSaveExtension(name) && !name.startsWith(SCRATCH_PREFIX) && !name.contains(CONFLICT_MARK)

internal fun isStateName(name: String): Boolean =
    name.endsWith(STATE_EXTENSION) && !name.startsWith(SCRATCH_PREFIX) && !name.contains(CONFLICT_MARK)

/** The save RAM and save state files of a folder, without scratch files and conflict copies. */
internal fun saveNames(dir: Folder): List<String> = dir.names().filter { isSaveName(it) || isStateName(it) }.sorted()

/** How many saves [root] holds in the folders of [systems]; throws [IOException] when it cannot be listed. */
fun countSaves(
    root: Folder,
    systems: List<String>,
): Int {
    var count = 0
    for (system in systems) {
        val dir = root.subfolder(system, create = false)
        if (dir != null) {
            count += saveNames(dir).size
        }
    }
    return count
}

/**
 * [copySaves] for each of [systems], from `<system>` of [from] into `<system>` of [to] (created);
 * names in the report are `<system>/<name>`. When a destination folder cannot be created, every
 * save of that system is reported failed. Throws [IOException] when a source cannot be listed.
 */
fun copyAllSaves(
    from: Folder,
    to: Folder,
    systems: List<String>,
): CopyReport {
    val copied = mutableListOf<String>()
    val skipped = mutableListOf<String>()
    val failed = mutableListOf<String>()
    for (system in systems) {
        val source = from.subfolder(system, create = false)
        if (source == null) {
            continue
        }
        val target = createSubfolder(to, system)
        if (target == null) {
            failed.addAll(saveNames(source).map { "$system/$it" })
            continue
        }
        val report = copySaves(source, target)
        copied.addAll(report.copied.map { "$system/$it" })
        skipped.addAll(report.skipped.map { "$system/$it" })
        failed.addAll(report.failed.map { "$system/$it" })
    }
    return CopyReport(copied, skipped, failed)
}

private fun createSubfolder(
    parent: Folder,
    name: String,
): Folder? {
    try {
        return parent.subfolder(name, create = true)
    } catch (e: IOException) {
        return null
    }
}

/**
 * Copies the saves of [from] that [to] does not have yet; a same-name file is never overwritten
 * and nothing is deleted from [from]. One failure does not stop the others.
 * Throws [IOException] when [from] cannot be listed.
 */
fun copySaves(
    from: Folder,
    to: Folder,
): CopyReport {
    val copied = mutableListOf<String>()
    val skipped = mutableListOf<String>()
    val failed = mutableListOf<String>()
    for (name in saveNames(from)) {
        when (copyOne(from, to, name)) {
            CopyOutcome.Copied -> copied.add(name)
            CopyOutcome.Skipped -> skipped.add(name)
            CopyOutcome.Failed -> failed.add(name)
        }
    }
    return CopyReport(copied, skipped, failed)
}

private enum class CopyOutcome { Copied, Skipped, Failed }

// shortcut: a same-name save arriving from another device between the check and the write is replaced (a window of milliseconds), upgrade if copies must be race-free.
private fun copyOne(
    from: Folder,
    to: Folder,
    name: String,
): CopyOutcome {
    // Reading recovers a leftover complete copy or backup first: it is a save of the destination too.
    val existing = readSave(to, name)
    if (existing is SaveRead.Unreadable) {
        return CopyOutcome.Failed
    }
    if (existing is SaveRead.Loaded) {
        return CopyOutcome.Skipped
    }
    val read = readSave(from, name)
    if (read !is SaveRead.Loaded) {
        return CopyOutcome.Failed
    }
    if (writeSave(to, name, read.bytes) != SaveWrite.Written) {
        return CopyOutcome.Failed
    }
    return CopyOutcome.Copied
}

/** Whether [dir] supports the whole write protocol, checked with a hidden probe file that is removed. */
fun probeFolder(dir: Folder): Boolean {
    val first = byteArrayOf(1)
    val second = byteArrayOf(2, 3)
    val worked =
        writeSave(dir, PROBE_NAME, first) == SaveWrite.Written &&
            writeSave(dir, PROBE_NAME, second) == SaveWrite.Written &&
            readSave(dir, PROBE_NAME).let { it is SaveRead.Loaded && it.bytes.contentEquals(second) }
    try {
        deleteIfPresent(dir, PROBE_NAME)
        deleteIfPresent(dir, tempName(PROBE_NAME))
        deleteIfPresent(dir, completeName(PROBE_NAME))
        deleteIfPresent(dir, previousName(PROBE_NAME))
    } catch (e: IOException) {
        return false
    }
    return worked
}
