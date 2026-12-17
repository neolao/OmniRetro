package dev.neolao.omniretro.rom

import java.io.IOException

/** One file of a disc game: the core reads the document [documentUri] under [virtualPath]. */
data class DiscFile(
    val virtualPath: String,
    val documentUri: String,
)

/** The `.m3u` the app writes for a set of discs: [text] lists the disc entries, one per line, to be sent as [virtualPath]. */
data class DiscM3u(
    val virtualPath: String,
    val text: String,
)

/** The virtual folder of every file of a set: a core finds a sheet's files beside it, and the names match exactly. */
private const val DISC_FOLDER = "/disc/"
private const val M3U = "m3u"
private const val CUE = "cue"

/**
 * The launch of the disc game [fileName] of [system] among the [siblings] of its folder (ADR 036): every file of its set under
 * one virtual folder, named as the `.cue` or `.m3u` spells them, in the order the core meets them. [referencesOf] gives the file
 * names a sheet lists (read live, so a changed sheet counts), [indexedReferences] the ones the library index stored per sheet,
 * which tell the sheets that cite [fileName], and [documentUri] the document of a folder file.
 * An `.m3u` of the folder that cannot be read lists nothing and [onSkippedSheet] gets its name and the failure, unless it
 * is the game or the index ties it to the game: then the launch is an Unreadable failure naming it. The `.cue` of a disc that
 * cannot be read throws.
 * A set of several discs without an `.m3u` gets a generated one; a lone image is one file under its own name.
 * Null when the game is not read in place; a failure names the file the folder lacks.
 */
@Throws(IOException::class)
fun discLaunch(
    system: String,
    fileName: String,
    siblings: List<String>,
    indexedReferences: Map<String, List<String>>,
    referencesOf: (String) -> List<String>,
    onSkippedSheet: (String, IOException) -> Unit,
    documentUri: (String) -> String?,
): RomResolution? {
    val platform = platformOfSystem(system)
    if (platform == null || !readsInPlace(system, fileName)) {
        return null
    }
    val sheets = m3uReferencesOf(fileName, siblings, indexedReferences, referencesOf, onSkippedSheet)
    if (sheets.unreadable != null) {
        return RomResolution.Failure.Unreadable(sheets.unreadable)
    }
    val m3uReferences = sheets.references
    val set =
        discSetsOf(siblings, m3uReferences) { readsInPlace(system, it) }.firstOrNull {
            it.discs.first() ==
                fileName
        }
    val m3u = playerM3uOf(fileName, set)
    if (set == null && m3u == null) {
        return discResolution(system, fileName) { documentUri(fileName) }
    }
    val entries = entriesOf(fileName, set, m3u, m3uReferences)
    if (entries.isEmpty()) {
        return RomResolution.Failure.Empty(fileName)
    }
    val generated = generatedM3uOf(m3u, set?.name, entries)
    val byLowercase = namesByLowercase(siblings)
    val planned = LinkedHashMap<String, String>()
    if (m3u != null) {
        planned[DISC_FOLDER + m3u] = m3u
    }
    for (entry in entries) {
        val found = byLowercase[entry.lowercase()]
        if (found == null) {
            return RomResolution.Failure.MissingDiscFile(fileName, entry)
        }
        planned[DISC_FOLDER + entry] = found
        if (extensionOf(found) != CUE) {
            continue
        }
        for (bin in referencesOf(found)) {
            val binFound = byLowercase[bin.lowercase()]
            if (binFound == null) {
                return RomResolution.Failure.MissingDiscFile(fileName, bin)
            }
            planned[DISC_FOLDER + bin] = binFound
        }
    }
    val files = ArrayList<DiscFile>()
    for ((virtualPath, document) in planned) {
        val uri = documentUri(document)
        if (uri == null) {
            return RomResolution.Failure.Unreadable(fileName)
        }
        files += DiscFile(virtualPath, uri)
    }
    return RomResolution.Disc(files, platform.core, platform.system, entries, generated)
}

/** What the `.m3u` files of the folder list, and the first one the game needs that could not be read. */
private class M3uSheets(
    val references: Map<String, List<String>>,
    val unreadable: String?,
)

/** A sheet is needed when it is the game or the index says it lists the game's file; the others are skipped when unreadable. */
private fun m3uReferencesOf(
    fileName: String,
    siblings: List<String>,
    indexedReferences: Map<String, List<String>>,
    referencesOf: (String) -> List<String>,
    onSkippedSheet: (String, IOException) -> Unit,
): M3uSheets {
    val references = HashMap<String, List<String>>()
    for (sibling in siblings.filter { extensionOf(it) == M3U }) {
        try {
            references[sibling] = referencesOf(sibling)
        } catch (failure: IOException) {
            if (sibling == fileName || citesFile(indexedReferences[sibling].orEmpty(), fileName)) {
                return M3uSheets(references, sibling)
            }
            references[sibling] = emptyList()
            onSkippedSheet(sibling, failure)
        }
    }
    return M3uSheets(references, null)
}

private fun citesFile(
    references: List<String>,
    fileName: String,
): Boolean = references.any { it.equals(fileName, ignoreCase = true) }

/** The `.m3u` the player keeps for the game: the game itself, or the one its set hides; null when it has none. */
private fun playerM3uOf(
    fileName: String,
    set: DiscSet?,
): String? {
    if (extensionOf(fileName) == M3U) {
        return fileName
    }
    return set?.hidden?.firstOrNull { extensionOf(it) == M3U }
}

/** The disc entries to start, as the sheet that lists them spells them: an `.m3u`'s lines, else the set's discs, else the file. */
private fun entriesOf(
    fileName: String,
    set: DiscSet?,
    m3u: String?,
    m3uReferences: Map<String, List<String>>,
): List<String> {
    if (m3u != null) {
        return m3uReferences[m3u].orEmpty().distinct()
    }
    if (set != null) {
        return set.discs
    }
    return listOf(fileName)
}

private fun generatedM3uOf(
    m3u: String?,
    setName: String?,
    entries: List<String>,
): DiscM3u? {
    if (m3u != null || setName == null || entries.size < 2) {
        return null
    }
    return DiscM3u("$DISC_FOLDER$setName.$M3U", entries.joinToString("") { "$it\n" })
}
