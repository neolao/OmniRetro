package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R

/** How fast fast forward runs, and which gamepad button turns it on and off. */
@Composable
fun FastForwardSection() {
    val settings = Settings(LocalContext.current)
    var speed by remember { mutableStateOf(settings.fastForwardSpeed) }
    var button by remember { mutableStateOf(settings.fastForwardButton) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(stringResource(R.string.settings_fast_forward_speed), style = MaterialTheme.typography.titleMedium)
        for (choice in FastForwardSpeed.entries) {
            Choice(
                label = stringResource(R.string.settings_fast_forward_speed_value, choice.factor),
                selected = choice == speed,
                enabled = true,
                onClick = {
                    speed = choice
                    settings.fastForwardSpeed = choice
                },
            )
        }
        Text(
            stringResource(R.string.settings_fast_forward_button),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.settings_fast_forward_button_explanation),
            style = MaterialTheme.typography.bodySmall,
        )
        for (choice in FastForwardButton.entries) {
            Choice(
                label = stringResource(buttonLabel(choice)),
                selected = choice == button,
                enabled = true,
                onClick = {
                    button = choice
                    settings.fastForwardButton = choice
                },
            )
        }
    }
}

internal fun buttonLabel(button: FastForwardButton): Int =
    when (button) {
        FastForwardButton.NONE -> R.string.settings_fast_forward_button_none
        FastForwardButton.R2 -> R.string.settings_fast_forward_button_r2
        FastForwardButton.L2 -> R.string.settings_fast_forward_button_l2
    }
