package dev.neolao.omniretro.library

/**
 * What the scan knows of one ROM file. [system] is null for a zip that holds no game: it is kept so
 * that an unchanged zip is not read again. [crc] is an unsigned CRC32; the title is never stored.
 * [references] are the file names a `.cue` or `.m3u` lists, empty for any other file.
 * [serial] is `SLPS-01204` for a disc game whose header gives it; empty when none is to be read (the disc has none the
 * app can find, or the file is an `.m3u`, a `.pbp`, a `.cso` or a zip); null when not read yet (not a game of a serial
 * system, or the read failed or the disc file is not there or not complete yet), so the next scan tries again.
 */
data class LibraryEntry(
    val size: Long,
    val lastModified: Long,
    val crc: Long,
    val system: String?,
    val fileName: String,
    val references: List<String> = emptyList(),
    val serial: String? = null,
)

/** The entries of one ROM folder by path relative to it; [reachable] false when the last scan could not read it. */
data class FolderIndex(
    val reachable: Boolean,
    val entries: Map<String, LibraryEntry>,
)

/** A rebuildable cache of the ROM folders' content, by folder id. */
data class LibraryIndex(
    val folders: Map<String, FolderIndex> = emptyMap(),
)

/** The file names each `.cue` or `.m3u` next to the file at [path] of folder [folderId] lists, by sheet name, as the index stored them. */
fun LibraryIndex.referencesBeside(
    folderId: String,
    path: String,
): Map<String, List<String>> {
    val directory = path.substringBeforeLast('/', "")
    val entries = folders[folderId]?.entries.orEmpty()
    return entries
        .filter { (entryPath, entry) ->
            entryPath.substringBeforeLast('/', "") == directory &&
                entry.references.isNotEmpty()
        }.values
        .associate { it.fileName to it.references }
}

private const val HEADER = "omniretro-library\t9"
private const val FOLDER_LINE = "F"
private const val ENTRY_LINE = "E"
private const val SERIAL_MARK = "="
private const val CRC_DIGITS = 8

/** The CRC32 as the 8 lowercase hex digits shared by the index and the game keys. */
internal fun crcText(crc: Long): String = crc.toString(16).padStart(CRC_DIGITS, '0')

/** The CRC32 of [text] in the [crcText] form, null when it is not one. */
internal fun parseCrc(text: String): Long? {
    if (text.length != CRC_DIGITS) {
        return null
    }
    val crc = text.toLongOrNull(16)
    if (crc == null || crc < 0) {
        return null
    }
    return crc
}

fun encodeLibraryIndex(index: LibraryIndex): String {
    val text = StringBuilder(HEADER).append('\n')
    for ((folderId, folder) in index.folders) {
        val reachable = if (folder.reachable) "1" else "0"
        text
            .append(FOLDER_LINE)
            .append('\t')
            .append(escape(folderId))
            .append('\t')
            .append(reachable)
            .append('\n')
        for ((path, entry) in folder.entries) {
            val crc = crcText(entry.crc)
            val fields = listOf(ENTRY_LINE, escape(path), "${entry.size}", "${entry.lastModified}", crc)
            text.append(fields.joinToString("\t"))
            text.append('\t').append(escape(entry.system.orEmpty()))
            text.append('\t').append(escape(entry.fileName))
            text.append('\t').append(encodeSerial(entry.serial))
            for (reference in entry.references) {
                text.append('\t').append(escape(reference))
            }
            text.append('\n')
        }
    }
    return text.toString()
}

/** The index in [text], or an empty one (a full rescan) when the version is unknown or a line is malformed. */
fun decodeLibraryIndex(text: String): LibraryIndex {
    val lines = text.split('\n').dropLastWhile { it.isEmpty() }
    if (lines.firstOrNull() != HEADER) {
        return LibraryIndex()
    }
    val folders = LinkedHashMap<String, FolderIndex>()
    var currentId: String? = null
    var currentEntries = LinkedHashMap<String, LibraryEntry>()
    var currentReachable = false
    for (line in lines.drop(1)) {
        val fields = line.split('\t')
        if (fields[0] == FOLDER_LINE && fields.size == 3 && fields[2] in listOf("0", "1")) {
            currentId?.let { folders[it] = FolderIndex(currentReachable, currentEntries) }
            currentId = unescape(fields[1])
            currentReachable = fields[2] == "1"
            currentEntries = LinkedHashMap()
        } else if (fields[0] == ENTRY_LINE && currentId != null) {
            val entry = decodeEntry(fields)
            if (entry == null) {
                return LibraryIndex()
            }
            currentEntries[unescape(fields[1])] = entry
        } else {
            return LibraryIndex()
        }
    }
    currentId?.let { folders[it] = FolderIndex(currentReachable, currentEntries) }
    return LibraryIndex(folders)
}

private fun decodeEntry(fields: List<String>): LibraryEntry? {
    if (fields.size < 8) {
        return null
    }
    val size = fields[2].toLongOrNull()
    val lastModified = fields[3].toLongOrNull()
    val crc = parseCrc(fields[4])
    if (size == null || lastModified == null || crc == null) {
        return null
    }
    val system = unescape(fields[5]).ifEmpty { null }
    val serial = decodeSerial(fields[7])
    val references = fields.drop(8).map(::unescape)
    return LibraryEntry(size, lastModified, crc, system, unescape(fields[6]), references, serial)
}

/** Nothing for a serial not read, `=` for a disc without one, `=` and the serial otherwise. */
private fun encodeSerial(serial: String?): String {
    if (serial == null) {
        return ""
    }
    return SERIAL_MARK + escape(serial)
}

private fun decodeSerial(field: String): String? {
    if (field.isEmpty()) {
        return null
    }
    return unescape(field.removePrefix(SERIAL_MARK))
}

private fun escape(value: String): String =
    value
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
        .replace("\r", "\\r")

private fun unescape(value: String): String {
    val text = StringBuilder()
    var i = 0
    while (i < value.length) {
        val char = value[i]
        if (char == '\\' && i + 1 < value.length) {
            i++
            text.append(
                when (value[i]) {
                    't' -> '\t'
                    'n' -> '\n'
                    'r' -> '\r'
                    else -> value[i]
                },
            )
        } else {
            text.append(char)
        }
        i++
    }
    return text.toString()
}
