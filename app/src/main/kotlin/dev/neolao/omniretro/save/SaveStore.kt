package dev.neolao.omniretro.save

import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** One lock for every read and write of a save, shared by all game screens of the process. */
val saveLock = Mutex()

sealed interface SaveRead {
    data class Loaded(val bytes: ByteArray) : SaveRead

    data object Missing : SaveRead

    /** The file exists but cannot be read: it must never be treated as [Missing]. */
    data class Unreadable(val cause: Exception) : SaveRead
}

sealed interface SaveWrite {
    data object Written : SaveWrite

    data object Skipped : SaveWrite

    data class Failed(val cause: Exception) : SaveWrite
}

fun readSave(file: File): SaveRead {
    try {
        if (!file.exists()) {
            return SaveRead.Missing
        }
        return SaveRead.Loaded(file.readBytes())
    } catch (e: IOException) {
        return SaveRead.Unreadable(e)
    } catch (e: SecurityException) {
        return SaveRead.Unreadable(e)
    }
}

/** Writes through a temp file in the same folder, so [file] is either the old or the new content. */
fun writeSave(
    file: File,
    bytes: ByteArray,
): SaveWrite {
    var temp: File? = null
    try {
        val dir = file.absoluteFile.parentFile
        dir.mkdirs()
        // A short fixed prefix: the game name may already be close to the file name length limit.
        val created = File.createTempFile("save", ".tmp", dir)
        temp = created
        FileOutputStream(created).use {
            it.write(bytes)
            it.flush()
            it.fd.sync()
        }
        if (!created.renameTo(file)) {
            throw IOException("Cannot move $created over $file")
        }
        return SaveWrite.Written
    } catch (e: IOException) {
        temp?.delete()
        return SaveWrite.Failed(e)
    } catch (e: SecurityException) {
        temp?.delete()
        return SaveWrite.Failed(e)
    }
}

/**
 * The save RAM of one play session: remembers the last bytes known on disk so that an
 * unchanged or empty save memory is not written, and never writes when not [writable].
 */
class SaveSession(
    private val file: File,
    loaded: ByteArray?,
    private val writable: Boolean,
) {
    private var known: ByteArray? = loaded

    fun save(sram: ByteArray): SaveWrite {
        if (!writable || sram.isEmpty() || sram.contentEquals(known)) {
            return SaveWrite.Skipped
        }
        val result = writeSave(file, sram)
        if (result == SaveWrite.Written) {
            known = sram.copyOf()
        }
        return result
    }
}
