package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.rom.PSP_SYSTEM
import java.io.IOException

/**
 * The PSP saves of one play session of [game], with the rules of [SaveSession]: written to the PSP folders of
 * [systemFolder] only when the game changed them, backed up once to [backups] first, and set aside in [setAside] when
 * another device changed them meanwhile. The emulator writes the saves of [app] by itself, so what changed is found by
 * comparing them with the record [syncSaveData] left: it must have run just before the game started.
 */
class SaveDataSession(
    private val game: String,
    private val app: AppSaveData,
    private val systemFolder: Folder,
    private val setAside: Folder,
    private val backups: Folder,
    private val startedAt: Long = System.currentTimeMillis(),
) : GameSaveSession {
    // Set from the main thread while a save runs on another one.
    @Volatile
    override var originalKept = false
        private set

    // Opened by the first save, which reports a failure, and not on the main thread.
    private val folderSaves by lazy { saveDataFolder(systemFolder) }
    private val archiveName = saveFileName(game, PSP_SYSTEM)
    private var asideName: String? = null
    private var conflicted = false
    private val backedUpSaves = mutableSetOf<String>()

    // What the last [packSaves] found: a save the game deleted is in no archive.
    private var lastChanged = emptySet<String>()
    private var backupFailureUnreported = false

    override fun keepOriginal() {
        originalKept = true
    }

    override fun movedTo(other: Folder): SaveDataSession =
        SaveDataSession(game, app, other, setAside, backups, startedAt).also {
            it.originalKept = originalKept
            it.asideName = asideName
            it.backupFailureUnreported = backupFailureUnreported
        }

    /** The saves this game wrote, now or before, as [save] takes them; empty when there are none. Blocking. */
    fun packSaves(): ByteArray {
        val inApp = readAllSaveFiles(app.saves)
        val record = app.readRecord()
        lastChanged = changedSaves(inApp, inApp.keys + record.agreed.keys, record)
        val names = record.savesOf(game) + lastChanged
        return packSaveData(inApp.filterKeys { it in names })
    }

    /** [bytes] are what [packSaves] gave: a save of the game that is not among them was deleted by the game. */
    override fun save(bytes: ByteArray): SaveWrite {
        try {
            return saveChanged(savesIn(bytes), bytes)
        } catch (e: IOException) {
            return SaveWrite.Failed(e)
        }
    }

    private fun savesIn(archive: ByteArray): Map<String, SaveFiles> {
        if (archive.isEmpty()) {
            return emptyMap()
        }
        return unpackSaveData(archive)
    }

    private fun saveChanged(
        taken: Map<String, SaveFiles>,
        archive: ByteArray,
    ): SaveWrite {
        val known = app.readRecord()
        val changed = changedSaves(taken, taken.keys + known.savesOf(game) + lastChanged, known)
        if (changed.isEmpty()) {
            return SaveWrite.Skipped
        }
        var record = known.withSavesOf(game, changed)
        app.writeRecord(record)
        if (originalKept || changed.any { changedElsewhere(it, taken, record) }) {
            conflicted = true
        }
        if (!conflicted && !backUp(record.savesOf(game))) {
            originalKept = true
            conflicted = true
            backupFailureUnreported = true
        }
        if (conflicted) {
            return keepAside(archive, taken, changed, record)
        }
        for (save in changed) {
            record = app.copyToFolder(record, save, taken[save], folderSaves)
        }
        app.writeRecord(record)
        return SaveWrite.Written
    }

    /** Those of [names] whose files in [saves] are no longer the ones the save folder had. */
    private fun changedSaves(
        saves: Map<String, SaveFiles>,
        names: Set<String>,
        record: SaveDataRecord,
    ): Set<String> = names.filter { digestOf(saves[it]) != record.agreed[it]?.digest }.toSet()

    private fun changedElsewhere(
        save: String,
        taken: Map<String, SaveFiles>,
        record: SaveDataRecord,
    ): Boolean {
        // A copy of this session that failed midway left its own files there.
        if (record.copying[save] == CopyDirection.ToFolder) {
            return false
        }
        val inFolder = digestOf(readSaveFiles(folderSaves, save))
        return inFolder != null && inFolder != record.agreed[save]?.digest && inFolder != digestOf(taken[save])
    }

    /** Copies the saves of the folder among [names] to the backups, each once a session, before they are replaced; false when that failed. */
    private fun backUp(names: Set<String>): Boolean {
        val remaining = names - backedUpSaves
        val existing = storedSaves(folderSaves).filterKeys { it in remaining }.mapValues { it.value.files }
        if (existing.isNotEmpty() && !keepPreviousSave(backups, archiveName, packSaveData(existing), startedAt)) {
            return false
        }
        // One the folder did not have is the session's own from now on.
        backedUpSaves.addAll(remaining)
        return true
    }

    /** Keeps the saves of the game as one archive; those of the save folder are then the ones the next start uses. */
    private fun keepAside(
        archive: ByteArray,
        taken: Map<String, SaveFiles>,
        changed: Set<String>,
        record: SaveDataRecord,
    ): SaveWrite {
        val name = asideName ?: freeName(setAside, archiveName, startedAt)
        asideName = name
        if (archive.isNotEmpty()) {
            val written = writeSave(setAside, name, archive)
            if (written is SaveWrite.Failed) {
                return written
            }
        }
        // Recorded as if the folder had them: nothing is left to copy there, so the next start takes the folder's version.
        app.writeRecord(
            changed.fold(record) { known, save ->
                known.withAgreed(
                    save,
                    digestOf(taken[save])?.let {
                        AgreedSave(it)
                    },
                )
            },
        )
        if (backupFailureUnreported) {
            backupFailureUnreported = false
            return SaveWrite.BackupFailed
        }
        return SaveWrite.Conflict
    }
}

/**
 * Puts the backup [backupName] back as the PSP saves it holds, in [folderSaves], like [restoreSave]; the next start of a PSP
 * game brings them to the app. [archiveName] is the name the backups of the game are made from.
 */
fun restoreSaveData(
    folderSaves: Folder,
    backups: Folder,
    archiveName: String,
    backupName: String,
    now: Long = System.currentTimeMillis(),
): SaveRestore =
    restoreBackup(
        backups,
        archiveName,
        backupName,
        now,
        readCurrent = { backup ->
            val replaced = unpackSaveData(backup).keys
            val current = readAllSaveFiles(folderSaves).filterKeys { it in replaced }
            if (current.isEmpty()) {
                SaveRead.Missing
            } else {
                SaveRead.Loaded(packSaveData(current))
            }
        },
        write = { backup ->
            for ((name, files) in unpackSaveData(backup)) {
                writeSaveFiles(folderSaves, name, files)
            }
            SaveWrite.Written
        },
    )
