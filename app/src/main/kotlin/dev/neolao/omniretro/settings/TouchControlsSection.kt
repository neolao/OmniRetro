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

/** The touch controls options: whether a press vibrates. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun TouchControlsSection() {
    val settings = Settings(LocalContext.current)
    var vibrate by remember { mutableStateOf(settings.vibrateOnTouch) }
    SwitchRow(
        label = stringResource(R.string.settings_vibrate_on_touch),
        checked = vibrate,
        onCheckedChange = {
            vibrate = it
            settings.vibrateOnTouch = it
        },
    )
}
