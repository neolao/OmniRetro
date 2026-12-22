package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.SwitchRow

/** Vibration switches, the touch one only with [vibrateOnTouch]; the whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun VibrationSection(vibrateOnTouch: Boolean) {
    val settings = Settings(LocalContext.current)
    if (vibrateOnTouch) {
        var touchVibration by remember { mutableStateOf(settings.vibrateOnTouch) }
        SwitchRow(
            label = stringResource(R.string.settings_vibrate_on_touch),
            checked = touchVibration,
            onCheckedChange = {
                touchVibration = it
                settings.vibrateOnTouch = it
            },
        )
    }
    var gameVibration by remember { mutableStateOf(settings.gameVibration) }
    SwitchRow(
        label = stringResource(R.string.settings_game_vibration),
        checked = gameVibration,
        onCheckedChange = {
            gameVibration = it
            settings.gameVibration = it
        },
        description = stringResource(R.string.settings_game_vibration_description),
    )
}
