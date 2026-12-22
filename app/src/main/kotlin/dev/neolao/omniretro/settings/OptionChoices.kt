package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.options.ValueChoice
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.startFocus

/** A list of [labels] to pick one from, [selected] being the one in force; [onPick] gets the picked index. */
@Composable
fun ChoiceDialog(
    title: String,
    labels: List<String>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for ((index, label) in labels.withIndex()) {
                    Choice(
                        label = label,
                        selected = index == selected,
                        onClick = { onPick(index) },
                        modifier = Modifier.startFocus(enabled = index == selected),
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            AppButton(
                ButtonKind.Text,
                onClick = onDismiss,
            ) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}

/** The text of one entry of an option's value list. */
@Composable
fun valueChoiceText(choice: ValueChoice): String {
    val value = choice.value
    if (value == null) {
        return stringResource(R.string.core_option_use_system)
    }
    if (choice.isDefault) {
        return stringResource(R.string.core_option_default_mark, value)
    }
    return value
}
