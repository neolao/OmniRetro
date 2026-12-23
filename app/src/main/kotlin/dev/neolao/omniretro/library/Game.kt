package dev.neolao.omniretro.library

import dev.neolao.omniretro.rom.DiscSet
import dev.neolao.omniretro.rom.discSetsOf
import dev.neolao.omniretro.rom.hasDiscMark
import dev.neolao.omniretro.rom.readsInPlace
import dev.neolao.omniretro.rom.withoutDiscMark
import dev.neolao.omniretro.save.gameName

/**
 * A game to show and launch: [path] is relative to the ROM folder [folderId]. A disc set (ADR 036) is one game
 * keyed by its first disc, which [path], [fileName] and [crc] describe. [setName] is the name of the set, null for a game
 * that is one file. [coverTitle] is the title its box art is named after: libretro names the one of a game on several discs after its first disc.
 */
data class Game(
    val title: String,
    val folderId: String,
    val path: String,
    val fileName: String,
    val system: String,
    val crc: Long,
    val setName: String? = null,
    val coverTitle: String = title,
) {
    /** The base name of its save and save states: the set's name for a disc set, the file's base name otherwise. */
    fun saveBaseName(): String = setName ?: gameName(fileName)
}

/** A game the library lists: the file [path] of [entry], and the [set] it starts when it is the first disc of one. */
private class Listed(
    val folderId: String,
    val path: String,
    val entry: LibraryEntry,
    val set: DiscSet?,
)

private fun playableEntries(
    index: LibraryIndex,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): List<Listed> {
    val playable = ArrayList<Listed>()
    for ((folderId, folder) in index.folders) {
        if (!folder.reachable) {
            continue
        }
        val byDirectory = folder.entries.entries.groupBy { it.key.substringBeforeLast('/', "") }
        for (siblings in byDirectory.values) {
            val sets = discSetsIn(siblings.map { it.value })
            val hidden = sets.flatMap { it.hidden }.toSet()
            val setStartedBy = sets.associateBy { it.discs.first() }
            for ((path, entry) in siblings) {
                val system = entry.system
                val listable =
                    system != null && system in playableSystems && !isBios(entry.fileName, entry.size, entry.crc)
                if (listable && entry.fileName !in hidden) {
                    playable += Listed(folderId, path, entry, setStartedBy[entry.fileName])
                }
            }
        }
    }
    return playable
}

private fun discSetsIn(entries: List<LibraryEntry>): List<DiscSet> {
    val systemByName = entries.associate { it.fileName to it.system.orEmpty() }
    return discSetsOf(
        entries.map { it.fileName },
        entries.associate { it.fileName to it.references },
        readsInPlace = { name -> readsInPlace(systemByName.getValue(name), name) },
    )
}

/** How many games [visibleGames] would list for the same arguments, without building them. */
fun countPlayable(
    index: LibraryIndex,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): Int = playableEntries(index, playableSystems, isBios).size

/**
 * The games of the reachable folders whose system is in [playableSystems], sorted by title ignoring case.
 * The title is the one of the system's serial list in [serials] for the entry's serial (a set of two discs or more without its disc mark),
 * else the one of the system's database in [databases], else the file name without extension.
 * A file whose name, size and CRC [isBios] accepts is a BIOS, not a game: it stays in the index for BIOS detection.
 */
fun visibleGames(
    index: LibraryIndex,
    databases: Map<String, GameDatabase>,
    serials: Map<String, SerialDatabase>,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): List<Game> {
    val keyed = ArrayList<Pair<String, Game>>()
    for (listed in playableEntries(index, playableSystems, isBios)) {
        val entry = listed.entry
        val system = checkNotNull(entry.system)
        val serialTitle = serialTitleOf(listed, system, serials)
        val title = titleOf(listed, serialTitle, system, databases)
        val coverTitle = coverTitleOf(title, serialTitle, listed.set)
        val game =
            Game(title, listed.folderId, listed.path, entry.fileName, system, entry.crc, listed.set?.name, coverTitle)
        keyed += title.lowercase() to game
    }
    return keyed.sortedWith(compareBy({ it.first }, { it.second.folderId }, { it.second.path })).map { it.second }
}

/** The title per [GameKey], as [visibleGames] gives it; BIOS files included. */
fun titlesByKey(
    index: LibraryIndex,
    databases: Map<String, GameDatabase>,
    serials: Map<String, SerialDatabase>,
    playableSystems: Collection<String>,
): Map<GameKey, String> =
    visibleGames(index, databases, serials, playableSystems) { _, _, _ -> false }
        .associate { it.key to it.title }

/** True for a set of two discs or more: a lone `.cue` is a set of one disc and is named like any other game. */
private fun isMultiDisc(set: DiscSet?): Boolean = set != null && set.discs.size >= 2

/**
 * The title the box art is named after: libretro names a game on several discs after its first disc, which the
 * serial list writes as listed when it has a disc mark, else the shown title with "(Disc 1)".
 */
private fun coverTitleOf(
    title: String,
    serialTitle: String?,
    set: DiscSet?,
): String {
    if (!isMultiDisc(set)) {
        return title
    }
    if (serialTitle != null && hasDiscMark(serialTitle)) {
        return serialTitle
    }
    return "$title (Disc 1)"
}

private fun titleOf(
    listed: Listed,
    serialTitle: String?,
    system: String,
    databases: Map<String, GameDatabase>,
): String {
    if (serialTitle != null) {
        if (isMultiDisc(listed.set)) {
            return withoutDiscMark(serialTitle)
        }
        return serialTitle
    }
    val crcTitle = databases[system]?.title(listed.entry.crc)
    if (crcTitle != null) {
        return crcTitle
    }
    return listed.set?.name ?: listed.entry.fileName.substringBeforeLast('.')
}

/** The serial list's title of the entry as listed; null when the serial is absent or unknown. */
private fun serialTitleOf(
    listed: Listed,
    system: String,
    serials: Map<String, SerialDatabase>,
): String? {
    val serial = listed.entry.serial ?: return null
    return serials[system]?.titleOfDisc(serial)
}
