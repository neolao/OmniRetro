package dev.neolao.omniretro.home

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R

/** Shown when the game screen died without closing; leaving the dialog goes back to the library. */
@Composable
fun CrashDialog(
    gameName: String,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(stringResource(R.string.crash_message, gameName)) },
        confirmButton = { TextButton(onClick = onRestart) { Text(stringResource(R.string.crash_restart)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.crash_back_to_library)) } },
    )
}
