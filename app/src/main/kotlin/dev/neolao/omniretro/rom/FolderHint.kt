package dev.neolao.omniretro.rom

private val PSX_FOLDER_NAMES = setOf("psx", "playstation", "ps1", "sonyplaystation", "ps")

private val DISC_FOLDER_NAMES =
    mapOf(
        "psx" to PSX_FOLDER_NAMES,
        "segacd" to setOf("segacd", "megacd", "segamegacd", "segacdmegacd", "segamegacdsegacd", "scd"),
        "pcecd" to
            setOf(
                "pcecd",
                "pcenginecd",
                "turbografxcd",
                "turbografx16cd",
                "tg16cd",
                "tgcd",
                "pcenginecdrom",
                "necpcenginecdturbografxcd",
            ),
    )

/**
 * The normalised folder names (lowercase letters and digits only) that place a file of a shared extension, per
 * extension then per system (ADR 021, 025). The Atari entries read "Atari - 2600" and "Atari - 7800" as the
 * thumbnails and No-Intro name them.
 */
private val FOLDER_NAMES_BY_EXTENSION: Map<String, Map<String, Set<String>>> =
    mapOf(
        "bin" to
            mapOf(
                "md" to setOf("megadrive", "genesis", "segagenesis", "md", "segamegadrivegenesis", "segamegadrive"),
                "atari2600" to setOf("atari2600", "2600", "vcs", "atarivcs"),
                "atari7800" to setOf("atari7800", "7800"),
            ),
        "chd" to DISC_FOLDER_NAMES,
        "cue" to DISC_FOLDER_NAMES,
        "m3u" to DISC_FOLDER_NAMES,
        "pbp" to
            mapOf(
                "psx" to PSX_FOLDER_NAMES,
                "psp" to setOf("psp", "playstationportable", "sonypsp", "sonyplaystationportable"),
            ),
    )

/** The system a file of a shared extension plays on when no folder names one; none for the others. */
private val DEFAULT_SYSTEM_BY_EXTENSION = mapOf("pbp" to "psp")

/** The system of a file of the shared [extension] that no folder places: the one it used to play on, if any. */
internal fun defaultSystemOf(extension: String): String? = DEFAULT_SYSTEM_BY_EXTENSION[extension]

/** The normalised folder names that place a zip under Arcade whatever it holds (ADR 033). */
private val ARCADE_FOLDER_NAMES = setOf("arcade", "fbneo")

/** True when [extension] (lowercase) is shared by several systems, which only the folder tells apart. */
internal fun isSharedExtension(extension: String): Boolean = extension in FOLDER_NAMES_BY_EXTENSION

/** The systems a file of the shared [extension] can be placed under by its folder; empty for any other extension. */
internal fun systemsSharing(extension: String): Set<String> = FOLDER_NAMES_BY_EXTENSION[extension].orEmpty().keys

/**
 * The names a file of a shared extension is placed by: the ROM folder's own [rootName], then the folders of [path] above the file.
 * [path] is relative to the ROM folder, with `/` separators.
 * Library scan only; the launch follows the system the library stored.
 */
fun folderNamesOf(
    rootName: String,
    path: String,
): List<String> = listOf(rootName) + path.split('/').dropLast(1)

/**
 * The system of the shared [extension] whose folder name comes first in [folderNames], whatever its case, spaces and
 * punctuation; null when none does.
 */
internal fun folderSystemOf(
    extension: String,
    folderNames: List<String>,
): String? {
    val systems = FOLDER_NAMES_BY_EXTENSION[extension].orEmpty()
    for (name in folderNames) {
        val normalised = normalisedFolderName(name)
        val system = systems.entries.firstOrNull { normalised in it.value }?.key
        if (system != null) {
            return system
        }
    }
    return null
}

/** True when one of [folderNames] is an arcade folder, whatever its case, spaces and punctuation. */
internal fun inArcadeFolder(folderNames: List<String>): Boolean =
    folderNames.any { normalisedFolderName(it) in ARCADE_FOLDER_NAMES }

private fun normalisedFolderName(name: String): String = name.lowercase().filter { it.isLetterOrDigit() }
