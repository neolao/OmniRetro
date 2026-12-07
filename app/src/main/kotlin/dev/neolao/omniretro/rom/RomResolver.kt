package dev.neolao.omniretro.rom

import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** [id] is recorded in save states: it must never change for a core already shipped. */
enum class Core(
    val id: String,
    val libraryFileName: String,
) {
    MGBA("mgba", "libmgba_libretro_android.so"),
    FCEUMM("fceumm", "libfceumm_libretro_android.so"),
    SNES9X("snes9x", "libsnes9x_libretro_android.so"),
    GAMBATTE("gambatte", "libgambatte_libretro_android.so"),
}

/** The kind of screen a system was played on; it decides the picture filter chosen by Auto. */
enum class ScreenKind { Handheld, Television }

/** The native size of a game's picture, in pixels. */
data class GameSize(
    val width: Int,
    val height: Int,
) {
    val aspect: Float get() = width.toFloat() / height
}

/**
 * What a file extension plays: the [core] running it, the [system] folder name its saves go to, its [screen] and
 * the native [size] of its picture and the [thumbnails] repository of libretro holding its box art.
 */
class Platform(
    val system: String,
    val core: Core,
    val screen: ScreenKind,
    val size: GameSize,
    val thumbnails: String,
)

private val snes =
    Platform(
        "snes",
        Core.SNES9X,
        ScreenKind.Television,
        GameSize(256, 224),
        "Nintendo_-_Super_Nintendo_Entertainment_System",
    )

/** Single table of what can be played: file extension (lowercase) to its platform. */
private val PLATFORM_BY_EXTENSION =
    mapOf(
        "gba" to
            Platform("gba", Core.MGBA, ScreenKind.Handheld, GameSize(240, 160), "Nintendo_-_Game_Boy_Advance"),
        "nes" to
            Platform(
                "nes",
                Core.FCEUMM,
                ScreenKind.Television,
                GameSize(256, 240),
                "Nintendo_-_Nintendo_Entertainment_System",
            ),
        "sfc" to snes,
        "smc" to snes,
        "gb" to Platform("gb", Core.GAMBATTE, ScreenKind.Handheld, GameSize(160, 144), "Nintendo_-_Game_Boy"),
        "gbc" to Platform("gbc", Core.GAMBATTE, ScreenKind.Handheld, GameSize(160, 144), "Nintendo_-_Game_Boy_Color"),
    )

/** The system folder names of everything that can be played, each once. */
val KNOWN_SYSTEMS: List<String> = PLATFORM_BY_EXTENSION.values.map { it.system }.distinct()

/** The screen kind of a system folder name; null when the system is not playable. */
fun screenOf(system: String): ScreenKind? = PLATFORM_BY_EXTENSION.values.firstOrNull { it.system == system }?.screen

/** The native picture size of a system folder name; null when the system is not playable. */
fun gameSizeOf(system: String): GameSize? = PLATFORM_BY_EXTENSION.values.firstOrNull { it.system == system }?.size

/** The libretro thumbnails repository of a system folder name; null when the system is not playable. */
fun thumbnailsOf(system: String): String? = PLATFORM_BY_EXTENSION.values.firstOrNull { it.system == system }?.thumbnails

private const val ZIP_EXTENSION = "zip"

/** The platform a file name plays on, from its extension; null when it cannot be played. */
fun platformOf(fileName: String): Platform? = PLATFORM_BY_EXTENSION[extensionOf(fileName)]

fun isZip(fileName: String): Boolean = extensionOf(fileName) == ZIP_EXTENSION

/** The platform of a zip entry if it is the playable kind of file; the first such entry is the game. */
fun platformOfZipEntry(entry: ZipEntry): Platform? {
    if (entry.isDirectory || baseName(entry.name).isEmpty()) {
        return null
    }
    return platformOf(entry.name)
}

private fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()

sealed interface RomResolution {
    data class Prepared(
        val file: File,
        val core: Core,
        val system: String,
    ) : RomResolution

    sealed interface Failure : RomResolution {
        val fileName: String

        data class Unsupported(
            override val fileName: String,
        ) : Failure

        data class CorruptZip(
            override val fileName: String,
        ) : Failure

        data class Empty(
            override val fileName: String,
        ) : Failure

        data class Unreadable(
            override val fileName: String,
        ) : Failure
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
    if (isZip(displayName)) {
        return resolveZip(displayName, input, targetDir)
    }
    val platform = platformOf(displayName)
    if (platform == null) {
        return RomResolution.Failure.Unsupported(displayName)
    }
    return writeRom(displayName, baseName(displayName), platform, input, targetDir)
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
    val outcome =
        readZipGame(input) { entry, platform, zip ->
            writeRom(zipName, baseName(entry.name), platform, zip, targetDir)
        }
    return when (outcome) {
        is ZipGame.Found -> outcome.value
        ZipGame.NoPlayableEntry -> RomResolution.Failure.Unsupported(zipName)
        ZipGame.Corrupt -> RomResolution.Failure.CorruptZip(zipName)
    }
}

sealed interface ZipGame<out T> {
    data class Found<T>(
        val value: T,
    ) : ZipGame<T>

    data object NoPlayableEntry : ZipGame<Nothing>

    /** Empty, truncated or unreadable zip structure (including entry names that are not valid UTF-8). */
    data object Corrupt : ZipGame<Nothing>
}

/**
 * Walks the zip to its game, the first playable entry, and gives [read] that entry, its platform and
 * the stream positioned on its data. The launch and the library scan both go through here, so they
 * pick the same entry and agree on what a corrupt zip is. An [IOException] other than a corrupt zip is left to the caller.
 */
fun <T> readZipGame(
    input: InputStream,
    read: (ZipEntry, Platform, ZipInputStream) -> T,
): ZipGame<T> {
    try {
        val zip = ZipInputStream(input)
        var sawEntry = false
        while (true) {
            val entry = zip.nextEntry
            if (entry == null) {
                break
            }
            sawEntry = true
            val platform = platformOfZipEntry(entry)
            if (platform != null) {
                return ZipGame.Found(read(entry, platform, zip))
            }
        }
        if (sawEntry) {
            return ZipGame.NoPlayableEntry
        }
        return ZipGame.Corrupt
    } catch (e: ZipException) {
        return ZipGame.Corrupt
    } catch (e: EOFException) {
        return ZipGame.Corrupt
    } catch (e: IllegalArgumentException) {
        // ZipInputStream throws it for an entry name that is not valid UTF-8.
        return ZipGame.Corrupt
    }
}

private fun writeRom(
    sourceName: String,
    fileName: String,
    platform: Platform,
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
    return RomResolution.Prepared(file, platform.core, platform.system)
}

internal fun baseName(path: String): String = path.substringAfterLast('/').substringAfterLast('\\')

/** The core playing a system folder name; null when the system is not playable. */
fun coreOf(system: String): Core? = PLATFORM_BY_EXTENSION.values.firstOrNull { it.system == system }?.core
