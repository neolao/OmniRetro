package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder

private const val RECORD_NAME = "psp-saves.txt"

internal enum class CopyDirection { ToFolder, ToApp }

/** The version of a PSP save both sides last had: its [digest], and its [StoredSave.stamp] in the save folder when known. */
internal data class AgreedSave(
    val digest: String,
    val stamp: String? = null,
)

/**
 * What the app remembers of the PSP saves, by name of their folder: [agreed], the versions both sides last had; [copying],
 * the copies started and not known to be finished; [byGame], the saves each game wrote, since a PSP save is named by a
 * code and not after the game file; [folderId], the save folder all this is about; and [playedUnsaved], true when a game
 * was played without saving since.
 */
internal data class SaveDataRecord(
    val folderId: String = "",
    val agreed: Map<String, AgreedSave> = emptyMap(),
    val copying: Map<String, CopyDirection> = emptyMap(),
    val byGame: Map<String, Set<String>> = emptyMap(),
    val playedUnsaved: Boolean = false,
) {
    fun savesOf(game: String): Set<String> = byGame[game].orEmpty()

    fun gamesOf(save: String): Set<String> = byGame.filterValues { save in it }.keys

    /** Both sides now have the version [version] of [save], null when neither has any; a copy of it is finished. */
    fun withAgreed(
        save: String,
        version: AgreedSave?,
    ): SaveDataRecord {
        val others = copy(agreed = agreed - save, copying = copying - save)
        if (version == null) {
            return others
        }
        return others.copy(agreed = others.agreed + (save to version))
    }

    fun withCopying(
        save: String,
        direction: CopyDirection,
    ): SaveDataRecord = copy(copying = copying + (save to direction))

    fun withSavesOf(
        game: String,
        saves: Set<String>,
    ): SaveDataRecord = copy(byGame = byGame + (game to savesOf(game) + saves))

    /** What still holds for the save folder [id]: in another one, no copy was left unfinished and no file date is known. */
    fun forFolder(id: String): SaveDataRecord {
        if (id == folderId) {
            return this
        }
        return copy(folderId = id, agreed = agreed.mapValues { AgreedSave(it.value.digest) }, copying = emptyMap())
    }
}

private enum class RecordLine { Folder, Agreed, Copying, Game, PlayedUnsaved }

/** One tab-separated line per fact. A line whose name holds a tab or a line break is left out: it could not be read back. */
internal fun encodeRecord(record: SaveDataRecord): String {
    val lines = mutableListOf(listOf(RecordLine.Folder.name, record.folderId))
    for ((save, version) in record.agreed) {
        lines.add(listOf(RecordLine.Agreed.name, save, version.digest, version.stamp.orEmpty()))
    }
    for ((save, direction) in record.copying) {
        lines.add(listOf(RecordLine.Copying.name, save, direction.name))
    }
    for ((game, saves) in record.byGame) {
        saves.mapTo(lines) { listOf(RecordLine.Game.name, it, game) }
    }
    if (record.playedUnsaved) {
        lines.add(listOf(RecordLine.PlayedUnsaved.name, ""))
    }
    return lines
        .filter { line -> line.none { field -> field.any { it == '\t' || it == '\n' || it == '\r' } } }
        .joinToString("") { it.joinToString("\t") + "\n" }
}

/** Lines that say nothing known are skipped. */
internal fun decodeRecord(text: String): SaveDataRecord {
    var record = SaveDataRecord()
    for (line in text.lines()) {
        val fields = line.split('\t')
        val kind = RecordLine.entries.firstOrNull { it.name == fields[0] }
        if (kind != null && fields.size == fieldCount(kind)) {
            record = withLine(record, kind, fields)
        }
    }
    return record
}

private fun fieldCount(kind: RecordLine): Int =
    when (kind) {
        RecordLine.Folder, RecordLine.PlayedUnsaved -> 2
        RecordLine.Copying, RecordLine.Game -> 3
        RecordLine.Agreed -> 4
    }

private fun withLine(
    record: SaveDataRecord,
    kind: RecordLine,
    fields: List<String>,
): SaveDataRecord =
    when (kind) {
        RecordLine.Folder -> record.copy(folderId = fields[1])
        RecordLine.PlayedUnsaved -> record.copy(playedUnsaved = true)
        RecordLine.Game -> record.withSavesOf(fields[2], setOf(fields[1]))
        RecordLine.Agreed -> {
            val version = AgreedSave(fields[2], fields[3].ifEmpty { null })
            record.copy(agreed = record.agreed + (fields[1] to version))
        }
        RecordLine.Copying -> {
            val direction = CopyDirection.entries.firstOrNull { it.name == fields[2] }
            if (direction == null) {
                record
            } else {
                record.withCopying(fields[1], direction)
            }
        }
    }

/**
 * The PSP saves kept in the app: [saves], the folder the emulator reads and writes by itself, and the record of what was
 * copied to the save folder, a file of [recordFolder]. [saveFolderId] tells one save folder from another.
 */
class AppSaveData(
    internal val saves: Folder,
    private val recordFolder: Folder,
    private val saveFolderId: () -> String,
) {
    /** The record as it holds for the save folder of the moment; throws [java.io.IOException] when it cannot be read. */
    internal fun readRecord(): SaveDataRecord {
        val read = readSave(recordFolder, RECORD_NAME)
        if (read is SaveRead.Unreadable) {
            throw read.cause
        }
        if (read is SaveRead.Loaded) {
            return decodeRecord(read.bytes.decodeToString()).forFolder(saveFolderId())
        }
        return SaveDataRecord(saveFolderId())
    }

    internal fun writeRecord(record: SaveDataRecord) {
        val written = writeSave(recordFolder, RECORD_NAME, encodeRecord(record).toByteArray())
        if (written is SaveWrite.Failed) {
            throw written.cause
        }
    }

    /**
     * Copies [files], the version of [save] the app has (null: none), to [folderSaves]; the record with this copy done. It is
     * noted before it starts: until it ends, what the folder holds is not a version anyone saved.
     */
    internal fun copyToFolder(
        record: SaveDataRecord,
        save: String,
        files: SaveFiles?,
        folderSaves: Folder,
    ): SaveDataRecord {
        writeRecord(record.withCopying(save, CopyDirection.ToFolder))
        writeSaveFiles(folderSaves, save, files)
        // The dates of the files just written are only known at the next start.
        return record.withAgreed(save, digestOf(files)?.let { AgreedSave(it) })
    }

    /** A game is about to be played without saving: what it writes must not replace a save of the folder later. Blocking. */
    fun markPlayedUnsaved() {
        writeRecord(readRecord().copy(playedUnsaved = true))
    }
}
