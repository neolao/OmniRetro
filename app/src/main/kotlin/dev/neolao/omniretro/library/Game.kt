package dev.neolao.omniretro.library

/** A game to show and launch: [path] is relative to the ROM folder [folderId]. */
data class Game(
    val title: String,
    val folderId: String,
    val path: String,
    val fileName: String,
    val system: String,
    val crc: Long,
)

private fun playableEntries(
    index: LibraryIndex,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): List<Triple<String, String, LibraryEntry>> {
    val playable = ArrayList<Triple<String, String, LibraryEntry>>()
    for ((folderId, folder) in index.folders) {
        if (!folder.reachable) {
            continue
        }
        for ((path, entry) in folder.entries) {
            val system = entry.system
            if (system != null && system in playableSystems && !isBios(entry.fileName, entry.size, entry.crc)) {
                playable += Triple(folderId, path, entry)
            }
        }
    }
    return playable
}

/** How many games [visibleGames] would list for the same arguments, without building them. */
fun countPlayable(
    index: LibraryIndex,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): Int = playableEntries(index, playableSystems, isBios).size

/**
 * The games of the reachable folders whose system is in [playableSystems], sorted by title ignoring case.
 * The title is the one of the system's database in [databases], else the file name without extension.
 * A file whose name, size and CRC [isBios] accepts is a BIOS, not a game: it stays in the index for BIOS detection.
 */
fun visibleGames(
    index: LibraryIndex,
    databases: Map<String, GameDatabase>,
    playableSystems: Collection<String>,
    isBios: (fileName: String, size: Long, crc: Long) -> Boolean,
): List<Game> {
    val keyed = ArrayList<Pair<String, Game>>()
    for ((folderId, path, entry) in playableEntries(index, playableSystems, isBios)) {
        val system = checkNotNull(entry.system)
        val title = databases[system]?.title(entry.crc) ?: entry.fileName.substringBeforeLast('.')
        keyed += title.lowercase() to Game(title, folderId, path, entry.fileName, system, entry.crc)
    }
    return keyed.sortedWith(compareBy({ it.first }, { it.second.folderId }, { it.second.path })).map { it.second }
}
