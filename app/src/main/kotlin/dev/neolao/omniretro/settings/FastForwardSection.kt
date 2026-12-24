package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R

/** How fast fast forward runs; its gamepad button is set per console and pad in the gamepad screen. */
@Composable
fun FastForwardSection() {
    val settings = Settings(LocalContext.current)
    var speed by remember { mutableStateOf(settings.fastForwardSpeed) }
    ChoiceRow(
        title = stringResource(R.string.settings_fast_forward_speed),
        values = FastForwardSpeed.entries,
        current = speed,
        labelOf = { stringResource(R.string.settings_fast_forward_speed_value, it.factor) },
        onPick = {
            speed = it
            settings.fastForwardSpeed = it
        },
    )
}
