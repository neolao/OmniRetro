package dev.neolao.omniretro.settings

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.save.CopyReport
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveRoot
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.BusyDialog
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private sealed interface CopyDialog {
    data class Offer(
        val count: Int,
    ) : CopyDialog

    data object Copying : CopyDialog

    data class Done(
        val report: CopyReport,
    ) : CopyDialog

    /** [earlier] is what the tries before this one copied, for the report of the next. */
    data class Failed(
        val earlier: CopyReport?,
    ) : CopyDialog
}

/**
 * The current save folder, the Choose folder action and the copy of the app's saves, shared by Settings and
 * the setup. [onChosenChange] reports whether a folder is chosen (not app storage), each time the state is refreshed.
 * [chooseModifier] lets the host put the focus on the Choose folder action.
 */
@Composable
fun SaveFolderSection(
    onChosenChange: (Boolean) -> Unit,
    chooseModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var root by remember { mutableStateOf<SaveRoot?>(null) }
    var refusal by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<CopyDialog?>(null) }

    suspend fun refresh() {
        val current = withContext(Dispatchers.IO) { saveRoot(context) }
        root = current
        onChosenChange(current !is SaveRoot.AppStorage)
    }

    fun choose(tree: Uri) {
        refusal = null
        scope.launch {
            val choice = withContext(Dispatchers.IO) { saveLock.withLock { chooseSaveFolder(context, tree) } }
            if (choice == FolderChoice.Refused) {
                refusal = context.getString(R.string.folder_refused)
                return@launch
            }
            refresh()
            val count = withContext(Dispatchers.IO) { saveLock.withLock { countAppSaves(context) } }
            if (count > 0) {
                dialog = CopyDialog.Offer(count)
            }
        }
    }

    fun copy(earlier: CopyReport?) {
        dialog = CopyDialog.Copying
        scope.launch {
            val report = withContext(Dispatchers.IO) { saveLock.withLock { copyAppSavesToChosenFolder(context) } }
            if (report == null) {
                dialog = CopyDialog.Failed(earlier)
                return@launch
            }
            var total = report
            if (earlier != null) {
                total = report.joinedTo(earlier)
            }
            dialog = CopyDialog.Done(total)
        }
    }

    val picker =
        rememberFolderPicker { uri ->
            if (uri != null) {
                choose(uri)
            }
        }

    // The folder may have been disconnected while away: check it each time the screen is shown.
    RefreshOnResume(scope) { refresh() }

    var chooseAgain: (() -> Unit)? = null
    if (root is SaveRoot.Unavailable) {
        chooseAgain = { picker.launch(FolderRole.Save) }
    }
    Column {
        ListRow(label = folderState(root), onClick = chooseAgain)
        AppButton(
            ButtonKind.Secondary,
            onClick = { picker.launch(FolderRole.Save) },
            modifier = chooseModifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.setup_choose_folder))
        }
        refusal?.let { GroupNote(it) }
    }
    CopyDialogs(dialog, onDismiss = { dialog = null }, onCopy = { copy(it) })
}

@Composable
private fun folderState(root: SaveRoot?): String {
    if (root is SaveRoot.Chosen) {
        return root.displayName
    }
    if (root is SaveRoot.Unavailable) {
        return stringResource(R.string.settings_save_folder_unavailable)
    }
    return stringResource(R.string.settings_save_folder_app_storage)
}

@Composable
private fun CopyDialogs(
    dialog: CopyDialog?,
    onDismiss: () -> Unit,
    onCopy: (earlier: CopyReport?) -> Unit,
) {
    when (dialog) {
        null -> Unit
        is CopyDialog.Offer ->
            AlertDialog(
                onDismissRequest = onDismiss,
                text = { Text(pluralStringResource(R.plurals.settings_copy_offer, dialog.count, dialog.count)) },
                confirmButton = {
                    AppButton(
                        ButtonKind.Text,
                        onClick = { onCopy(null) },
                        modifier = Modifier.startFocus(),
                    ) { Text(stringResource(R.string.settings_copy)) }
                },
                dismissButton = {
                    AppButton(
                        ButtonKind.Text,
                        onClick = onDismiss,
                    ) { Text(stringResource(R.string.settings_not_now)) }
                },
            )
        CopyDialog.Copying ->
            BusyDialog(stringResource(R.string.settings_copying))
        is CopyDialog.Done ->
            CopyOutcomeDialog(
                reportText(dialog.report),
                canRetry = dialog.report.failed.isNotEmpty(),
                onDismiss,
                onRetry = { onCopy(dialog.report) },
            )
        is CopyDialog.Failed ->
            CopyOutcomeDialog(
                stringResource(R.string.settings_copy_failed),
                canRetry = true,
                onDismiss,
                onRetry = { onCopy(dialog.earlier) },
            )
    }
}

/** The end of a copy: Close, and Retry first (it has the focus) when something was not copied. */
@Composable
private fun CopyOutcomeDialog(
    text: String,
    canRetry: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val close: @Composable () -> Unit = {
        AppButton(ButtonKind.Text, onClick = onDismiss, modifier = Modifier.startFocus(enabled = !canRetry)) {
            Text(stringResource(R.string.close))
        }
    }
    if (!canRetry) {
        AlertDialog(onDismissRequest = onDismiss, text = { Text(text) }, confirmButton = close)
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = onRetry, modifier = Modifier.startFocus()) {
                Text(stringResource(R.string.states_retry))
            }
        },
        dismissButton = close,
    )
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
