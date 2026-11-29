package dev.neolao.omniretro.rom

import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

enum class Core(val libraryFileName: String) {
    MGBA("libmgba_libretro_android.so"),
}

/** Single table of what can be played: file extension (lowercase) to the core running it. */
private val CORE_BY_EXTENSION = mapOf("gba" to Core.MGBA)

private const val ZIP_EXTENSION = "zip"

sealed interface RomResolution {
    data class Prepared(val file: File, val core: Core) : RomResolution

    sealed interface Failure : RomResolution {
        val fileName: String

        data class Unsupported(override val fileName: String) : Failure

        data class CorruptZip(override val fileName: String) : Failure

        data class Empty(override val fileName: String) : Failure

        data class Unreadable(override val fileName: String) : Failure
    }
}

/**
 * Writes the game behind [displayName] into [targetDir] and says which core plays it.
 * Only the base name of a file or zip entry is used, so nothing is written outside [targetDir].
 * An [java.io.IOException] other than a corrupt zip is left to the caller.
 */
fun resolveRom(
    displayName: String,
    input: InputStream,
    targetDir: File,
): RomResolution {
    val extension = displayName.substringAfterLast('.', "").lowercase()
    if (extension == ZIP_EXTENSION) {
        return resolveZip(displayName, input, targetDir)
    }
    val core = CORE_BY_EXTENSION[extension]
    if (core == null) {
        return RomResolution.Failure.Unsupported(displayName)
    }
    return writeRom(displayName, baseName(displayName), core, input, targetDir)
}

/**
 * Opens the game with [openStream] and resolves it; a missing stream or a provider failure
 * (IOException, SecurityException, IllegalArgumentException) gives [RomResolution.Failure.Unreadable]
 * and is passed to [onError] for logging.
 */
fun prepareRom(
    displayName: String,
    openStream: () -> InputStream?,
    targetDir: File,
    onError: (Exception) -> Unit,
): RomResolution {
    try {
        val input = openStream()
        if (input == null) {
            return RomResolution.Failure.Unreadable(displayName)
        }
        return input.use { resolveRom(displayName, it, targetDir) }
    } catch (e: IOException) {
        onError(e)
        return RomResolution.Failure.Unreadable(displayName)
    } catch (e: SecurityException) {
        onError(e)
        return RomResolution.Failure.Unreadable(displayName)
    } catch (e: IllegalArgumentException) {
        onError(e)
        return RomResolution.Failure.Unreadable(displayName)
    }
}

private fun resolveZip(
    zipName: String,
    input: InputStream,
    targetDir: File,
): RomResolution {
    try {
        val zip = ZipInputStream(input)
        var sawEntry = false
        while (true) {
            val entry = zip.nextEntry
            if (entry == null) {
                break
            }
            sawEntry = true
            val core = CORE_BY_EXTENSION[entry.name.substringAfterLast('.', "").lowercase()]
            val name = baseName(entry.name)
            if (!entry.isDirectory && core != null && name.isNotEmpty()) {
                return writeRom(zipName, name, core, zip, targetDir)
            }
        }
        if (sawEntry) {
            return RomResolution.Failure.Unsupported(zipName)
        }
        return RomResolution.Failure.CorruptZip(zipName)
    } catch (e: ZipException) {
        return RomResolution.Failure.CorruptZip(zipName)
    } catch (e: EOFException) {
        return RomResolution.Failure.CorruptZip(zipName)
    }
}

private fun writeRom(
    sourceName: String,
    fileName: String,
    core: Core,
    source: InputStream,
    targetDir: File,
): RomResolution {
    targetDir.mkdirs()
    val file = File(targetDir, fileName)
    try {
        file.outputStream().use { source.copyTo(it) }
    } catch (e: IOException) {
        file.delete()
        throw e
    }
    if (file.length() == 0L) {
        file.delete()
        return RomResolution.Failure.Empty(sourceName)
    }
    return RomResolution.Prepared(file, core)
}

internal fun baseName(path: String): String = path.substringAfterLast('/').substringAfterLast('\\')
