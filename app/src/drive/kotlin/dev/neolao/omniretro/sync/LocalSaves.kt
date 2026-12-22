package dev.neolao.omniretro.sync

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.SaveLock
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.isSaveName
import dev.neolao.omniretro.save.keepPreviousSave
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.saveNames
import dev.neolao.omniretro.save.writeSave
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** The files of one game: its save and its save states, all named `<name>.…`. */
data class GameFiles(
    val system: String,
    val name: String,
) {
    fun holds(path: SavePath): Boolean = path.system == system && path.name.startsWith("$name.")
}

/** A local file as last read: the [bytes] themselves are read again when they are needed. */
class LocalFile(
    val md5: String,
    val modified: Long?,
)

class LocalContent(
    val bytes: ByteArray,
    val md5: String,
    val modified: Long?,
)

/**
 * The saves and save states of [root], one folder per system, read and written under [lock] file by file so a game is
 * never kept waiting by the network. [backupsOf] gives the folder of a system's previous saves.
 */
class LocalSaves(
    private val root: Folder,
    private val systems: List<String>,
    private val lock: SaveLock,
    private val now: () -> Long = System::currentTimeMillis,
    private val backupsOf: (String) -> Folder,
) {
    /** The names of the files [game] has here (of every game when null); throws [IOException] when a folder cannot be listed. */
    suspend fun paths(game: GameFiles?): List<SavePath> =
        lock.withLock {
            val found = mutableListOf<SavePath>()
            for (system in systems) {
                if (game == null || game.system == system) {
                    val names = root.subfolder(system, create = false)?.let(::saveNames).orEmpty()
                    found.addAll(names.map { SavePath(system, it) })
                }
            }
            found.filter { game == null || game.holds(it) }
        }

    /** The file [path] without reading it when its time is the one of [synced]; null when absent. */
    suspend fun look(
        path: SavePath,
        synced: SyncedFile?,
    ): LocalFile? =
        lock.withLock {
            val modified = folder(path)?.find(path.name)?.modified
            if (synced != null && modified != null && modified == synced.localModified) {
                LocalFile(synced.md5, modified)
            } else {
                readNow(path)?.let { LocalFile(it.md5, it.modified) }
            }
        }

    suspend fun read(path: SavePath): LocalContent? = lock.withLock { readNow(path) }

    /**
     * Writes [bytes] as [path], unless the file is no longer the one of [expectedMd5] (null for absent) or [stopped] says
     * so; the file as written, null when it was left alone. The save it replaces is kept first ([keep]); a replaced
     * state only when [keepState].
     */
    suspend fun replace(
        path: SavePath,
        expectedMd5: String?,
        bytes: ByteArray,
        keepState: Boolean,
        stopped: () -> Boolean,
    ): SyncedFile? =
        lock.withLock {
            val current = readNow(path)
            if (stopped() || current?.md5 != expectedMd5) {
                null
            } else {
                if (current != null && (keepState || isSaveName(path.name))) {
                    keepNow(path, current.bytes)
                }
                write(path, bytes)
                SyncedFile(md5Of(bytes), folder(path)?.find(path.name)?.modified)
            }
        }

    /** Keeps [bytes], the losing version of [path], unless [stopped]: a save among the previous saves of its game, a state as a conflict copy beside it. False when stopped. */
    suspend fun keepLoser(
        path: SavePath,
        bytes: ByteArray,
        stopped: () -> Boolean,
    ): Boolean =
        lock.withLock {
            if (stopped()) {
                false
            } else {
                keepNow(path, bytes)
                true
            }
        }

    private fun keepNow(
        path: SavePath,
        bytes: ByteArray,
    ) {
        if (isSaveName(path.name)) {
            if (!keepPreviousSave(backupsOf(path.system), path.name, bytes, now())) {
                throw IOException("Cannot keep a copy of ${path.name}")
            }
            return
        }
        write(SavePath(path.system, conflictName(path.name)), bytes)
    }

    // The name Syncthing gives to such a copy: every list of saves and states already leaves it out.
    private fun conflictName(name: String): String {
        val format = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT)
        format.timeZone = TimeZone.getTimeZone("UTC")
        val base = name.substringBeforeLast('.')
        val extension = name.substringAfterLast('.')
        return "$base$CONFLICT_MARK${format.format(Date(now()))}.$extension"
    }

    private fun write(
        path: SavePath,
        bytes: ByteArray,
    ) {
        val dir = root.subfolder(path.system, create = true)
        if (dir == null) {
            throw IOException("Cannot create the folder of ${path.system}")
        }
        val written = writeSave(dir, path.name, bytes)
        if (written is SaveWrite.Failed) {
            throw written.cause
        }
    }

    private fun folder(path: SavePath): Folder? = root.subfolder(path.system, create = false)

    private fun readNow(path: SavePath): LocalContent? {
        val dir = folder(path)
        if (dir == null) {
            return null
        }
        return when (val read = readSave(dir, path.name)) {
            SaveRead.Missing -> null
            is SaveRead.Unreadable -> throw read.cause
            is SaveRead.Loaded -> LocalContent(read.bytes, md5Of(read.bytes), dir.find(path.name)?.modified)
        }
    }
}
