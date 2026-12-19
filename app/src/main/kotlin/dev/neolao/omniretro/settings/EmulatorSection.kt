package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.external.ExternalChoice
import dev.neolao.omniretro.external.externalChoiceOf
import dev.neolao.omniretro.external.installedEmulatorPackages
import dev.neolao.omniretro.external.offeredEmulators
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.SettingsGroup

/** Where the games of [system] open: the built-in core or an installed emulator app, chosen in a dialog. */
@Composable
fun EmulatorSection(system: String) {
    val context = LocalContext.current
    val settings = Settings(context)
    var installed by remember { mutableStateOf(installedEmulatorPackages(context)) }
    RefreshOnResume(rememberCoroutineScope()) { installed = installedEmulatorPackages(context) }
    var storedId by remember { mutableStateOf(settings.externalEmulator(system)) }
    var open by remember { mutableStateOf(false) }
    val builtIn = stringResource(R.string.settings_emulator_built_in)
    val choice = externalChoiceOf(system, storedId, installed)
    val current =
        when (choice) {
            ExternalChoice.BuiltIn -> builtIn
            is ExternalChoice.Launch -> choice.emulator.label
            is ExternalChoice.Missing -> stringResource(R.string.settings_emulator_missing, choice.emulator.label)
        }
    SettingsGroup(stringResource(R.string.settings_emulator)) {
        ListRow(label = current, showChevron = true, onClick = { open = true })
    }
    if (open) {
        val offered = offeredEmulators(system, installed)
        val selected =
            when (choice) {
                ExternalChoice.BuiltIn -> 0
                is ExternalChoice.Launch -> offered.indexOf(choice.emulator) + 1
                // A missing emulator is not offered: nothing is shown as in force.
                is ExternalChoice.Missing -> -1
            }
        ChoiceDialog(
            title = stringResource(R.string.settings_emulator),
            labels = listOf(builtIn) + offered.map { it.label },
            selected = selected,
            onPick = { index ->
                val id = offered.getOrNull(index - 1)?.id
                storedId = id
                settings.setExternalEmulator(system, id)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}
