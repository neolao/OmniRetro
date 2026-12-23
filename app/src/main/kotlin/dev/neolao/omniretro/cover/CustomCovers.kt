package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.crcText
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val EXTENSION = ".jpg"
private const val TEMPORARY_SUFFIX = ".tmp"
private val COVER_FILE = Regex("(.+)-([0-9a-f]{8})\\.jpg")

/** A chosen cover; [changedAt] grows each time it is replaced, as the [file] keeps its name. */
data class CustomCover(
    val file: File,
    val changedAt: Long,
)

/**
 * The covers the player chose, one JPEG per game in [dir] named `<system>-<crc8hex>.jpg`, so they outlive a rescan.
 * [byGame] is empty until the folder is listed, then holds the covers; a name of another shape is ignored. Work runs
 * one at a time on the IO dispatcher; a cover is written aside and renamed over the old one, so a failure keeps it.
 */
class CustomCovers(
    private val dir: File,
    scope: CoroutineScope,
) {
    private val lock = Mutex()
    private val current = MutableStateFlow<Map<GameKey, CustomCover>>(emptyMap())
    val byGame: StateFlow<Map<GameKey, CustomCover>> = current

    init {
        scope.launch(Dispatchers.IO) { lock.withLock { current.value = listCovers() } }
    }

    /** Keeps [jpeg] as the cover of [key]; false, with the previous cover kept, when it cannot be written. */
    suspend fun set(
        key: GameKey,
        jpeg: ByteArray,
    ): Boolean {
        if (key.system !in KNOWN_SYSTEMS) {
            return false
        }
        return withContext(Dispatchers.IO) { lock.withLock { write(key, jpeg) } }
    }

    /** Deletes the cover of [key]; false when its file cannot be deleted. */
    suspend fun remove(key: GameKey): Boolean {
        if (key.system !in KNOWN_SYSTEMS) {
            return false
        }
        return withContext(Dispatchers.IO) { lock.withLock { delete(key) } }
    }

    private fun write(
        key: GameKey,
        jpeg: ByteArray,
    ): Boolean {
        val target = File(dir, nameOf(key))
        val temporary = File(dir, nameOf(key) + TEMPORARY_SUFFIX)
        try {
            dir.mkdirs()
            temporary.writeBytes(jpeg)
        } catch (_: IOException) {
            temporary.delete()
            return false
        }
        // Renaming over an existing file is atomic on Android's file systems.
        if (!temporary.renameTo(target)) {
            temporary.delete()
            return false
        }
        val before = current.value[key]
        var changedAt = target.lastModified()
        if (before != null) {
            // Two changes can fall in one tick of the file system's clock.
            changedAt = maxOf(changedAt, before.changedAt + 1)
        }
        current.value = current.value + (key to CustomCover(target, changedAt))
        return true
    }

    private fun delete(key: GameKey): Boolean {
        val target = File(dir, nameOf(key))
        if (target.exists() && !target.delete()) {
            return false
        }
        current.value = current.value - key
        return true
    }

    private fun listCovers(): Map<GameKey, CustomCover> {
        val covers = mutableMapOf<GameKey, CustomCover>()
        for (file in dir.listFiles().orEmpty()) {
            val match = COVER_FILE.matchEntire(file.name)
            if (match != null && match.groupValues[1] in KNOWN_SYSTEMS) {
                val key = GameKey(match.groupValues[1], match.groupValues[2].toLong(16))
                covers[key] = CustomCover(file, file.lastModified())
            }
        }
        return covers
    }

    private fun nameOf(key: GameKey): String = "${key.system}-${crcText(key.crc)}$EXTENSION"
}
