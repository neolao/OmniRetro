package dev.neolao.omniretro.settings

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import dev.neolao.omniretro.sync.SaveSync
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.rememberIsTelevision
import dev.neolao.omniretro.ui.startFocus
import dev.neolao.omniretro.update.UpdateState

private sealed interface SettingsPage {
    data class OfConsole(
        val system: String,
    ) : SettingsPage

    data object BiosFiles : SettingsPage
}

/** Every setting, in one scrolling column; a console and the BIOS files open their own screen. */
@Composable
fun SettingsScreen(
    theme: ThemeChoice,
    onThemeChange: (ThemeChoice) -> Unit,
    updateState: UpdateState,
    onCheckUpdates: (() -> Unit)?,
    saveSync: SaveSync?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val television = rememberIsTelevision()
    var configVersion by remember { mutableIntStateOf(0) }
    var config by remember { mutableStateOf<ConfigStore?>(null) }
    LaunchedEffect(configVersion) { config = activeConfigStore(context) }
    var opened by remember { mutableStateOf<SettingsPage?>(null) }
    var lastOpened by remember { mutableStateOf<SettingsPage?>(null) }
    // Hoisted above the pages so the scroll position survives a page opened and closed.
    val scrollState = rememberScrollState()
    when (val page = opened) {
        is SettingsPage.OfConsole -> {
            ConsoleScreen(page.system, config, onBack = { opened = null }, modifier)
            return
        }
        SettingsPage.BiosFiles -> {
            BiosScreen(onBack = { opened = null }, modifier)
            return
        }
        null -> {}
    }
    Column(modifier.verticalScroll(scrollState)) {
        // Back from a page, the focus returns to the row that opened it.
        Column(Modifier.readingWidth().startFocus(enabled = lastOpened == null)) {
            ScreenHeader(stringResource(R.string.settings))
            SettingsGroup(stringResource(R.string.settings_appearance)) { ThemeSection(theme, onThemeChange) }
            SettingsGroup(stringResource(R.string.settings_playing)) {
                ResumeSection()
                SaveWriteSection()
                if (!television) {
                    OrientationSection()
                }
                FastForwardSection()
                RewindSection()
                VibrationSection(vibrateOnTouch = !television)
            }
            SettingsGroup(stringResource(R.string.settings_library)) {
                CoversSection()
                GroupSubtitle(stringResource(R.string.settings_rom_folders))
                RomFoldersSection(onHasFoldersChange = {})
            }
            SettingsGroup(stringResource(R.string.settings_consoles)) {
                for (console in consoles()) {
                    ListRow(
                        label = stringResource(console.nameRes),
                        showChevron = true,
                        modifier = Modifier.startFocus(enabled = SettingsPage.OfConsole(console.system) == lastOpened),
                        onClick = {
                            lastOpened = SettingsPage.OfConsole(console.system)
                            opened = lastOpened
                        },
                    )
                }
            }
            if (saveSync != null) {
                SettingsGroup(stringResource(saveSync.settingsTitle)) { saveSync.Settings() }
            }
            SettingsGroup(stringResource(R.string.settings_folders)) {
                GroupSubtitle(stringResource(R.string.settings_save_folder))
                SaveFolderSection(onChosenChange = {})
                GroupSubtitle(stringResource(R.string.settings_config_folder))
                ConfigFolderSection(onChanged = { configVersion += 1 })
                GroupSubtitle(stringResource(R.string.settings_bios_folder))
                BiosSection(
                    onOpenFiles = {
                        lastOpened = SettingsPage.BiosFiles
                        opened = SettingsPage.BiosFiles
                    },
                    filesModifier = Modifier.startFocus(enabled = lastOpened == SettingsPage.BiosFiles),
                )
            }
            if (onCheckUpdates != null) {
                SettingsGroup(
                    stringResource(R.string.settings_update_title),
                ) { UpdatesSection(updateState, onCheckUpdates) }
            }
            // Aligned with the rows above: further left, it would take the focus on D-pad left instead of the navigation rail.
            AppButton(
                ButtonKind.Secondary,
                onClick = { context.startActivity(Intent(context, SetupActivity::class.java)) },
                modifier = Modifier.padding(start = 16.dp + FOCUS_RING_ROOM, top = 24.dp),
            ) { Text(stringResource(R.string.settings_set_up_again)) }
            Text(
                stringResource(R.string.settings_credits),
                Modifier.padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
