package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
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
    private val mutableRecords = MutableStateFlow(GameRecords())
    val records: StateFlow<GameRecords> = mutableRecords

    // One consumer applies the edits in call order; edits queued during the load wait in the channel.
    private val edits = Channel<(GameRecords) -> GameRecords>(Channel.UNLIMITED)

    init {
        scope.launch {
            mutableRecords.value = loadOrEmpty()
            for (edit in edits) {
                val changed = edit(mutableRecords.value)
                mutableRecords.value = changed
                saveOrReport(changed)
            }
        }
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
        edits.trySend(edit)
    }

    private fun saveOrReport(records: GameRecords) {
        try {
            save(records)
        } catch (e: IOException) {
            onError(e)
        }
    }
}
