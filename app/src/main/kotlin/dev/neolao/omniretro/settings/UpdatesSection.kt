package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.update.CheckOrigin
import dev.neolao.omniretro.update.UpdateFailure
import dev.neolao.omniretro.update.UpdateState

/** The updates option and the manual check, whose outcome shows under the button. */
@Composable
fun UpdatesSection(
    state: UpdateState,
    onCheck: () -> Unit,
) {
    val settings = Settings(LocalContext.current)
    var enabled by remember { mutableStateOf(settings.checkForUpdates) }
    val checking = state == UpdateState.Checking(CheckOrigin.Manual)
    Text(
        stringResource(R.string.settings_update_title),
        Modifier.padding(top = 16.dp),
        style = MaterialTheme.typography.titleMedium,
    )
    Row(
        Modifier.fillMaxWidth().toggleable(
            value = enabled,
            role = Role.Switch,
            onValueChange = {
                enabled = it
                settings.checkForUpdates = it
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_update_switch))
            Text(stringResource(R.string.settings_update_hint), style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = enabled, onCheckedChange = null)
    }
    OutlinedButton(onClick = onCheck, enabled = !checking, modifier = Modifier.padding(top = 8.dp)) {
        Text(stringResource(R.string.settings_update_button))
    }
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        UpdateStatus(state, checking, onCheck)
    }
}

@Composable
private fun UpdateStatus(
    state: UpdateState,
    checking: Boolean,
    onRetry: () -> Unit,
) {
    if (checking) {
        Text(stringResource(R.string.settings_update_checking))
    }
    if (state is UpdateState.UpToDate) {
        Text(stringResource(R.string.settings_update_current, state.installed.toString()))
    }
    if (state is UpdateState.Failed && state.reason == UpdateFailure.Check) {
        Text(stringResource(R.string.settings_update_failed))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.update_retry)) }
    }
}
