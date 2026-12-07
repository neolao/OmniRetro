package dev.neolao.omniretro.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.update.UpdateState

/** Every setting, in one scrolling column; a console opens its own screen. */
@Composable
fun SettingsScreen(
    updateState: UpdateState,
    onCheckUpdates: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var configVersion by remember { mutableIntStateOf(0) }
    var config by remember { mutableStateOf<ConfigStore?>(null) }
    LaunchedEffect(configVersion) { config = activeConfigStore(context) }
    var opened by remember { mutableStateOf<String?>(null) }
    val console = opened
    if (console != null) {
        ConsoleScreen(console, config, onBack = { opened = null }, modifier)
        return
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(
            onClick = { context.startActivity(Intent(context, SetupActivity::class.java)) },
            modifier = Modifier.padding(top = 8.dp),
        ) { Text(stringResource(R.string.settings_set_up_again)) }
        Text(
            stringResource(R.string.settings_save_folder),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        SaveFolderSection(onChosenChange = {})
        Text(
            stringResource(R.string.settings_config_folder),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        ConfigFolderSection(onChanged = { configVersion += 1 })
        ResumeSection()
        SaveWriteSection()
        OrientationSection()
        FastForwardSection()
        RewindSection()
        CoversSection()
        if (onCheckUpdates != null) {
            UpdatesSection(updateState, onCheckUpdates)
        }
        Text(
            stringResource(R.string.settings_consoles),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        for (console in consoles()) {
            Text(
                stringResource(console.nameRes),
                Modifier.fillMaxWidth().clickable { opened = console.system }.padding(vertical = 12.dp),
            )
        }
        Text(
            stringResource(R.string.settings_rom_folders),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        RomFoldersSection(onHasFoldersChange = {})
        Text(
            stringResource(R.string.settings_bios_folder),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        BiosSection()
        Text(
            stringResource(R.string.settings_touch_controls),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        TouchControlsSection()
        Text(
            stringResource(R.string.settings_credits),
            Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
