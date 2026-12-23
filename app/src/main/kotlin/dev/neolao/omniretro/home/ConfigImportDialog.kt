package dev.neolao.omniretro.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.share.DisplayChange
import dev.neolao.omniretro.share.DisplayField
import dev.neolao.omniretro.share.GameConfig
import dev.neolao.omniretro.share.ImportPlan
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.idleOnly
import dev.neolao.omniretro.ui.systemName

/**
 * What importing [config] will do, to confirm: the phone it was made on, the warnings when it was made for another
 * system, core or game, the changes and the options that are not applied. Cancel has the focus. While [applying],
 * Apply is busy and Cancel does nothing.
 */
@Composable
fun ConfigImportDialog(
    config: GameConfig,
    plan: ImportPlan,
    applying: Boolean,
    onApply: () -> Unit,
    onCancel: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    val cancel = idleOnly(applying, onCancel)
    AlertDialog(
        onDismissRequest = cancel,
        title = { Text(stringResource(R.string.config_import_title)) },
        text = { ConfigImportBody(config, plan) },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = cancel, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = onApply, busy = applying) {
                Text(stringResource(R.string.config_import_apply))
            }
        },
    )
    LaunchedEffect(config) { cancelFocus.requestFocus() }
}

@Composable
private fun ConfigImportBody(
    config: GameConfig,
    plan: ImportPlan,
) {
    val made = config.madeOn
    val noValue = stringResource(R.string.config_import_default)
    val noOverride = stringResource(R.string.config_import_system)
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.config_import_made_on, made.manufacturer, made.model, made.android, made.omniretro),
        )
        val alert = MaterialTheme.colorScheme.error
        plan.otherSystem?.let { Text(stringResource(R.string.config_import_made_for, systemName(it)), color = alert) }
        plan.otherCore?.let { Text(stringResource(R.string.config_import_made_for_core, it), color = alert) }
        plan.otherGame?.let { Text(stringResource(R.string.config_import_made_for, it), color = alert) }
        Text(stringResource(R.string.config_import_changes), style = MaterialTheme.typography.titleSmall)
        if (plan.changes.isEmpty() && plan.display.isEmpty()) {
            Text(stringResource(R.string.config_import_no_changes))
        }
        for (change in plan.changes) {
            val old = change.old ?: noValue
            val new = change.new ?: noValue
            Text(stringResource(R.string.config_import_change, change.label, old, new))
        }
        for (change in plan.display) {
            Text(displayLine(change, noOverride))
        }
        if (plan.skipped.isNotEmpty()) {
            Text(stringResource(R.string.config_import_not_applied, plan.skipped.joinToString(", ")))
        }
    }
}

@Composable
private fun displayLine(
    change: DisplayChange,
    noOverride: String,
): String {
    val label = stringResource(fieldLabel(change.field))
    val oldText = change.old ?: noOverride
    val newText = change.new ?: noOverride
    return stringResource(R.string.config_import_change, label, oldText, newText)
}

private fun fieldLabel(field: DisplayField): Int =
    when (field) {
        DisplayField.Filter -> R.string.display_filter
        DisplayField.HdMode -> R.string.display_hd_mode
        DisplayField.HdQuality -> R.string.display_hd_quality
        DisplayField.Aspect -> R.string.display_aspect
        DisplayField.IntegerScaling -> R.string.display_integer_scaling
        DisplayField.DsLayoutPortrait -> R.string.ds_layout_portrait_label
        DisplayField.DsLayoutLandscape -> R.string.ds_layout_landscape_label
        DisplayField.DsSwapPortrait -> R.string.ds_swap_portrait_label
        DisplayField.DsSwapLandscape -> R.string.ds_swap_landscape_label
        DisplayField.DsHybridRatio -> R.string.ds_hybrid_ratio
        DisplayField.DsGap -> R.string.ds_gap
        DisplayField.Position -> R.string.display_position
        DisplayField.SideBands -> R.string.display_side_bands
        DisplayField.SideBandWidth -> R.string.display_band_width
        DisplayField.ConsoleHeld -> R.string.console_held
        DisplayField.TiltControl -> R.string.tilt_control
        DisplayField.TiltAngle -> R.string.tilt_sensitivity
        DisplayField.Multitap -> R.string.multitap_title
    }
