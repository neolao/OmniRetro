package dev.neolao.omniretro.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.bios.BiosFolderState
import dev.neolao.omniretro.bios.BiosLine
import dev.neolao.omniretro.bios.BiosSource
import dev.neolao.omniretro.bios.BiosStatus
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.systemName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The value of DocumentsContract.EXTRA_PROMPT (API 26), ignored by the picker of older versions.
private const val EXTRA_PROMPT = "android.provider.extra.PROMPT"

/** The system folder picker, told it is for the BIOS folder. */
private class PickBiosFolder(
    private val prompt: String,
) : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(
        context: Context,
        input: Uri?,
    ): Intent = super.createIntent(context, input).putExtra(EXTRA_PROMPT, prompt)
}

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

    val prompt = stringResource(R.string.settings_bios_picker_prompt)
    val picker =
        rememberLauncherForActivityResult(remember(prompt) { PickBiosFolder(prompt) }) { uri ->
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
                onClick = { picker.launch(null) },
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

/** The BIOS folder row and, for each system, the status of its BIOS files. */
@Composable
fun BiosSection() {
    val context = LocalContext.current
    val state by (context.applicationContext as OmniRetroApplication).bios.state.collectAsState()
    BiosFolderRow(onChosenChange = {})
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (state.refreshing) {
            GroupNote(stringResource(R.string.settings_bios_checking))
        }
        for ((system, lines) in state.lines.groupBy { it.entry.system }) {
            GroupSubtitle(systemName(system))
            for (line in lines) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(line.entry.fileName)
                    BiosStatusLine(line)
                }
            }
        }
    }
}

@Composable
private fun BiosStatusLine(line: BiosLine) {
    val status = line.status
    if (status is BiosStatus.Found && line.copyFailed) {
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
