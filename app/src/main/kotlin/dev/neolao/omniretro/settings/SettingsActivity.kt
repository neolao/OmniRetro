package dev.neolao.omniretro.settings

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.save.CopyReport
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveRoot
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.ui.OmniRetroTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private sealed interface CopyDialog {
    data class Offer(val count: Int) : CopyDialog

    data object Copying : CopyDialog

    data class Done(val report: CopyReport) : CopyDialog

    data object Failed : CopyDialog
}

private const val REPLACING_KEY = "replacing"

private class RomFolderRow(val uri: String, val id: String, val name: String)

class SettingsActivity : ComponentActivity() {
    private var root by mutableStateOf<SaveRoot?>(null)
    private var romFolders by mutableStateOf<List<RomFolderRow>>(emptyList())
    private var removing by mutableStateOf<RomFolderRow?>(null)
    private var replacing: String? = null
    private val cancelFocus = FocusRequester()
    private val library get() = (application as OmniRetroApplication).library
    private var refusal by mutableStateOf<String?>(null)
    private var dialog by mutableStateOf<CopyDialog?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        replacing = savedInstanceState?.getString(REPLACING_KEY)
        setContent {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) {
                        choose(uri)
                    }
                }
            val romPicker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) {
                        chooseRom(uri)
                    }
                }
            OmniRetroTheme {
                SettingsScreen(
                    onChooseFolder = { picker.launch(null) },
                    onChooseRomFolder = { replaced ->
                        replacing = replaced
                        romPicker.launch(null)
                    },
                )
                CopyDialogs()
                RemoveDialog()
            }
        }
    }

    // The system picker may outlive this activity: keep which folder is being re-picked.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(REPLACING_KEY, replacing)
    }

    // The folder may have been disconnected while away: check it each time the screen is shown.
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { refreshRoot() }
        lifecycleScope.launch { refreshRomFolders() }
    }

    private suspend fun refreshRomFolders() {
        romFolders =
            withContext(Dispatchers.IO) {
                Settings(this@SettingsActivity).romFolderUris.map {
                    RomFolderRow(it, romFolderId(it), romFolderName(contentResolver, it))
                }
            }
    }

    private fun chooseRom(tree: Uri) {
        refusal = null
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { chooseRomFolder(this@SettingsActivity, tree, replacing) }
            when (result) {
                RomFolderResult.Done -> library.foldersChanged()
                RomFolderResult.Overlaps -> refusal = getString(R.string.settings_rom_folder_overlap)
                RomFolderResult.NoAccess -> refusal = getString(R.string.settings_rom_folder_no_access)
            }
            refreshRomFolders()
        }
    }

    private fun removeRom(row: RomFolderRow) {
        removing = null
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { removeRomFolder(this@SettingsActivity, row.uri) }
            library.foldersChanged()
            refreshRomFolders()
        }
    }

    private suspend fun refreshRoot() {
        root = withContext(Dispatchers.IO) { saveRoot(this@SettingsActivity) }
    }

    private fun choose(tree: Uri) {
        refusal = null
        lifecycleScope.launch {
            val choice =
                withContext(Dispatchers.IO) { saveLock.withLock { chooseSaveFolder(this@SettingsActivity, tree) } }
            if (choice == FolderChoice.Refused) {
                refusal = getString(R.string.folder_refused)
                return@launch
            }
            refreshRoot()
            val count = withContext(Dispatchers.IO) { saveLock.withLock { countAppSaves(this@SettingsActivity) } }
            if (count > 0) {
                dialog = CopyDialog.Offer(count)
            }
        }
    }

    private fun copy() {
        dialog = CopyDialog.Copying
        lifecycleScope.launch {
            val report =
                withContext(Dispatchers.IO) { saveLock.withLock { copyAppSavesToChosenFolder(this@SettingsActivity) } }
            if (report == null) {
                dialog = CopyDialog.Failed
            } else {
                dialog = CopyDialog.Done(report)
            }
        }
    }

    @Composable
    private fun SettingsScreen(
        onChooseFolder: () -> Unit,
        onChooseRomFolder: (String?) -> Unit,
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.fillMaxWidth().clickable(onClick = onChooseFolder).padding(vertical = 16.dp)) {
                Text(stringResource(R.string.settings_save_folder), style = MaterialTheme.typography.titleMedium)
                Text(folderState())
            }
            RomFolders(onChooseRomFolder)
            refusal?.let { Text(it) }
            Text(
                stringResource(R.string.settings_credits),
                Modifier.padding(top = 24.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    @Composable
    private fun RomFolders(onChooseRomFolder: (String?) -> Unit) {
        val unreachable by library.state.collectAsState()
        Text(
            stringResource(R.string.settings_rom_folders),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        if (romFolders.isEmpty()) {
            Text(stringResource(R.string.settings_rom_folders_empty))
        }
        for (row in romFolders) {
            val isUnreachable = row.id in unreachable.unreachable
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(
                        1f,
                    ).clickable(enabled = isUnreachable) { onChooseRomFolder(row.uri) }.padding(vertical = 8.dp),
                ) {
                    Text(row.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (isUnreachable) {
                        Text(stringResource(R.string.settings_rom_folder_unavailable))
                    }
                }
                TextButton(onClick = { removing = row }) { Text(stringResource(R.string.settings_rom_folder_remove)) }
            }
        }
        TextButton(onClick = { onChooseRomFolder(null) }) { Text(stringResource(R.string.settings_rom_folder_add)) }
    }

    @Composable
    private fun RemoveDialog() {
        val row = removing
        if (row == null) {
            return
        }
        // Cancel is the dismiss button and Remove the confirm one: focus starts on the first button, Cancel.
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.settings_rom_folder_remove_title, row.name)) },
            text = { Text(stringResource(R.string.settings_rom_folder_remove_message)) },
            dismissButton = {
                TextButton(onClick = { removing = null }, modifier = Modifier.focusRequester(cancelFocus)) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = { removeRom(row) }) { Text(stringResource(R.string.settings_rom_folder_remove)) }
            },
        )
        LaunchedEffect(row) { cancelFocus.requestFocus() }
    }

    @Composable
    private fun folderState(): String {
        val current = root
        if (current is SaveRoot.Chosen) {
            return current.displayName
        }
        if (current is SaveRoot.Unavailable) {
            return stringResource(R.string.settings_save_folder_unavailable)
        }
        return stringResource(R.string.settings_save_folder_app_storage)
    }

    @Composable
    private fun CopyDialogs() {
        when (val shown = dialog) {
            null -> Unit
            is CopyDialog.Offer ->
                AlertDialog(
                    onDismissRequest = { dialog = null },
                    text = {
                        Text(pluralStringResource(R.plurals.settings_copy_offer, shown.count, shown.count))
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { copy() },
                        ) { Text(stringResource(R.string.settings_copy)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.settings_not_now)) }
                    },
                )
            CopyDialog.Copying ->
                AlertDialog(
                    onDismissRequest = {},
                    text = { Text(stringResource(R.string.settings_copying)) },
                    confirmButton = {},
                )
            is CopyDialog.Done ->
                AlertDialog(
                    onDismissRequest = { dialog = null },
                    text = { Text(reportText(shown.report)) },
                    confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
                )
            CopyDialog.Failed ->
                AlertDialog(
                    onDismissRequest = { dialog = null },
                    text = { Text(stringResource(R.string.settings_copy_failed)) },
                    confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
                )
        }
    }

    @Composable
    private fun reportText(report: CopyReport): String {
        val lines = mutableListOf(stringResource(R.string.settings_copy_copied, report.copied.size))
        if (report.skipped.isNotEmpty()) {
            lines.add(stringResource(R.string.settings_copy_skipped))
            lines.addAll(report.skipped)
        }
        if (report.failed.isNotEmpty()) {
            lines.add(stringResource(R.string.settings_copy_failed_names))
            lines.addAll(report.failed)
        }
        return lines.joinToString("\n")
    }
}
