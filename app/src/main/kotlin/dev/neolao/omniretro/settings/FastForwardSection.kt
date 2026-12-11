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
import dev.neolao.omniretro.ui.GroupSubtitle

/** How fast fast forward runs; its gamepad button is set per console and pad in the gamepad screen. */
@Composable
fun FastForwardSection() {
    val settings = Settings(LocalContext.current)
    var speed by remember { mutableStateOf(settings.fastForwardSpeed) }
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
    }
}
