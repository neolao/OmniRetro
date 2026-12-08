package dev.neolao.omniretro.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.ListRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class RomFolderRow(
    val uri: String,
    val id: String,
    val name: String,
)

/**
 * The ROM folders with their Remove actions and the Add folder action, shared by Settings and the setup.
 * [onHasFoldersChange] reports whether at least one ROM folder is listed, each time the list is refreshed.
 * [addModifier] lets the host put the focus on the Add folder action.
 */
@Composable
fun RomFoldersSection(
    onHasFoldersChange: (Boolean) -> Unit,
    addModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val library = (context.applicationContext as OmniRetroApplication).library
    val libraryState by library.state.collectAsState()
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<RomFolderRow>>(emptyList()) }
    var removing by remember { mutableStateOf<RomFolderRow?>(null) }
    var refusal by remember { mutableStateOf<String?>(null) }
    // The system picker may outlive this screen: keep which folder is being re-picked.
    var replacing by rememberSaveable { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        rows =
            withContext(Dispatchers.IO) {
                Settings(context).romFolderUris.map {
                    RomFolderRow(it, romFolderId(it), romFolderName(context.contentResolver, it))
                }
            }
        onHasFoldersChange(rows.isNotEmpty())
    }

    fun choose(tree: Uri) {
        refusal = null
        scope.launch {
            when (withContext(Dispatchers.IO) { chooseRomFolder(context, tree, replacing) }) {
                RomFolderResult.Done -> library.foldersChanged()
                RomFolderResult.Overlaps -> refusal = context.getString(R.string.settings_rom_folder_overlap)
                RomFolderResult.NoAccess -> refusal = context.getString(R.string.settings_rom_folder_no_access)
            }
            refresh()
        }
    }

    fun remove(row: RomFolderRow) {
        removing = null
        scope.launch {
            withContext(Dispatchers.IO) { removeRomFolder(context, row.uri) }
            library.foldersChanged()
            refresh()
        }
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                choose(uri)
            }
        }
    val pick = { replaced: String? ->
        replacing = replaced
        picker.launch(null)
    }

    // A folder may have been disconnected while away: check it each time the screen is shown.
    RefreshOnResume(scope) { refresh() }

    Column {
        if (rows.isEmpty()) {
            GroupNote(stringResource(R.string.settings_rom_folders_empty))
        }
        for (row in rows) {
            val isUnreachable = row.id in libraryState.unreachable
            var unavailableText: String? = null
            if (isUnreachable) {
                unavailableText = stringResource(R.string.settings_rom_folder_unavailable)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ListRow(
                    label = row.name,
                    supporting = unavailableText,
                    enabled = isUnreachable,
                    onClick = { pick(row.uri) },
                    modifier = Modifier.weight(1f),
                )
                AppButton(ButtonKind.Destructive, onClick = { removing = row }) {
                    Text(stringResource(R.string.settings_rom_folder_remove))
                }
            }
        }
        AppButton(ButtonKind.Secondary, onClick = { pick(null) }, modifier = addModifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.settings_rom_folder_add))
        }
        if (rows.isNotEmpty()) {
            AppButton(
                ButtonKind.Secondary,
                onClick = { library.requestScan() },
                enabled = canRescan(libraryState.scanning),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.settings_rom_rescan))
            }
        }
        refusal?.let { GroupNote(it) }
    }
    RemoveDialog(removing, onDismiss = { removing = null }, onConfirm = { remove(it) })
}

@Composable
private fun RemoveDialog(
    row: RomFolderRow?,
    onDismiss: () -> Unit,
    onConfirm: (RomFolderRow) -> Unit,
) {
    if (row == null) {
        return
    }
    val cancelFocus = remember { FocusRequester() }
    // Cancel is the dismiss button and Remove the confirm one: focus starts on the first button, Cancel.
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_rom_folder_remove_title, row.name)) },
        text = { Text(stringResource(R.string.settings_rom_folder_remove_message)) },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDismiss, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = { onConfirm(row) },
            ) { Text(stringResource(R.string.settings_rom_folder_remove)) }
        },
    )
    LaunchedEffect(row) { cancelFocus.requestFocus() }
}

/** Runs [refresh] in [scope] each time the screen is resumed (lifecycle-runtime-compose is not a dependency). */
@Composable
internal fun RefreshOnResume(
    scope: CoroutineScope,
    refresh: suspend () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    scope.launch { refresh() }
                }
            }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

/** A rescan is refused while a scan is running: the library would only queue another one. */
fun canRescan(scanning: Boolean): Boolean = !scanning
