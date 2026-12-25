package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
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
import dev.neolao.omniretro.options.ValueChoice
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.startFocus

/**
 * A list of [labels] to pick one from, [selected] being the one in force; [onPick] gets the picked index. A label
 * has a line under it when [descriptions] has one at its index.
 */
@Composable
fun ChoiceDialog(
    title: String,
    labels: List<String>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    descriptions: List<String> = emptyList(),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for ((index, label) in labels.withIndex()) {
                    Choice(
                        label = label,
                        description = descriptions.getOrNull(index),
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

/**
 * A row showing the [current] one of [values], as [labelOf] names it, that opens a [ChoiceDialog] of them; [onPick] gets
 * the picked one. [valueBelow] puts the value under the title, for values too long to share its line.
 */
@Composable
fun <T> ChoiceRow(
    title: String,
    values: List<T>,
    current: T,
    labelOf: @Composable (T) -> String,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueBelow: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    val value = labelOf(current)
    val supporting = value.takeIf { valueBelow }
    val trailing = value.takeUnless { valueBelow }
    ListRow(
        label = title,
        supporting = supporting,
        trailing = trailing,
        showChevron = true,
        enabled = enabled,
        modifier = modifier,
        onClick = { open = true },
    )
    if (open) {
        ChoiceDialog(
            title = title,
            labels = values.map { labelOf(it) },
            selected = values.indexOf(current),
            onPick = { index ->
                onPick(values[index])
                open = false
            },
            onDismiss = { open = false },
        )
    }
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
