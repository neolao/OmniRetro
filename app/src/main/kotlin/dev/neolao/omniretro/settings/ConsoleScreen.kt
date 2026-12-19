package dev.neolao.omniretro.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.systemName

/** The emulator, display, core options, default touch profile and gamepad buttons of one console; Back returns through [onBack]. */
@Composable
fun ConsoleScreen(
    system: String,
    config: ConfigStore?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var gamepadOpen by remember { mutableStateOf(false) }
    if (gamepadOpen) {
        GamepadScreen(system, onBack = { gamepadOpen = false }, modifier)
        return
    }
    BackHandler(onBack = onBack)
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.readingWidth()) {
            ScreenHeader(systemName(system), onBack = onBack)
            EmulatorSection(system)
            DisplaySection(system, config)
            CoreOptionsSection(system, config)
            TouchProfilesSection(system)
            SettingsGroup(stringResource(R.string.settings_controls)) {
                ListRow(
                    label = stringResource(R.string.settings_gamepad),
                    showChevron = true,
                    onClick = { gamepadOpen = true },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
