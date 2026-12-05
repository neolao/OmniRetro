package dev.neolao.omniretro.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import kotlinx.coroutines.launch

/**
 * The backups of [game]'s save, newest first; a tap asks, then restores one. [saveFolderVersion] changes
 * when the save folder was chosen again, which lists the backups again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveBackupsScreen(
    game: Game,
    source: GameBackupsSource,
    saveFolderVersion: Int,
    onChooseFolder: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var load by remember { mutableStateOf<BackupsLoad?>(null) }
    var asking by remember { mutableStateOf<BackupRow?>(null) }
    var failed by remember { mutableStateOf<BackupRow?>(null) }
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(game, saveFolderVersion) {
        load = null
        load = source.load(game)
    }

    fun restore(row: BackupRow) {
        asking = null
        failed = null
        restored = false
        scope.launch {
            when (source.restore(game, row.name)) {
                RestoreOutcome.Restored -> {
                    restored = true
                    load = source.load(game)
                }
                RestoreOutcome.Failed -> {
                    failed = row
                    load = source.load(game)
                }
                RestoreOutcome.Unreachable -> load = BackupsLoad.Unreachable
            }
        }
    }
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.backups_title, game.title),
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
            if (restored) {
                Text(stringResource(R.string.backups_restored))
            }
            failed?.let { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.backups_restore_failed), Modifier.weight(1f))
                    TextButton(onClick = { restore(row) }) { Text(stringResource(R.string.states_retry)) }
                }
            }
            when (val current = load) {
                null -> Loading(R.string.backups_loading)
                BackupsLoad.Unreachable -> Unreachable(R.string.backups_unreachable, onChooseFolder)
                is BackupsLoad.Rows -> Rows(current.rows) { asking = it }
            }
        }
    }
    asking?.let { row ->
        RestoreDialog(row, onDismiss = { asking = null }, onConfirm = { restore(row) })
    }
}

@Composable
private fun Rows(
    rows: List<BackupRow>,
    onPick: (BackupRow) -> Unit,
) {
    if (rows.isEmpty()) {
        Text(stringResource(R.string.backups_empty), Modifier.padding(vertical = 16.dp))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows, key = { it.name }) { row ->
            Text(
                stringResource(R.string.backups_item, row.date, row.size),
                Modifier.fillMaxWidth().clickable { onPick(row) }.padding(vertical = 8.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun RestoreDialog(
    row: BackupRow,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    // Cancel is the dismiss button and Restore the confirm one: focus starts on Cancel.
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backups_restore_title, row.date)) },
        text = { Text(stringResource(R.string.backups_restore_message)) },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.backups_restore)) } },
    )
    LaunchedEffect(row) { cancelFocus.requestFocus() }
}
