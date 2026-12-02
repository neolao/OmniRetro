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
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.rom.screenOf

/** The picture filter, HD mode and shape of [system]; a change is saved at once. */
@Composable
fun DisplaySection(system: String) {
    val screen = screenOf(system)
    val gameSize = gameSizeOf(system)
    if (screen == null || gameSize == null) {
        return
    }
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    val hdCapable = remember { isHdCapable(context) }
    var display by remember { mutableStateOf(settings.display(system)) }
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
                display = it
                settings.setDisplay(system, it)
            },
        )
    }
}

/** The name of a system folder as the user knows it; an unnamed system shows its folder name. */
@Composable
private fun systemName(system: String): String {
    if (system == "gba") {
        return stringResource(R.string.system_gba)
    }
    return system
}
