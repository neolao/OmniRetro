package dev.neolao.omniretro.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.systemName
import kotlinx.coroutines.launch

/**
 * The picture filter, HD mode and shape of [system] in [config], with the screen layout of the Nintendo DS (nothing is shown while it loads or when it cannot be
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
    if (read is ConfigResult.Unreachable) {
        ConfigUnreachableGroup(stringResource(R.string.settings_display, systemName(system)))
        return
    }
    if (config == null || display == null) {
        return
    }
    val change: (DisplaySettings) -> Unit = { value ->
        val before = display
        read = ConfigResult.Ready(value)
        scope.launch {
            if (config.setSystemDisplay(system, value) is ConfigResult.Unreachable) {
                read = ConfigResult.Ready(before)
                Toast.makeText(context, R.string.config_folder_unreachable, Toast.LENGTH_LONG).show()
            }
        }
    }
    SettingsGroup(stringResource(R.string.settings_display, systemName(system))) {
        if (system == DS_SYSTEM) {
            DsScreensControls(display.dsScreens) { change(display.copy(dsScreens = it)) }
        }
        DisplayControls(
            screen = screen,
            gameSize = gameSize,
            value = display,
            hdCapable = hdCapable,
            onChange = change,
        )
    }
}
