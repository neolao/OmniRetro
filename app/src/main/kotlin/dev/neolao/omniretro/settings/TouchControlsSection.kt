package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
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
import dev.neolao.omniretro.R

/** The touch controls options: whether a press vibrates. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun TouchControlsSection() {
    val settings = Settings(LocalContext.current)
    var vibrate by remember { mutableStateOf(settings.vibrateOnTouch) }
    Row(
        Modifier.fillMaxWidth().toggleable(
            value = vibrate,
            role = Role.Switch,
            onValueChange = {
                vibrate = it
                settings.vibrateOnTouch = it
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.settings_vibrate_on_touch), Modifier.weight(1f))
        Switch(checked = vibrate, onCheckedChange = null)
    }
}
