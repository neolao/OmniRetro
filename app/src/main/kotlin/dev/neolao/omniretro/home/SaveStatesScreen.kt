package dev.neolao.omniretro.home

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SHOT_WIDTH = 96.dp
private val SHOT_HEIGHT = 64.dp

@Composable
private fun entryLabel(entry: StateEntry): String =
    when (entry) {
        StateEntry.Slot1 -> stringResource(R.string.pause_slot, 1)
        StateEntry.Slot2 -> stringResource(R.string.pause_slot, 2)
        StateEntry.Slot3 -> stringResource(R.string.pause_slot, 3)
        StateEntry.Slot4 -> stringResource(R.string.pause_slot, 4)
        StateEntry.Quick -> stringResource(R.string.states_quick)
        StateEntry.Auto -> stringResource(R.string.states_auto)
    }

/**
 * The six save states of [game], each deletable after a confirmation. [saveFolderVersion] changes when the
 * save folder was chosen again, which reads the states again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveStatesScreen(
    game: Game,
    source: GameStatesSource,
    saveFolderVersion: Int,
    onChooseFolder: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var load by remember { mutableStateOf<StatesLoad?>(null) }
    var asking by remember { mutableStateOf<StateEntry?>(null) }
    var failed by remember { mutableStateOf<StateEntry?>(null) }
    LaunchedEffect(game, saveFolderVersion) {
        load = null
        load = source.load(game)
    }

    fun delete(entry: StateEntry) {
        asking = null
        failed = null
        scope.launch {
            if (!source.delete(game, entry)) {
                failed = entry
                return@launch
            }
            val current = load
            if (current is StatesLoad.Rows) {
                val emptied = StateRow(entry, StateContent.Empty)
                load = StatesLoad.Rows(current.rows.map { if (it.entry == entry) emptied else it })
            }
        }
    }
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.states_title, game.title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.states_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
            failed?.let { entry ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.states_delete_failed, entryLabel(entry)), Modifier.weight(1f))
                    TextButton(onClick = { delete(entry) }) { Text(stringResource(R.string.states_retry)) }
                }
            }
            when (val current = load) {
                null -> Loading(R.string.states_loading)
                StatesLoad.Unreachable -> Unreachable(R.string.states_unreachable, onChooseFolder)
                is StatesLoad.Rows -> Rows(current.rows) { asking = it }
            }
        }
    }
    asking?.let { entry ->
        DeleteDialog(entry, onDismiss = { asking = null }, onConfirm = { delete(entry) })
    }
}

@Composable
internal fun Loading(
    @StringRes message: Int,
) {
    Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(24.dp))
        Text(stringResource(message), Modifier.padding(start = 12.dp))
    }
}

@Composable
internal fun Unreachable(
    @StringRes message: Int,
    onChooseFolder: () -> Unit,
) {
    Column(Modifier.padding(vertical = 16.dp)) {
        Text(stringResource(message))
        OutlinedButton(onClick = onChooseFolder, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.setup_choose_folder))
        }
    }
}

@Composable
private fun Rows(
    rows: List<StateRow>,
    onPick: (StateEntry) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows, key = { it.entry }) { row ->
            val filled = row.content !is StateContent.Empty
            Row(
                Modifier.fillMaxWidth().clickable(enabled = filled) { onPick(row.entry) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(entryLabel(row.entry), style = MaterialTheme.typography.titleSmall)
                    Text(statusText(row.content), style = MaterialTheme.typography.bodySmall)
                }
                val content = row.content
                if (content is StateContent.Filled) {
                    Screenshot(content.png)
                }
            }
        }
    }
}

@Composable
private fun statusText(content: StateContent): String =
    when (content) {
        is StateContent.Filled -> content.date
        StateContent.Empty -> stringResource(R.string.states_empty)
        StateContent.Unreadable -> stringResource(R.string.states_unreadable)
    }

@Composable
private fun Screenshot(png: ByteArray) {
    val bitmap by produceState<ImageBitmap?>(null, png) {
        value = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(png, 0, png.size)?.asImageBitmap() }
    }
    val decoded = bitmap
    if (decoded != null) {
        Image(decoded, contentDescription = null, modifier = Modifier.size(SHOT_WIDTH, SHOT_HEIGHT))
    }
}

@Composable
private fun DeleteDialog(
    entry: StateEntry,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    var message = R.string.states_delete_message
    if (entry.mentionsInGameSave()) {
        message = R.string.states_delete_auto_message
    }
    // Cancel is the dismiss button and Delete the confirm one: focus starts on Cancel.
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.states_delete_title, entryLabel(entry))) },
        text = { Text(stringResource(message)) },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.states_delete)) } },
    )
    LaunchedEffect(entry) { cancelFocus.requestFocus() }
}
