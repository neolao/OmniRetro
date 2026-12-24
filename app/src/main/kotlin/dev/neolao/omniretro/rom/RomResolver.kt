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
    GENESIS_PLUS_GX("genesis_plus_gx", "libgenesis_plus_gx_libretro_android.so"),
    MELONDS_DS("melondsds", "libmelondsds_libretro_android.so"),
    STELLA("stella", "libstella_libretro_android.so"),
    PROSYSTEM("prosystem", "libprosystem_libretro_android.so"),
    HANDY("handy", "libhandy_libretro_android.so"),
    MEDNAFEN_PCE_FAST("mednafen_pce_fast", "libmednafen_pce_fast_libretro_android.so"),
    MEDNAFEN_NGP("mednafen_ngp", "libmednafen_ngp_libretro_android.so"),
    MEDNAFEN_WSWAN("mednafen_wswan", "libmednafen_wswan_libretro_android.so"),
    FBNEO("fbneo", "libfbneo_libretro_android.so"),
    PCSX_REARMED("pcsx_rearmed", "libpcsx_rearmed_libretro_android.so"),
    MUPEN64PLUS_NEXT("mupen64plus_next_gles3", "libmupen64plus_next_gles3_libretro_android.so"),
    PPSSPP("ppsspp", "libppsspp_libretro_android.so"),
}

/** The kind of screen a system was played on; it decides the picture filter chosen by Auto. */
enum class ScreenKind { Handheld, Television }

/**
 * The native size of a game's picture, in pixels, and the [ratioWidth] by [ratioHeight] shape the core shows it in
 * (the size's own shape unless the core draws wide pixels).
 */
data class GameSize(
    val width: Int,
    val height: Int,
    val ratioWidth: Int = width,
    val ratioHeight: Int = height,
) {
    val aspect: Float get() = ratioWidth.toFloat() / ratioHeight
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
    /** Extensions of the images a disc system reads in place; anything else, zipped or not, is copied (see [discResolution]). */
    val inPlaceExtensions: Set<String> = emptySet(),
)

private val snes =
    Platform(
        "snes",
        Core.SNES9X,
        ScreenKind.Television,
        GameSize(256, 224),
        "Nintendo_-_Super_Nintendo_Entertainment_System",
    )

private val megaDrive =
    Platform(
        "md",
        Core.GENESIS_PLUS_GX,
        ScreenKind.Television,
        GameSize(320, 224),
        "Sega_-_Mega_Drive_-_Genesis",
    )

private val atari2600 =
    Platform("atari2600", Core.STELLA, ScreenKind.Television, GameSize(160, 210, 4, 3), "Atari_-_2600")

private val atari7800 =
    Platform("atari7800", Core.PROSYSTEM, ScreenKind.Television, GameSize(320, 223, 4, 3), "Atari_-_7800")

private val lynx = Platform("lynx", Core.HANDY, ScreenKind.Handheld, GameSize(160, 102), "Atari_-_Lynx")

private val pce =
    Platform(
        "pce",
        Core.MEDNAFEN_PCE_FAST,
        ScreenKind.Television,
        GameSize(256, 224),
        "NEC_-_PC_Engine_-_TurboGrafx_16",
    )

private val ngp =
    Platform("ngp", Core.MEDNAFEN_NGP, ScreenKind.Handheld, GameSize(160, 152), "SNK_-_Neo_Geo_Pocket")

private val ngc =
    Platform("ngc", Core.MEDNAFEN_NGP, ScreenKind.Handheld, GameSize(160, 152), "SNK_-_Neo_Geo_Pocket_Color")

private val ws =
    Platform("ws", Core.MEDNAFEN_WSWAN, ScreenKind.Handheld, GameSize(224, 144), "Bandai_-_WonderSwan")

private val wsc =
    Platform("wsc", Core.MEDNAFEN_WSWAN, ScreenKind.Handheld, GameSize(224, 144), "Bandai_-_WonderSwan_Color")

private val n64 =
    Platform("n64", Core.MUPEN64PLUS_NEXT, ScreenKind.Television, GameSize(320, 240), "Nintendo_-_Nintendo_64")

/** A PSP disc image is read in place (see [discResolution]); a `.pbp` is a directory-based executable PPSSPP opens by path. */
private val psp =
    Platform(
        PSP_SYSTEM,
        Core.PPSSPP,
        ScreenKind.Handheld,
        GameSize(480, 272),
        "Sony_-_PlayStation_Portable",
        inPlaceExtensions = setOf("iso", "cso"),
    )

/** No extension places the discs: a `.chd`, `.cue`, `.m3u` or `.pbp` goes by its folder (see [folderSystemOf]). */
private val psx =
    Platform(
        PSX_SYSTEM,
        Core.PCSX_REARMED,
        ScreenKind.Television,
        GameSize(320, 240),
        "Sony_-_PlayStation",
        inPlaceExtensions = setOf("chd", "cue", "pbp", "m3u"),
    )

private val segaCd =
    Platform(
        SEGA_CD_SYSTEM,
        Core.GENESIS_PLUS_GX,
        ScreenKind.Television,
        GameSize(320, 224),
        "Sega_-_Mega-CD_-_Sega_CD",
        inPlaceExtensions = setOf("chd", "cue", "m3u"),
    )

private val pceCd =
    Platform(
        PC_ENGINE_CD_SYSTEM,
        Core.MEDNAFEN_PCE_FAST,
        ScreenKind.Television,
        GameSize(256, 224),
        "NEC_-_PC_Engine_CD_-_TurboGrafx-CD",
        inPlaceExtensions = setOf("chd", "cue", "m3u"),
    )

/** The system of arcade games; no file extension places it: the library lists a zip there (ADR 033). */
const val ARCADE_SYSTEM = "arcade"

const val SEGA_CD_SYSTEM = "segacd"

const val PC_ENGINE_CD_SYSTEM = "pcecd"

const val PSP_SYSTEM = "psp"

const val PSX_SYSTEM = "psx"

/** The picture size of an arcade game the arcade list does not know; each listed game has its own. */
val ARCADE_DEFAULT_SIZE = GameSize(320, 224)

private val arcade =
    Platform(ARCADE_SYSTEM, Core.FBNEO, ScreenKind.Television, ARCADE_DEFAULT_SIZE, "FBNeo_-_Arcade_Games")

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
        "md" to megaDrive,
        "gen" to megaDrive,
        "smd" to megaDrive,
        "sms" to
            Platform(
                "sms",
                Core.GENESIS_PLUS_GX,
                ScreenKind.Television,
                GameSize(256, 192),
                "Sega_-_Master_System_-_Mark_III",
            ),
        "gg" to Platform("gg", Core.GENESIS_PLUS_GX, ScreenKind.Handheld, GameSize(160, 144, 4, 3), "Sega_-_Game_Gear"),
        "nds" to Platform("nds", Core.MELONDS_DS, ScreenKind.Handheld, GameSize(256, 384), "Nintendo_-_Nintendo_DS"),
        "a26" to atari2600,
        "a78" to atari7800,
        "lnx" to lynx,
        "lyx" to lynx,
        "pce" to pce,
        "ngp" to ngp,
        "ngc" to ngc,
        "ws" to ws,
        "wsc" to wsc,
        "z64" to n64,
        "n64" to n64,
        "v64" to n64,
        "iso" to psp,
        "cso" to psp,
    )

private val PLATFORMS: List<Platform> = PLATFORM_BY_EXTENSION.values.distinct() + psx + segaCd + pceCd + arcade

/** The system folder names of everything that can be played, each once. */
val KNOWN_SYSTEMS: List<String> = PLATFORMS.map { it.system }.distinct()

/** The screen kind of a system folder name; null when the system is not playable. */
fun screenOf(system: String): ScreenKind? = platformOfSystem(system)?.screen

/** The native picture size of a system folder name; null when the system is not playable. */
fun gameSizeOf(system: String): GameSize? = platformOfSystem(system)?.size

/** The libretro thumbnails repository of a system folder name; null when the system is not playable. */
fun thumbnailsOf(system: String): String? = platformOfSystem(system)?.thumbnails

private const val ZIP_EXTENSION = "zip"

/**
 * The platform a file name plays on, from its extension; null when it cannot be played.
 * A file of a shared extension (`.bin`, `.chd`) plays on the system whose folder name comes first in [folderNames] (see [folderNamesOf]).
 */
fun platformOf(
    fileName: String,
    folderNames: List<String>,
): Platform? {
    val extension = extensionOf(fileName)
    if (!isSharedExtension(extension)) {
        return PLATFORM_BY_EXTENSION[extension]
    }
    val system = folderSystemOf(extension, folderNames) ?: defaultSystemOf(extension)
    if (system == null) {
        return null
    }
    return platformOfSystem(system)
}

fun isZip(fileName: String): Boolean = extensionOf(fileName) == ZIP_EXTENSION

/**
 * The platform of a file the launch resolves: the one of the system the library [listedSystem] it under
 * (a file of a shared extension counts as that system then); any platform for a file the user picked, where it is refused.
 */
private fun platformListedAs(
    fileName: String,
    listedSystem: String?,
): Platform? {
    val platform = platformPlayedAs(fileName, listedSystem)
    if (listedSystem == null || platform?.system == listedSystem) {
        return platform
    }
    return null
}

private fun platformPlayedAs(
    fileName: String,
    listedSystem: String?,
): Platform? {
    val extension = extensionOf(fileName)
    if (!isSharedExtension(extension)) {
        return PLATFORM_BY_EXTENSION[extension]
    }
    if (listedSystem == null) {
        return defaultSystemOf(extension)?.let { platformOfSystem(it) }
    }
    if (listedSystem !in systemsSharing(extension)) {
        return null
    }
    return platformOfSystem(listedSystem)
}

internal fun platformOfSystem(system: String): Platform? = PLATFORMS.firstOrNull { it.system == system }

internal fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()

sealed interface RomResolution {
    data class Prepared(
        val file: File,
        val core: Core,
        val system: String,
    ) : RomResolution

    /**
     * A disc game the core reads in place from the documents of [files], in order, each under its virtual path (the extension
     * of the first picks the disc reader). [discNames] are the disc entries as their sheet spells them, in disc order, one per
     * disc. [generatedM3u] lists the discs of a set that has no `.m3u`: the app writes it and
     * sends it before [files].
     */
    data class Disc(
        val files: List<DiscFile>,
        val core: Core,
        val system: String,
        val discNames: List<String>,
        val generatedM3u: DiscM3u? = null,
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

        /** The arcade game [fileName] is a clone and its parent romset [parentFileName] is not in the same folder. */
        data class MissingParent(
            override val fileName: String,
            val parentFileName: String,
        ) : Failure

        /** The disc game [fileName] needs [missingFileName], which its `.cue` or `.m3u` lists and the folder does not hold. */
        data class MissingDiscFile(
            override val fileName: String,
            val missingFileName: String,
        ) : Failure

        /** The game [fileName] needs one of the BIOS files [biosFileNames], which the BIOS files do not hold. */
        data class MissingBios(
            override val fileName: String,
            val biosFileNames: List<String>,
        ) : Failure

        /** The game [fileName] needs one of the BIOS files [biosFileNames], which are not the right version. */
        data class WrongVersionBios(
            override val fileName: String,
            val biosFileNames: List<String>,
        ) : Failure

        /** The game [fileName] of [system] needs a core the phone cannot run (it lacks OpenGL ES 3). */
        data class NeedsGles3(
            override val fileName: String,
            val system: String,
        ) : Failure

        /** The files the core of the game [fileName] of [system] needs could not be put in place, for [reason]. */
        data class CoreFilesFailed(
            override val fileName: String,
            val system: String,
            val reason: AssetsFailure,
        ) : Failure
    }
}

/** True when the game [fileName] of [system] is a disc image its platform reads in place (a zipped disc is copied like any zipped ROM). */
fun readsInPlace(
    system: String,
    fileName: String,
): Boolean {
    val platform = platformOfSystem(system)
    if (platform == null) {
        return false
    }
    return extensionOf(fileName) in platform.inPlaceExtensions
}

/**
 * The in-place launch of the lone image [fileName] of [system] at the document [documentUri] gives; null when it is not
 * read in place or when the document is unknown. [documentUri] is only asked for a disc image.
 */
fun discResolution(
    system: String,
    fileName: String,
    documentUri: () -> String?,
): RomResolution.Disc? {
    val platform = platformOfSystem(system)
    if (platform == null || !readsInPlace(system, fileName)) {
        return null
    }
    val uri = documentUri()
    if (uri == null) {
        return null
    }
    return RomResolution.Disc(listOf(DiscFile(fileName, uri)), platform.core, platform.system, listOf(fileName))
}

/**
 * Writes the game behind [displayName] into [targetDir] and says which core plays it.
 * Only the base name of a file or zip entry is used, so nothing is written outside [targetDir].
 * [listedSystem] is the system the library listed the game under, null for a file the user picked: it places a file of a shared extension.
 * When [expectedCrc] is set, a zip gives only an entry whose written content has that CRC (see [contentCrc]; a SNES
 * copier or console header is left out), a refused entry's file is deleted, and Unsupported is returned when none matches.
 * An [java.io.IOException] other than a corrupt zip is left to the caller.
 */
fun resolveRom(
    displayName: String,
    input: InputStream,
    targetDir: File,
    listedSystem: String?,
    expectedCrc: Long?,
): RomResolution {
    if (isZip(displayName)) {
        return resolveZip(displayName, input, targetDir, expectedCrc) { entry ->
            platformListedAs(entry.name, listedSystem)
        }
    }
    val platform = platformListedAs(displayName, listedSystem)
    if (platform == null) {
        return RomResolution.Failure.Unsupported(displayName)
    }
    return writeRom(displayName, baseName(displayName), platform, input, targetDir)
}

/**
 * Opens the game with [openStream] and resolves it; when [expectedCrc] matches no entry of a zip (the game changed
 * since it was indexed), it resolves again without it so the zip's first playable entry still launches.
 * A missing stream or a provider failure (IOException, SecurityException, IllegalArgumentException) gives
 * [RomResolution.Failure.Unreadable] and is passed to [onError] for logging.
 */
fun prepareRom(
    displayName: String,
    openStream: () -> InputStream?,
    targetDir: File,
    listedSystem: String?,
    expectedCrc: Long?,
    onError: (Exception) -> Unit,
): RomResolution {
    try {
        val resolution = resolveOpened(displayName, openStream, targetDir, listedSystem, expectedCrc)
        if (resolution is RomResolution.Failure.Unsupported && expectedCrc != null && isZip(displayName)) {
            return resolveOpened(displayName, openStream, targetDir, listedSystem, null)
        }
        return resolution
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

private fun resolveOpened(
    displayName: String,
    openStream: () -> InputStream?,
    targetDir: File,
    listedSystem: String?,
    expectedCrc: Long?,
): RomResolution {
    val input = openStream()
    if (input == null) {
        return RomResolution.Failure.Unreadable(displayName)
    }
    return input.use { resolveRom(displayName, it, targetDir, listedSystem, expectedCrc) }
}

/** The written game, or null (file deleted) when it is not the one of [expectedCrc]; any expectation is met when null. */
private fun keepIfExpected(
    resolution: RomResolution,
    expectedCrc: Long?,
): RomResolution? {
    if (expectedCrc == null || resolution !is RomResolution.Prepared) {
        return resolution
    }
    if (resolution.file.inputStream().use { contentCrc(it, resolution.system) } == expectedCrc) {
        return resolution
    }
    resolution.file.delete()
    return null
}

private fun resolveZip(
    zipName: String,
    input: InputStream,
    targetDir: File,
    expectedCrc: Long?,
    platformOfEntry: (ZipEntry) -> Platform?,
): RomResolution {
    val outcome =
        readZipGame(input, platformOfEntry) { entry, platform, zip ->
            keepIfExpected(writeRom(zipName, baseName(entry.name), platform, zip, targetDir), expectedCrc)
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
 * Walks the zip to its game, the first playable entry [read] accepts (it returns null to refuse one), and gives [read] that entry, its platform and
 * the stream positioned on its data. The launch and the library scan both go through here, so they
 * pick the same entry and agree on what a corrupt zip is. An [IOException] other than a corrupt zip is left to the caller.
 */
fun <T : Any> readZipGame(
    input: InputStream,
    platformOfEntry: (ZipEntry) -> Platform?,
    read: (ZipEntry, Platform, ZipInputStream) -> T?,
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
            val platform = platformOfZipEntry(entry, platformOfEntry)
            if (platform != null) {
                val value = read(entry, platform, zip)
                if (value != null) {
                    return ZipGame.Found(value)
                }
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

private fun platformOfZipEntry(
    entry: ZipEntry,
    platformOfEntry: (ZipEntry) -> Platform?,
): Platform? {
    if (entry.isDirectory || baseName(entry.name).isEmpty()) {
        return null
    }
    return platformOfEntry(entry)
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

/** The default core of a system folder name; null when the system is not playable. See [chosenCoreOf] for the one in use. */
fun defaultCoreOf(system: String): Core? = platformOfSystem(system)?.core

/** Why a core's bundled files are not in place. */
enum class AssetsFailure { NoSpace, Rejected, Io }
