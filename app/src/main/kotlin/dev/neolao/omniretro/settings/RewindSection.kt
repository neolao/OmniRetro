package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.game.largestRewindEstimate
import dev.neolao.omniretro.game.rewindMemoryMb
import dev.neolao.omniretro.ui.systemName

/** Whether rewind is on, how far back it goes with the memory that costs, and its gamepad button. */
@Composable
fun RewindSection() {
    val settings = Settings(LocalContext.current)
    var enabled by remember { mutableStateOf(settings.rewindEnabled) }
    var window by remember { mutableStateOf(settings.rewindWindow) }
    var button by remember { mutableStateOf(settings.rewindButton) }
    Column(Modifier.padding(top = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = enabled,
                role = Role.Switch,
                onValueChange = {
                    enabled = it
                    settings.rewindEnabled = it
                },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_rewind), Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = null)
        }
        Text(stringResource(R.string.settings_rewind_explanation), style = MaterialTheme.typography.bodySmall)
        Text(
            stringResource(R.string.settings_rewind_window),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        for (choice in RewindWindow.entries) {
            Choice(
                label = stringResource(R.string.settings_rewind_window_value, choice.seconds),
                selected = choice == window,
                enabled = enabled,
                onClick = {
                    window = choice
                    settings.rewindWindow = choice
                },
            )
        }
        Text(memoryText(window, settings.rewindSnapshotBytes), style = MaterialTheme.typography.bodySmall)
        Text(
            stringResource(R.string.settings_rewind_button),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.settings_rewind_button_explanation),
            style = MaterialTheme.typography.bodySmall,
        )
        for (choice in FastForwardButton.entries) {
            Choice(
                label = stringResource(buttonLabel(choice)),
                selected = choice == button,
                enabled = enabled,
                onClick = {
                    button = choice
                    settings.rewindButton = choice
                },
            )
        }
    }
}

@Composable
private fun memoryText(
    window: RewindWindow,
    measuredBytes: Int,
): String {
    if (measuredBytes > 0) {
        return stringResource(R.string.settings_rewind_memory_last, rewindMemoryMb(window.seconds, measuredBytes))
    }
    val largest = largestRewindEstimate()
    return stringResource(
        R.string.settings_rewind_memory_estimate,
        rewindMemoryMb(window.seconds, largest.snapshotBytes),
        systemName(largest.system),
    )
}
