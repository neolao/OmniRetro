package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.SwitchRow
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
    SwitchRow(
        label = stringResource(R.string.settings_update_switch),
        description = stringResource(R.string.settings_update_hint),
        checked = enabled,
        onCheckedChange = {
            enabled = it
            settings.checkForUpdates = it
        },
    )
    AppButton(ButtonKind.Secondary, onClick = onCheck, enabled = !checking, modifier = Modifier.padding(top = 8.dp)) {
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
        StatusLine(StatusKind.Info, stringResource(R.string.settings_update_checking))
    }
    if (state is UpdateState.UpToDate) {
        StatusLine(StatusKind.Info, stringResource(R.string.settings_update_current, state.installed.toString()))
    }
    if (state is UpdateState.Failed && state.reason == UpdateFailure.Check) {
        StatusLine(StatusKind.Error, stringResource(R.string.settings_update_failed))
        AppButton(ButtonKind.Text, onClick = onRetry) { Text(stringResource(R.string.update_retry)) }
    }
}
