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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.rememberIsTelevision
import dev.neolao.omniretro.ui.startFocus
import dev.neolao.omniretro.ui.systemName

/** One console's emulator, display, gamepad buttons, core options and default touch profile. */
@Composable
fun ConsoleScreen(
    system: String,
    config: ConfigStore?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var core by remember { mutableStateOf(Settings(context).chosenCore(system)) }
    var gamepadOpen by remember { mutableStateOf(false) }
    var gamepadOpened by remember { mutableStateOf(false) }
    if (gamepadOpen) {
        GamepadScreen(system, onBack = { gamepadOpen = false }, modifier)
        return
    }
    BackHandler(onBack = onBack)
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.readingWidth()) {
            ScreenHeader(systemName(system), onBack = onBack)
            // The focus starts on the first row, not on Back; from the gamepad screen it returns to its row.
            Column(Modifier.startFocus(enabled = !gamepadOpened)) {
                EmulatorSection(system, core, onCorePick = { core = it })
                DisplaySection(system, config)
                SettingsGroup(stringResource(R.string.settings_controls)) {
                    ListRow(
                        label = stringResource(R.string.settings_gamepad),
                        showChevron = true,
                        modifier = Modifier.startFocus(enabled = gamepadOpened),
                        onClick = {
                            gamepadOpened = true
                            gamepadOpen = true
                        },
                    )
                }
                CoreOptionsSection(system, config, core)
                if (!rememberIsTelevision()) {
                    TouchProfilesSection(system)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
