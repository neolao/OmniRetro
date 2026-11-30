package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * What the home screen shows. [loaded] is true once the stored index was read; [hasFolders] says
 * whether any ROM folder is set; [unreachable] holds the ids of the folders the last scan could not read.
 */
data class LibraryState(
    val games: List<Game> = emptyList(),
    val unreachable: Set<String> = emptySet(),
    val hasFolders: Boolean = false,
    val loaded: Boolean = false,
    val scanning: Boolean = false,
)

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
    private val scan: (List<RomFolderSource>, LibraryIndex) -> LibraryIndex,
    private val onError: (IOException) -> Unit,
) {
    private val lock = Any()
    private var index = LibraryIndex()
    private var running = false
    private var again = false
    private val mutableState = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = mutableState

    private val loading: Job =
        scope.launch {
            val stored = load()
            synchronized(lock) {
                index = stored
                publish()
                mutableState.update { it.copy(loaded = true) }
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

    private fun end(): Boolean {
        if (again) {
            again = false
            return true
        }
        running = false
        mutableState.update { it.copy(scanning = false) }
        return false
    }

    private suspend fun scanUntilDone() {
        loading.join()
        do {
            scanOnce()
            val more = synchronized(lock) { end() }
        } while (more)
    }

    private fun scanOnce() {
        val before = synchronized(lock) { index }
        val after = scan(romFolders(), before)
        synchronized(lock) {
            index = after
            publish()
        }
        try {
            save(after)
        } catch (e: IOException) {
            onError(e)
        }
    }

    /** Publishes the games of the current folders; call under [lock]. */
    private fun publish() {
        val sources = romFolders()
        val ids = sources.map { it.id }.toSet()
        val shown = LibraryIndex(index.folders.filterKeys { it in ids })
        val games = gamesOf(shown)
        val unreachable = shown.folders.filterValues { !it.reachable }.keys
        mutableState.update { it.copy(games = games, unreachable = unreachable, hasFolders = ids.isNotEmpty()) }
    }
}
