package dev.neolao.omniretro.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.update.Release
import dev.neolao.omniretro.update.UpdateFailure
import dev.neolao.omniretro.update.UpdateState
import dev.neolao.omniretro.update.formatSize
import java.util.Locale

/** The update flow as a dialog; the states without a dialog (idle, checking, installing) show nothing. */
@Composable
fun UpdateDialog(
    state: UpdateState,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when {
        state is UpdateState.Available -> AvailableDialog(state.release, onUpdate, onLater)
        state is UpdateState.Downloading -> DownloadingDialog(state, onCancel)
        state is UpdateState.PermissionNeeded -> PermissionDialog(onOpenSettings, onLater)
        state is UpdateState.Failed && state.reason == UpdateFailure.Download -> FailedDialog(onRetry, onLater)
    }
}

@Composable
private fun AvailableDialog(
    release: Release,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Column {
                Text(stringResource(R.string.update_version, release.version.toString()))
                val context = LocalContext.current
                val size =
                    formatSize(
                        release.apkSize,
                        Locale.getDefault(),
                    ) { context.getString(R.string.update_size_megabytes, it) }
                Text(stringResource(R.string.update_size, size))
                if (release.notes.isNotEmpty()) {
                    Text(
                        release.notes,
                        Modifier.padding(top = 12.dp).heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                    )
                }
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onUpdate,
            ) { Text(stringResource(R.string.update_install)) }
        },
        dismissButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onLater,
            ) { Text(stringResource(R.string.update_later)) }
        },
    )
}

@Composable
private fun DownloadingDialog(
    state: UpdateState.Downloading,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.update_downloading, state.release.version.toString())) },
        text = {
            Column {
                LinearProgressIndicator(progress = { state.fraction })
                Text(
                    stringResource(R.string.percent_value, (state.fraction * 100).toInt()),
                    Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onCancel,
            ) { Text(stringResource(R.string.update_cancel)) }
        },
    )
}

@Composable
private fun PermissionDialog(
    onOpenSettings: () -> Unit,
    onLater: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        text = { Text(stringResource(R.string.update_permission)) },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = onOpenSettings) { Text(stringResource(R.string.update_open_settings)) }
        },
        dismissButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onLater,
            ) { Text(stringResource(R.string.update_later)) }
        },
    )
}

@Composable
private fun FailedDialog(
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        text = { Text(stringResource(R.string.update_failed)) },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onRetry,
            ) { Text(stringResource(R.string.update_retry)) }
        },
        dismissButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onClose,
            ) { Text(stringResource(R.string.update_close)) }
        },
    )
}
