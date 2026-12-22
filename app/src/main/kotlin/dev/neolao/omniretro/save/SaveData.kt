package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.folder.SCRATCH_PREFIX
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** The files of one PSP save, by name: the console keeps each save as a folder. */
typealias SaveFiles = Map<String, ByteArray>

/** The file describing a PSP save: written last, so that it never describes files that are not there yet. */
private const val PSP_DESCRIPTION = "PARAM.SFO"

/** The folder of the PSP saves in [memoryStick], the root of a PSP memory stick, where PPSSPP keeps them too; created. */
fun saveDataFolder(memoryStick: Folder): Folder {
    val saves = memoryStick.subfolder("PSP", create = true)?.subfolder("SAVEDATA", create = true)
    if (saves == null) {
        throw IOException("Cannot create the PSP save folder")
    }
    return saves
}

/** A save where it is stored: its files are listed at once and only read when asked for. */
internal class StoredSave(
    private val folder: Folder,
) {
    private val entries =
        folder.entries().filter { !it.name.startsWith(SCRATCH_PREFIX) && !it.name.contains(CONFLICT_MARK) }

    val isEmpty: Boolean get() = entries.isEmpty()

    /** Changes with any file of the save, without reading them; null when the storage does not date its files. */
    val stamp: String? by lazy {
        if (entries.any { it.modified == null }) {
            null
        } else {
            entries.sortedBy { it.name }.joinToString("/") { "${it.name}:${it.modified}" }
        }
    }

    val files: SaveFiles by lazy { entries.associate { it.name to folder.read(it) } }
}

/** Every save of [saveData] by the name of its folder; an empty or hidden folder is no save. */
internal fun storedSaves(saveData: Folder): Map<String, StoredSave> =
    saveData
        .folders()
        .filterKeys { !it.startsWith('.') }
        .mapValues { StoredSave(it.value) }
        .filterValues { !it.isEmpty }

internal fun readAllSaveFiles(saveData: Folder): Map<String, SaveFiles> =
    storedSaves(saveData).mapValues {
        it.value.files
    }

/** The save [name] of [saveData]; null when absent or empty. */
internal fun readSaveFiles(
    saveData: Folder,
    name: String,
): SaveFiles? {
    val folder = saveData.subfolder(name, create = false)
    if (folder == null) {
        return null
    }
    return StoredSave(folder).files.ifEmpty { null }
}

/** Makes the save [name] of [saveData] hold exactly the files of [save] (null: none). Each file is replaced whole; the save is not. */
internal fun writeSaveFiles(
    saveData: Folder,
    name: String,
    save: SaveFiles?,
) {
    val wanted = save.orEmpty()
    val folder = saveData.subfolder(name, create = wanted.isNotEmpty())
    if (folder == null) {
        return
    }
    for (file in wanted.keys.sortedBy { it == PSP_DESCRIPTION }) {
        val written = writeSave(folder, file, wanted.getValue(file))
        if (written is SaveWrite.Failed) {
            throw IOException("Cannot write $file of the PSP save $name", written.cause)
        }
    }
    for (entry in folder.entries()) {
        if (entry.name !in wanted && !entry.name.contains(CONFLICT_MARK)) {
            folder.delete(entry)
        }
    }
}

/**
 * [saves] in one zip file, empty when there are none. The same saves give the same bytes on every device, since save states
 * compare them: a fixed local date (a zip holds no time zone) and no compression, whose result depends on the system.
 */
internal fun packSaveData(saves: Map<String, SaveFiles>): ByteArray {
    val out = ByteArrayOutputStream()
    if (saves.isEmpty()) {
        return out.toByteArray()
    }
    val time = GregorianCalendar(2000, Calendar.JANUARY, 1).timeInMillis
    ZipOutputStream(out).use { zip ->
        for ((folder, files) in saves.toSortedMap()) {
            for ((name, bytes) in files.toSortedMap()) {
                val entry = ZipEntry("$folder/$name")
                entry.time = time
                entry.method = ZipEntry.STORED
                entry.size = bytes.size.toLong()
                entry.crc = CRC32().apply { update(bytes) }.value
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }
    return out.toByteArray()
}

/** The saves [packSaveData] packed; throws [IOException] when [archive] is damaged or names a file outside a save folder. */
internal fun unpackSaveData(archive: ByteArray): Map<String, SaveFiles> {
    val saves = sortedMapOf<String, MutableMap<String, ByteArray>>()
    ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            val parts = entry.name.split('/')
            if (parts.size != 2 || parts.any { it.isEmpty() || it == "." || it == ".." }) {
                throw IOException("Unexpected file in the PSP save archive: ${entry.name}")
            }
            saves.getOrPut(parts[0]) { sortedMapOf() }[parts[1]] = zip.readBytes()
            entry = zip.nextEntry
        }
    }
    if (saves.isEmpty()) {
        throw IOException("The PSP save archive is empty or damaged")
    }
    return saves
}

/** Tells one content of a save from another; null for no save. */
internal fun digestOf(save: SaveFiles?): String? {
    if (save == null) {
        return null
    }
    val digest = MessageDigest.getInstance("SHA-256")
    for ((name, bytes) in save.toSortedMap()) {
        digest.update("$name/${bytes.size}/".toByteArray())
        digest.update(bytes)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
