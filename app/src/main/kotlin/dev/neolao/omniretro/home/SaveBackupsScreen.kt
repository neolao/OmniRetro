package dev.neolao.omniretro.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.sizeText
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.launch

/**
 * The backups of [game]'s save, newest first; a tap asks, then restores one. [saveFolderVersion] changes
 * when the save folder was chosen again, which lists the backups again.
 */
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
    var restoringRow by remember { mutableStateOf<BackupRow?>(null) }
    LaunchedEffect(game, saveFolderVersion) {
        load = null
        load = source.load(game)
    }

    fun restore(row: BackupRow) {
        asking = null
        if (restoringRow != null) {
            return
        }
        failed = null
        restored = false
        restoringRow = row
        scope.launch {
            try {
                when (source.restore(game, row.name)) {
                    RestoreOutcome.Restored -> {
                        load = source.load(game)
                        restored = true
                    }
                    RestoreOutcome.Failed -> {
                        load = source.load(game)
                        failed = row
                    }
                    RestoreOutcome.Unreachable -> load = BackupsLoad.Unreachable
                }
            } finally {
                restoringRow = null
            }
        }
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(stringResource(R.string.backups_title, game.title), onBack = onBack)
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).startFocus(load)) {
            if (restored) {
                Text(stringResource(R.string.backups_restored))
            }
            failed?.let { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.backups_restore_failed), Modifier.weight(1f))
                    AppButton(
                        ButtonKind.Text,
                        onClick = { restore(row) },
                    ) { Text(stringResource(R.string.states_retry)) }
                }
            }
            when (val current = load) {
                null -> Loading(R.string.backups_loading)
                BackupsLoad.Unreachable -> Unreachable(R.string.backups_unreachable, onChooseFolder)
                is BackupsLoad.Rows ->
                    Rows(current.rows, restoringRow) {
                        if (restoringRow == null) {
                            asking = it
                        }
                    }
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
    restoringRow: BackupRow?,
    onPick: (BackupRow) -> Unit,
) {
    if (rows.isEmpty()) {
        Text(stringResource(R.string.backups_empty), Modifier.padding(vertical = 16.dp))
        return
    }
    LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows, key = { it.name }) { row ->
            val label =
                stringResource(R.string.backups_item, row.date, LocalContext.current.sizeText(row.size.toLong()))
            var supporting: String? = null
            if (row == restoringRow) {
                supporting = stringResource(R.string.backups_restoring)
            }
            ListRow(label = label, onClick = { onPick(row) }, supporting = supporting, busy = row == restoringRow)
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
            AppButton(ButtonKind.Text, onClick = onDismiss, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onConfirm,
            ) { Text(stringResource(R.string.backups_restore)) }
        },
    )
    LaunchedEffect(row) { cancelFocus.requestFocus() }
}
