package dev.neolao.omniretro.library

/** A game to show and launch: [path] is relative to the ROM folder [folderId]. */
data class Game(
    val title: String,
    val folderId: String,
    val path: String,
    val fileName: String,
    val system: String,
)

/**
 * The games of the reachable folders whose system is in [playableSystems], sorted by title ignoring case.
 * The title is the one of the system's database in [databases], else the file name without extension.
 */
fun visibleGames(
    index: LibraryIndex,
    databases: Map<String, GameDatabase>,
    playableSystems: Collection<String>,
): List<Game> {
    val games = ArrayList<Game>()
    for ((folderId, folder) in index.folders) {
        if (!folder.reachable) {
            continue
        }
        for ((path, entry) in folder.entries) {
            val system = entry.system
            if (system == null || system !in playableSystems) {
                continue
            }
            val title = databases[system]?.title(entry.crc) ?: entry.fileName.substringBeforeLast('.')
            games += Game(title, folderId, path, entry.fileName, system)
        }
    }
    return games.sortedWith(compareBy({ it.title.lowercase() }, { it.folderId }, { it.path }))
}
