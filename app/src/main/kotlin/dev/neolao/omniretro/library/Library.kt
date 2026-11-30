package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

private const val PUBLISH_EVERY_UNCHANGED = 50

/** [folder] with the entries of this pass over its own; a folder the pass reached is reachable. */
private fun overlay(
    folder: FolderIndex,
    found: Map<String, LibraryEntry>?,
): FolderIndex {
    if (found == null) {
        return folder
    }
    return FolderIndex(true, folder.entries + found)
}

/**
 * What the home screen shows. [loaded] is true once the stored index was read; [hasFolders] says
 * whether any ROM folder is set; [unreachable] holds the ids of the folders the last scan could not read;
 * [found] counts the playable games confirmed so far by the running scan pass.
 */
data class LibraryState(
    val games: List<Game> = emptyList(),
    val unreachable: Set<String> = emptySet(),
    val hasFolders: Boolean = false,
    val loaded: Boolean = false,
    val scanning: Boolean = false,
    val scanned: Boolean = false,
    val found: Int = 0,
) {
    /** No empty-list message during the first scan, which may still find games. */
    val showEmptyState: Boolean get() = loaded && games.isEmpty() && (scanned || !scanning)
}

/**
 * The games of the ROM folders, kept up to date by background scans on [scope]. One scan runs at a
 * time; requests made during it make exactly one more scan after it. Only the folders of [romFolders]
 * at the time are shown, so a removed folder's games vanish before the next scan ends.
 */
class Library(
    private val scope: CoroutineScope,
    private val load: () -> LibraryIndex,
    private val save: (LibraryIndex) -> Unit,
    private val romFolders: () -> List<RomFolderSource>,
    private val gamesOf: (LibraryIndex) -> List<Game>,
    private val scan: (List<RomFolderSource>, LibraryIndex, (FoundEntry) -> Unit) -> LibraryIndex,
    private val onError: (Throwable) -> Unit,
) {
    private val lock = Any()
    private var index = LibraryIndex()
    private var running = false
    private var again = false
    private val partial = LinkedHashMap<String, MutableMap<String, LibraryEntry>>()
    private var unchangedSincePublish = 0
    private val mutableState = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = mutableState

    private val loading: Job =
        scope.launch {
            val stored = loadOrEmpty()
            synchronized(lock) {
                index = stored
                publish()
                mutableState.update { it.copy(loaded = true) }
            }
        }

    private fun loadOrEmpty(): LibraryIndex {
        try {
            return load()
        } catch (e: RuntimeException) {
            onError(e)
            return LibraryIndex()
        }
    }

    /** Scans the ROM folders in the background, after the running scan if there is one. */
    fun requestScan() {
        val start = synchronized(lock) { begin() }
        if (start) {
            scope.launch { scanUntilDone() }
        }
    }

    /** The ROM folders changed: shows the games of the remaining ones now, then scans. */
    fun foldersChanged() {
        scope.launch { synchronized(lock) { publish() } }
        requestScan()
    }

    private fun begin(): Boolean {
        if (running) {
            again = true
            return false
        }
        running = true
        mutableState.update { it.copy(scanning = true) }
        return true
    }

    private suspend fun scanUntilDone() {
        loading.join()
        try {
            do {
                scanOnce()
                val more = synchronized(lock) { nextRound() }
            } while (more)
        } finally {
            synchronized(lock) { finish() }
        }
    }

    /** True when a request came during the scan; call under [lock]. */
    private fun nextRound(): Boolean {
        if (again) {
            again = false
            return true
        }
        return false
    }

    /** Frees the scanner whatever ended the scans; call under [lock]. */
    private fun finish() {
        again = false
        running = false
        partial.clear()
        publish()
        mutableState.update { it.copy(scanning = false, scanned = true) }
    }

    private fun scanOnce() {
        val before =
            synchronized(lock) {
                partial.clear()
                unchangedSincePublish = 0
                publish()
                index
            }
        val after: LibraryIndex
        try {
            after = scan(romFolders(), before, ::onFound)
        } catch (e: RuntimeException) {
            onError(e)
            return
        }
        synchronized(lock) {
            partial.clear()
            index = after
            publish()
        }
        try {
            save(after)
        } catch (e: IOException) {
            onError(e)
        }
    }

    private fun onFound(found: FoundEntry) {
        synchronized(lock) {
            partial.getOrPut(found.folderId) { LinkedHashMap() }[found.path] = found.entry
            if (!found.read) {
                unchangedSincePublish += 1
            }
            if (found.read || unchangedSincePublish >= PUBLISH_EVERY_UNCHANGED) {
                unchangedSincePublish = 0
                publish()
            }
        }
    }

    /** The index folders and the folders found by this pass, limited to [ids]; call under [lock]. */
    private fun shownFolders(ids: Set<String>): Map<String, FolderIndex> {
        val shown = LinkedHashMap<String, FolderIndex>()
        for ((id, folder) in index.folders) {
            if (id in ids) {
                shown[id] = overlay(folder, partial[id])
            }
        }
        for ((id, entries) in partial) {
            if (id in ids && id !in shown) {
                shown[id] = FolderIndex(true, entries)
            }
        }
        return shown
    }

    /** Publishes the games of the current folders, with this pass's entries over the index; call under [lock]. */
    private fun publish() {
        val sources = romFolders()
        val ids = sources.map { it.id }.toSet()
        val shown = LibraryIndex(shownFolders(ids))
        val foundGames = LibraryIndex(partial.filterKeys { it in ids }.mapValues { FolderIndex(true, it.value) })
        val found = if (partial.isEmpty()) 0 else gamesOf(foundGames).size
        val games = gamesOf(shown)
        val unreachable = shown.folders.filterValues { !it.reachable }.keys
        mutableState.update {
            it.copy(games = games, unreachable = unreachable, hasFolders = ids.isNotEmpty(), found = found)
        }
    }
}
