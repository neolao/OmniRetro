package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.game.largestRewindEstimate
import dev.neolao.omniretro.game.rewindMemoryMb
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.SwitchRow
import dev.neolao.omniretro.ui.systemName

/** Whether rewind is on, how far back it goes with the memory that costs, and its gamepad button. */
@Composable
fun RewindSection() {
    val settings = Settings(LocalContext.current)
    var enabled by remember { mutableStateOf(settings.rewindEnabled) }
    var window by remember { mutableStateOf(settings.rewindWindow) }
    var button by remember { mutableStateOf(settings.rewindButton) }
    Column {
        SwitchRow(
            label = stringResource(R.string.settings_rewind),
            description = stringResource(R.string.settings_rewind_explanation),
            checked = enabled,
            onCheckedChange = {
                enabled = it
                settings.rewindEnabled = it
            },
        )
        GroupSubtitle(stringResource(R.string.settings_rewind_window))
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
        GroupNote(memoryText(window, settings.rewindSnapshotBytes))
        GroupSubtitle(stringResource(R.string.settings_rewind_button))
        GroupNote(stringResource(R.string.settings_rewind_button_explanation))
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
