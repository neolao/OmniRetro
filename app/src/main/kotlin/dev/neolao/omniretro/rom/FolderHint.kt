package dev.neolao.omniretro.rom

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
        "chd" to
            mapOf(
                "psx" to setOf("psx", "playstation", "ps1", "sonyplaystation", "ps"),
                "segacd" to setOf("segacd", "megacd", "segamegacd", "segacdmegacd", "segamegacdsegacd", "scd"),
            ),
    )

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
