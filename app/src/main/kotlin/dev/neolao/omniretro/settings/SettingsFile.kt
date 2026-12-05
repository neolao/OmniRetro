package dev.neolao.omniretro.settings

import dev.neolao.omniretro.save.LockFile
import java.io.File
import java.io.IOException
import java.util.Properties

private val processMonitor = Any()

/**
 * Key-value settings in one file, safe between processes: every read loads the file, every write
 * holds a file lock, and the file is replaced by a rename. [legacy] gives the values of the former
 * storage, imported once when the file does not exist yet; a failed import leaves no file and is retried.
 */
class SettingsFile(
    private val file: File,
    private val legacy: () -> Map<String, String>,
) {
    private val lockFile = LockFile(File(file.path + ".lock"))

    fun get(key: String): String? {
        importLegacyIfMissing()
        return load().getProperty(key)
    }

    fun set(
        key: String,
        value: String?,
    ) = setAll(mapOf(key to value))

    /** Writes [values] together; a null value removes its key. */
    fun setAll(values: Map<String, String?>) {
        locked {
            importLegacy()
            val current = load()
            for ((key, value) in values) {
                if (value == null) {
                    current.remove(key)
                } else {
                    current.setProperty(key, value)
                }
            }
            write(current)
        }
    }

    private fun importLegacyIfMissing() {
        if (file.exists()) {
            return
        }
        locked { importLegacy() }
    }

    private fun importLegacy() {
        if (file.exists()) {
            return
        }
        val imported = Properties()
        for ((key, value) in legacy()) {
            imported.setProperty(key, value)
        }
        write(imported)
    }

    private fun <T> locked(block: () -> T): T =
        synchronized(processMonitor) {
            lockFile.acquire().use { block() }
        }

    /** A missing or unreadable file reads as no values. */
    private fun load(): Properties {
        val properties = Properties()
        try {
            file.inputStream().use { properties.load(it) }
        } catch (failure: IOException) {
            return Properties()
        } catch (failure: IllegalArgumentException) {
            return Properties()
        }
        return properties
    }

    private fun write(properties: Properties) {
        val temp = File(file.path + ".tmp")
        temp.outputStream().use { properties.store(it, null) }
        if (!temp.renameTo(file)) {
            throw IOException("Cannot replace $file")
        }
    }
}
