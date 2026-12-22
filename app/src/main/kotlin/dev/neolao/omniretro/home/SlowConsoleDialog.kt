package dev.neolao.omniretro.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.CheckboxRow
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.startFocus

/** Warns that [console] may be slow on this device; [onPlay] receives whether to stop asking for this console. */
@Composable
fun SlowConsoleDialog(
    console: String,
    onPlay: (dontAskAgain: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var dontAskAgain by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.slow_console_message, console))
                CheckboxRow(
                    stringResource(R.string.slow_console_silence),
                    dontAskAgain,
                    { dontAskAgain = it },
                    Modifier.padding(FOCUS_RING_ROOM),
                )
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = { onPlay(dontAskAgain) },
                modifier = Modifier.startFocus(),
            ) { Text(stringResource(R.string.game_menu_play)) }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onCancel) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}
