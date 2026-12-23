package dev.neolao.omniretro.rom

/**
 * The files that make one disc game (ADR 036). [discs] are the file names to start from, in disc order: a `.cue`, a `.chd` or a `.pbp` each;
 * [hidden] are the other files of the set, which the library does not list: the later discs, the bins of a cue and the `.m3u`.
 * [name] is what the game is called when no database names it.
 */
class DiscSet(
    val name: String,
    val discs: List<String>,
    val hidden: Set<String>,
)

internal const val CUE = "cue"
internal const val M3U = "m3u"
private const val BYTE_ORDER_MARK = "\uFEFF"
private val DISC_EXTENSIONS = setOf(CUE, "chd", "pbp")
private val DISC_NUMBER = Regex("""^(.*?) ?\(Disc (\d+)\)(.*)\.([^.]+)$""", RegexOption.IGNORE_CASE)
private val DISC_MARK = Regex("""\s*\(disc\s?\d+( of \d+)?\)""", RegexOption.IGNORE_CASE)
private val CUE_FILE_LINE = Regex("""^FILE\s+(.+)$""", RegexOption.IGNORE_CASE)

/** [title] without its first "(Disc N)" or "(Disc N of M)" mark wherever it sits; the tags after it stay. */
fun withoutDiscMark(title: String): String = title.replaceFirst(DISC_MARK, "")

/** True when [title] holds a mark [withoutDiscMark] removes. */
fun hasDiscMark(title: String): Boolean = DISC_MARK.containsMatchIn(title)

/** True for a text file that lists the files of a disc game, whose content the library reads. */
fun isDiscSheet(fileName: String): Boolean = fileName.substringAfterLast('.', "").lowercase() in setOf(CUE, M3U)

/** The file names the sheet [fileName] with content [text] lists: its FILE lines for a `.cue`, its disc lines for an `.m3u`. */
fun sheetReferences(
    fileName: String,
    text: String,
): List<String> {
    if (extensionOf(fileName) == M3U) {
        return m3uDiscNames(text)
    }
    return cueFileNames(text)
}

/** The file names of the FILE lines of the `.cue` [text], in order; any other line is ignored. */
fun cueFileNames(text: String): List<String> {
    val names = ArrayList<String>()
    for (line in text.removePrefix(BYTE_ORDER_MARK).lines()) {
        val rest = CUE_FILE_LINE.find(line.trim())?.groupValues?.get(1)
        if (rest != null) {
            names += cueFileName(rest.trim())
        }
    }
    return names
}

/** The name in the rest of a FILE line: between quotes, else everything before the file type word. */
private fun cueFileName(rest: String): String {
    if (rest.startsWith('"')) {
        return rest.drop(1).substringBefore('"')
    }
    if (rest.contains(' ')) {
        return rest.substringBeforeLast(' ').trim()
    }
    return rest
}

/** The disc file names of the `.m3u` [text], in order; blank lines and `#` comments are skipped. */
fun m3uDiscNames(text: String): List<String> =
    text
        .removePrefix(BYTE_ORDER_MARK)
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith('#') }

/** The file names of [names] by lowercase name: a sheet's spelling often differs in case from the file (SAF, Windows dumps). */
fun namesByLowercase(names: List<String>): Map<String, String> {
    val byLowercase = LinkedHashMap<String, String>()
    for (name in names) {
        byLowercase.putIfAbsent(name.lowercase(), name)
    }
    return byLowercase
}

/**
 * The disc sets among the file [names] of one folder; [references] holds the file names each `.cue` and `.m3u` lists,
 * matched to [names] whatever their case.
 * An `.m3u` decides its set from the files it cites that are in [names]; the other files named "(Disc N)" are grouped
 * when two or more differ only by N and [readsInPlace] accepts them, unless the `.m3u` took one of them;
 * every other `.cue` is a set of its own.
 */
fun discSetsOf(
    names: List<String>,
    references: Map<String, List<String>>,
    readsInPlace: (String) -> Boolean = { true },
): List<DiscSet> {
    val present = namesByLowercase(names)
    val sets = ArrayList<DiscSet>()
    val claimed = HashSet<String>()
    for (m3u in names.filter { extensionOf(it) == M3U }) {
        val discs =
            references[m3u]
                .orEmpty()
                .mapNotNull { present[it.lowercase()] }
                .filter { it !in claimed }
                .distinct()
        if (discs.isNotEmpty()) {
            sets += discSet(baseNameOf(m3u), discs, references, present, extra = setOf(m3u))
            claimed += discs
        }
    }
    for ((name, discs) in numberedDiscs(names.filter(readsInPlace))) {
        if (discs.none { it in claimed }) {
            sets += discSet(name, discs, references, present)
            claimed += discs
        }
    }
    for (cue in names.filter { extensionOf(it) == CUE && it !in claimed }) {
        sets += discSet(baseNameOf(cue), listOf(cue), references, present)
    }
    return sets
}

private fun discSet(
    name: String,
    discs: List<String>,
    references: Map<String, List<String>>,
    present: Map<String, String>,
    extra: Set<String> = emptySet(),
): DiscSet {
    val bins =
        discs
            .filter {
                extensionOf(
                    it,
                ) == CUE
            }.flatMap { references[it].orEmpty() }
            .mapNotNull { present[it.lowercase()] }
    return DiscSet(name, discs, discs.drop(1).toSet() + bins + extra)
}

/** The groups of two or more files named alike but for "(Disc N)", each with its name without it, in disc order. */
private fun numberedDiscs(names: List<String>): List<Pair<String, List<String>>> {
    val groups = LinkedHashMap<Triple<String, String, String>, MutableList<Pair<Int, String>>>()
    for (name in names) {
        val match = DISC_NUMBER.matchEntire(name)
        val extension = extensionOf(name)
        val number = match?.groupValues?.get(2)?.toIntOrNull()
        if (match != null && number != null && extension in DISC_EXTENSIONS) {
            val key = Triple(match.groupValues[1].trimEnd(), match.groupValues[3], extension)
            groups.getOrPut(key) { ArrayList() } += number to name
        }
    }
    return groups
        .filterValues { it.size >= 2 }
        .map { (key, discs) -> (key.first + key.second) to discs.sortedBy { it.first }.map { it.second } }
}

internal fun baseNameOf(fileName: String): String = fileName.substringBeforeLast('.')
