package dev.neolao.omniretro.rom

/**
 * The normalised folder names (lowercase, letters and digits only) that place a `.bin`, per system (ADR 021, 025).
 * The Atari entries read "Atari - 2600" and "Atari - 7800" as the thumbnails and No-Intro name them.
 */
private val BIN_FOLDER_NAMES: Map<String, Set<String>> =
    mapOf(
        "md" to setOf("megadrive", "genesis", "segagenesis", "md", "segamegadrivegenesis", "segamegadrive"),
        "atari2600" to setOf("atari2600", "2600", "vcs", "atarivcs"),
        "atari7800" to setOf("atari7800", "7800"),
    )

/** The normalised folder names that place a zip under Arcade whatever it holds (ADR 033). */
private val ARCADE_FOLDER_NAMES = setOf("arcade", "fbneo")

/** The systems a `.bin` can be placed under by its folder. */
internal val BIN_SYSTEMS: Set<String> = BIN_FOLDER_NAMES.keys

/**
 * The names a `.bin` is placed by: the ROM folder's own [rootName], then the folders of [path] above the file.
 * [path] is relative to the ROM folder, with `/` separators.
 * Library scan only; the launch follows the system the library stored.
 */
fun folderNamesOf(
    rootName: String,
    path: String,
): List<String> = listOf(rootName) + path.split('/').dropLast(1)

/** The system whose folder name comes first in [folderNames], whatever its case, spaces and punctuation; null when none does. */
internal fun binSystemOf(folderNames: List<String>): String? {
    for (name in folderNames) {
        val normalised = normalisedFolderName(name)
        val system = BIN_FOLDER_NAMES.entries.firstOrNull { normalised in it.value }?.key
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
