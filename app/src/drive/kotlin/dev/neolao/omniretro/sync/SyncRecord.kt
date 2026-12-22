package dev.neolao.omniretro.sync

import org.json.JSONException
import org.json.JSONObject

/** A save or save state file: [name] in the folder of [system]. */
data class SavePath(
    val system: String,
    val name: String,
)

/** The content both sides had after the last sync, and the time of the local file then (null when unknown). */
data class SyncedFile(
    val md5: String,
    val localModified: Long?,
)

/** What this device remembers of the files it synced. */
class SyncRecord {
    private val files = sortedMapOf<SavePath, SyncedFile>(compareBy({ it.system }, { it.name }))

    fun known(path: SavePath): SyncedFile? = files[path]

    fun paths(): Set<SavePath> = files.keys.toSet()

    fun remember(
        path: SavePath,
        file: SyncedFile,
    ) {
        files[path] = file
    }
}

private const val FOLDER = "folder"
private const val FILES = "files"
private const val MD5 = "md5"
private const val MODIFIED = "modified"

/** [record] as text; it is only worth something for the save folder [folder]. */
fun encodeSyncRecord(
    folder: String,
    record: SyncRecord,
): String {
    val systems = JSONObject()
    for (path in record.paths()) {
        val synced = record.known(path)!!
        val file = JSONObject().put(MD5, synced.md5)
        if (synced.localModified != null) {
            file.put(MODIFIED, synced.localModified)
        }
        if (!systems.has(path.system)) {
            systems.put(path.system, JSONObject())
        }
        systems.getJSONObject(path.system).put(path.name, file)
    }
    return JSONObject().put(FOLDER, folder).put(FILES, systems).toString()
}

/** The record in [text]; empty when it is garbled or belongs to another save folder: the next sync then compares every file again. */
fun decodeSyncRecord(
    text: String,
    folder: String,
): SyncRecord {
    val record = SyncRecord()
    try {
        val json = JSONObject(text)
        if (json.getString(FOLDER) != folder) {
            return record
        }
        val systems = json.getJSONObject(FILES)
        for (system in systems.keys()) {
            val files = systems.getJSONObject(system)
            for (name in files.keys()) {
                val file = files.getJSONObject(name)
                var modified: Long? = null
                if (file.has(MODIFIED)) {
                    modified = file.getLong(MODIFIED)
                }
                record.remember(SavePath(system, name), SyncedFile(file.getString(MD5), modified))
            }
        }
        return record
    } catch (e: JSONException) {
        return SyncRecord()
    }
}
