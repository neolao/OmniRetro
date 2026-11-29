package dev.neolao.omniretro.settings

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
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

class SettingsActivity : ComponentActivity() {
    private var root by mutableStateOf<SaveRoot?>(null)
    private var refusal by mutableStateOf<String?>(null)
    private var dialog by mutableStateOf<CopyDialog?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) {
                        choose(uri)
                    }
                }
            OmniRetroTheme {
                SettingsScreen { picker.launch(null) }
                CopyDialogs()
            }
        }
    }

    // The folder may have been disconnected while away: check it each time the screen is shown.
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { refreshRoot() }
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
    private fun SettingsScreen(onChooseFolder: () -> Unit) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.fillMaxWidth().clickable(onClick = onChooseFolder).padding(vertical = 16.dp)) {
                Text(stringResource(R.string.settings_save_folder), style = MaterialTheme.typography.titleMedium)
                Text(folderState())
            }
            refusal?.let { Text(it) }
        }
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
