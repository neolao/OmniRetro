package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * The favorites and launch history, kept on [scope]. Memory is the source of truth: a change is
 * published first, then the whole snapshot is saved; a failing save keeps the change and calls [onError].
 * An unreadable stored value loads as empty records and is reported to [onError].
 */
class GameRecordStore(
    private val scope: CoroutineScope,
    private val load: () -> GameRecords,
    private val save: (GameRecords) -> Unit,
    private val onError: (Throwable) -> Unit,
) {
    private val lock = Any()
    private val mutableRecords = MutableStateFlow(GameRecords())
    val records: StateFlow<GameRecords> = mutableRecords

    private val loading: Job =
        scope.launch {
            val stored = loadOrEmpty()
            synchronized(lock) { mutableRecords.value = stored }
        }

    private fun loadOrEmpty(): GameRecords {
        try {
            return load()
        } catch (e: RuntimeException) {
            onError(e)
            return GameRecords()
        }
    }

    fun toggleFavorite(key: GameKey) = change { it.toggleFavorite(key) }

    fun recordLaunch(key: GameKey) = change { it.recordLaunch(key) }

    private fun change(edit: (GameRecords) -> GameRecords) {
        scope.launch {
            loading.join()
            synchronized(lock) {
                val changed = edit(mutableRecords.value)
                mutableRecords.value = changed
                saveOrReport(changed)
            }
        }
    }

    private fun saveOrReport(records: GameRecords) {
        try {
            save(records)
        } catch (e: IOException) {
            onError(e)
        }
    }
}
