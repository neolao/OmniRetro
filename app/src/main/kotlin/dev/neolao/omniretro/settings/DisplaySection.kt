package dev.neolao.omniretro.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.ui.systemName
import kotlinx.coroutines.launch

/**
 * The picture filter, HD mode and shape of [system] in [config] (nothing is shown while it loads or when it cannot be
 * reached); a change is saved at once.
 */
@Composable
fun DisplaySection(
    system: String,
    config: ConfigStore?,
) {
    val screen = screenOf(system)
    val gameSize = gameSizeOf(system)
    if (screen == null || gameSize == null) {
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hdCapable = remember { isHdCapable(context) }
    var read by remember { mutableStateOf<ConfigResult<DisplaySettings>?>(null) }
    LaunchedEffect(config) { read = config?.systemDisplay(system) }
    val display = (read as? ConfigResult.Ready)?.value
    if (config == null || display == null) {
        return
    }
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            stringResource(R.string.settings_display, systemName(system)),
            style = MaterialTheme.typography.titleMedium,
        )
        DisplayControls(
            screen = screen,
            gameSize = gameSize,
            value = display,
            hdCapable = hdCapable,
            onChange = {
                val before = display
                read = ConfigResult.Ready(it)
                scope.launch {
                    if (config.setSystemDisplay(system, it) is ConfigResult.Unreachable) {
                        read = ConfigResult.Ready(before)
                        Toast.makeText(context, R.string.config_folder_unreachable, Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
    }
}
