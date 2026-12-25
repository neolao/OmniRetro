package dev.neolao.omniretro.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.bios.BiosLine
import dev.neolao.omniretro.bios.BiosSource
import dev.neolao.omniretro.bios.BiosStatus
import dev.neolao.omniretro.bios.isUsable
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.startFocus
import dev.neolao.omniretro.ui.systemName

/** Every BIOS file the consoles know, by console, with its status. */
@Composable
fun BiosScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bios = (context.applicationContext as OmniRetroApplication).bios
    val state by bios.state.collectAsState()
    // The player may have copied a missing file meanwhile.
    RefreshOnResume(rememberCoroutineScope()) { bios.requestRefresh() }
    BackHandler(onBack = onBack)
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.readingWidth()) {
            ScreenHeader(stringResource(R.string.settings_bios_files), onBack = onBack)
            // The files can take the focus so that a gamepad scrolls the page; asked again once they are listed.
            Column(Modifier.startFocus(key = state.lines.isEmpty()).semantics { liveRegion = LiveRegionMode.Polite }) {
                if (state.refreshing) {
                    GroupNote(stringResource(R.string.settings_bios_checking))
                }
                for ((system, lines) in state.lines.groupBy { it.entry.system }) {
                    SettingsGroup(systemName(system)) {
                        for (line in lines) {
                            BiosFile(line)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BiosFile(line: BiosLine) {
    Column(
        Modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.small)
            .semantics(mergeDescendants = true) {}
            .focusable()
            .padding(8.dp),
    ) {
        Text(line.entry.fileName)
        BiosStatusLine(line)
    }
}

@Composable
private fun BiosStatusLine(line: BiosLine) {
    val status = line.status
    if (status is BiosStatus.Found && !line.isUsable) {
        StatusLine(StatusKind.Error, stringResource(R.string.settings_bios_not_prepared))
    } else if (status is BiosStatus.Found && status.source is BiosSource.BiosFolder) {
        StatusLine(StatusKind.Success, stringResource(R.string.settings_bios_found_bios_folder))
    } else if (status is BiosStatus.Found) {
        StatusLine(StatusKind.Success, stringResource(R.string.settings_bios_found_rom_folder))
    } else if (status == BiosStatus.WrongVersion) {
        StatusLine(StatusKind.Warning, stringResource(R.string.settings_bios_wrong_version))
    } else {
        MissingBios(line)
    }
}

@Composable
private fun MissingBios(line: BiosLine) {
    if (line.entry.required) {
        StatusLine(StatusKind.Warning, stringResource(R.string.settings_bios_missing_required))
        return
    }
    Text(
        stringResource(R.string.settings_bios_missing_optional),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}
