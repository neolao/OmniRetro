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
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle

/** How fast fast forward runs, and which gamepad button turns it on and off. */
@Composable
fun FastForwardSection() {
    val settings = Settings(LocalContext.current)
    var speed by remember { mutableStateOf(settings.fastForwardSpeed) }
    var button by remember { mutableStateOf(settings.fastForwardButton) }
    var refused by remember { mutableStateOf(false) }
    Column {
        GroupSubtitle(stringResource(R.string.settings_fast_forward_speed))
        for (choice in FastForwardSpeed.entries) {
            Choice(
                label = stringResource(R.string.settings_fast_forward_speed_value, choice.factor),
                selected = choice == speed,
                onClick = {
                    speed = choice
                    settings.fastForwardSpeed = choice
                },
            )
        }
        GroupSubtitle(stringResource(R.string.settings_fast_forward_button))
        GroupNote(stringResource(R.string.settings_fast_forward_button_explanation))
        for (choice in FastForwardButton.entries) {
            Choice(
                label = stringResource(buttonLabel(choice)),
                selected = choice == button,
                onClick = {
                    refused = buttonsClash(settings.dsScreenButton, choice)
                    if (!refused) {
                        button = choice
                        settings.fastForwardButton = choice
                    }
                },
            )
        }
        if (refused) {
            GroupNote(stringResource(R.string.settings_fast_forward_button_taken))
        }
    }
}

internal fun buttonLabel(button: FastForwardButton): Int =
    when (button) {
        FastForwardButton.NONE -> R.string.settings_fast_forward_button_none
        FastForwardButton.R2 -> R.string.settings_fast_forward_button_r2
        FastForwardButton.L2 -> R.string.settings_fast_forward_button_l2
    }
