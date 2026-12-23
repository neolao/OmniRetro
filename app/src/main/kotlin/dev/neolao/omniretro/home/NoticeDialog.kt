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

/** A message to read, with Close, which has the focus. */
@Composable
fun NoticeDialog(
    text: String,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        text = { Text(text) },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = onClose, modifier = Modifier.startFocus()) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
