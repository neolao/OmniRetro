package dev.neolao.omniretro.home

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.startFocus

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
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onRestart,
                modifier = Modifier.startFocus(),
            ) { Text(stringResource(R.string.crash_restart)) }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDismiss) { Text(stringResource(R.string.crash_back_to_library)) }
        },
    )
}
