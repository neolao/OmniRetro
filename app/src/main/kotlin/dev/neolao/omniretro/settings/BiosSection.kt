package dev.neolao.omniretro.settings

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.bios.BiosFolderState
import dev.neolao.omniretro.bios.BiosState
import dev.neolao.omniretro.bios.biosCounts
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.ListRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The BIOS folder row, shared by Settings and the setup: tap it to choose or change the folder, Remove forgets it.
 * [onChosenChange] reports whether a folder is set, each time the state changes.
 * [chooseModifier] lets the host put the focus on the row.
 */
@Composable
fun BiosFolderRow(
    onChosenChange: (Boolean) -> Unit,
    chooseModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bios = (context.applicationContext as OmniRetroApplication).bios
    val state by bios.state.collectAsState()
    val scope = rememberCoroutineScope()
    var refusal by remember { mutableStateOf<String?>(null) }
    var removed by remember { mutableStateOf(false) }

    fun choose(tree: Uri) {
        refusal = null
        removed = false
        scope.launch {
            when (withContext(Dispatchers.IO) { chooseBiosFolder(context, tree) }) {
                BiosFolderResult.Done -> bios.requestRefresh()
                BiosFolderResult.NoAccess -> refusal = context.getString(R.string.settings_rom_folder_no_access)
            }
        }
    }

    fun remove() {
        refusal = null
        scope.launch {
            withContext(Dispatchers.IO) { removeBiosFolder(context) }
            removed = true
            bios.requestRefresh()
        }
    }

    val picker =
        rememberFolderPicker { uri ->
            if (uri != null) {
                choose(uri)
            }
        }
    val folder = state.folder
    LaunchedEffect(folder) { onChosenChange(folder != BiosFolderState.None) }
    // The folder may have been disconnected while away: look again each time the screen is shown.
    RefreshOnResume(scope) { bios.requestRefresh() }

    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ListRow(
                label = folderText(folder),
                onClick = { picker.launch(FolderRole.Bios) },
                modifier = chooseModifier.weight(1f),
            )
            if (folder != BiosFolderState.None) {
                AppButton(ButtonKind.Destructive, onClick = { remove() }) {
                    Text(stringResource(R.string.settings_rom_folder_remove))
                }
            }
        }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            if (removed && folder == BiosFolderState.None) {
                GroupNote(stringResource(R.string.settings_bios_removed))
            }
            refusal?.let { GroupNote(it) }
        }
    }
}

@Composable
private fun folderText(folder: BiosFolderState): String {
    if (folder is BiosFolderState.Chosen) {
        return folder.name
    }
    if (folder == BiosFolderState.Unreachable) {
        return stringResource(R.string.settings_rom_folder_unavailable)
    }
    return stringResource(R.string.settings_bios_folder_none)
}

/** The BIOS folder row, then a row with the count of BIOS files found that opens the page listing them. */
@Composable
fun BiosSection(
    onOpenFiles: () -> Unit,
    filesModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by (context.applicationContext as OmniRetroApplication).bios.state.collectAsState()
    BiosFolderRow(onChosenChange = {})
    ListRow(
        label = stringResource(R.string.settings_bios_files),
        supporting = biosSummary(state),
        showChevron = true,
        modifier = filesModifier,
        onClick = onOpenFiles,
    )
}

@Composable
private fun biosSummary(state: BiosState): String {
    if (state.refreshing) {
        return stringResource(R.string.settings_bios_checking)
    }
    val counts = biosCounts(state.lines)
    if (counts.requiredMissing > 0) {
        return stringResource(R.string.settings_bios_summary_required_missing, counts.found, counts.requiredMissing)
    }
    return stringResource(R.string.settings_bios_summary_found, counts.found)
}
