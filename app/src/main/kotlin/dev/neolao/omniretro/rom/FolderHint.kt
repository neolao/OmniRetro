package dev.neolao.omniretro.rom

/** The folder names of a normalised Mega Drive folder: lowercase, letters and digits only (ADR 021). */
private val MEGA_DRIVE_NAMES =
    setOf("megadrive", "genesis", "segagenesis", "md", "segamegadrivegenesis", "segamegadrive")

/**
 * The names a `.bin` is placed by: the ROM folder's own [rootName], then the folders of [path] above the file.
 * [path] is relative to the ROM folder, with `/` separators.
 * Library scan only; the launch follows the system the library stored.
 */
fun folderNamesOf(
    rootName: String,
    path: String,
): List<String> = listOf(rootName) + path.split('/').dropLast(1)

/** True when one of [folderNames] reads as a Mega Drive folder, whatever its case, spaces and punctuation. */
internal fun hasMegaDriveName(folderNames: List<String>): Boolean =
    folderNames.any { name -> name.lowercase().filter { it.isLetterOrDigit() } in MEGA_DRIVE_NAMES }
