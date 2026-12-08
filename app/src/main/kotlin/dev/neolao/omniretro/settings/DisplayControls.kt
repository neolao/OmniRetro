package dev.neolao.omniretro.settings

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality
import dev.neolao.omniretro.display.autoFilter
import dev.neolao.omniretro.display.effectiveQuality
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.ScreenKind

private const val GLES_3_0 = 0x30000

/** Whether the GPU can do the Medium and High HD shaders, which need OpenGL ES 3.0. */
fun isHdCapable(context: Context): Boolean {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    return activityManager.deviceConfigurationInfo.reqGlEsVersion >= GLES_3_0
}

/**
 * The picture filter, HD mode, aspect ratio and integer scaling of one system, shared by the settings and the pause panel.
 * A control that does not apply stays visible with its reason. [firstFocus] goes to the first choice.
 */
@Composable
fun DisplayControls(
    screen: ScreenKind,
    gameSize: GameSize,
    value: DisplaySettings,
    hdCapable: Boolean,
    onChange: (DisplaySettings) -> Unit,
    firstFocus: FocusRequester? = null,
) {
    Column {
        Text(stringResource(R.string.display_filter), style = MaterialTheme.typography.titleSmall)
        for ((index, filter) in Filter.entries.withIndex()) {
            val focus = if (index == 0 && firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier
            Choice(
                label = filterLabel(filter, screen),
                selected = value.filter == filter,
                enabled = !value.hdMode,
                onClick = { onChange(value.copy(filter = filter)) },
                modifier = focus,
            )
        }
        if (value.hdMode) {
            Reason(stringResource(R.string.display_filter_replaced))
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).toggleable(
                value = value.hdMode,
                role = Role.Switch,
                onValueChange = { onChange(value.copy(hdMode = it)) },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.display_hd_mode), Modifier.weight(1f))
            Switch(checked = value.hdMode, onCheckedChange = null)
        }
        Text(stringResource(R.string.display_hd_quality), style = MaterialTheme.typography.titleSmall)
        val shownQuality = effectiveQuality(value, hdCapable)
        for (quality in HdQuality.entries) {
            Choice(
                label = qualityLabel(quality),
                selected = shownQuality == quality,
                enabled = value.hdMode && hdCapable,
                onClick = { onChange(value.copy(hdQuality = quality)) },
            )
        }
        if (!value.hdMode) {
            Reason(stringResource(R.string.display_hd_quality_needs_hd))
        }
        if (!hdCapable) {
            Reason(stringResource(R.string.display_hd_quality_low_only))
        }
        Text(stringResource(R.string.display_aspect), style = MaterialTheme.typography.titleSmall)
        for (aspect in AspectRatio.entries) {
            Choice(
                label = aspectLabel(aspect, gameSize),
                selected = value.aspect == aspect,
                enabled = true,
                onClick = { onChange(value.copy(aspect = aspect)) },
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).toggleable(
                value = value.integerScaling,
                role = Role.Switch,
                onValueChange = { onChange(value.copy(integerScaling = it)) },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.display_integer_scaling), Modifier.weight(1f))
            Switch(checked = value.integerScaling, onCheckedChange = null)
        }
        Reason(stringResource(R.string.display_integer_scaling_hint))
    }
}

@Composable
internal fun Choice(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label, Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Reason(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun filterLabel(
    filter: Filter,
    screen: ScreenKind,
): String {
    if (filter == Filter.Auto) {
        return stringResource(R.string.display_filter_auto_resolved, stringResource(filterNameRes(autoFilter(screen))))
    }
    return stringResource(filterNameRes(filter))
}

private fun filterNameRes(filter: Filter): Int =
    when (filter) {
        Filter.Auto -> R.string.display_filter_auto
        Filter.Sharp -> R.string.display_filter_sharp
        Filter.Smooth -> R.string.display_filter_smooth
        Filter.Lcd -> R.string.display_filter_lcd
        Filter.Crt -> R.string.display_filter_crt
    }

@Composable
internal fun qualityLabel(quality: HdQuality): String =
    when (quality) {
        HdQuality.Low -> stringResource(R.string.display_hd_quality_low)
        HdQuality.Medium -> stringResource(R.string.display_hd_quality_medium)
        HdQuality.High -> stringResource(R.string.display_hd_quality_high)
    }

@Composable
internal fun aspectLabel(
    aspect: AspectRatio,
    gameSize: GameSize,
): String =
    when (aspect) {
        AspectRatio.Original -> stringResource(R.string.display_aspect_original, ratioText(gameSize))
        AspectRatio.FourThree -> stringResource(R.string.display_aspect_4_3)
        AspectRatio.SixteenNine -> stringResource(R.string.display_aspect_16_9)
        AspectRatio.Stretch -> stringResource(R.string.display_aspect_stretch)
    }

/** The reduced width:height of a game's picture, "3:2" for 240 by 160, "4:3" for the Game Gear. */
private fun ratioText(gameSize: GameSize): String {
    val divisor = gcd(gameSize.ratioWidth, gameSize.ratioHeight)
    return "${gameSize.ratioWidth / divisor}:${gameSize.ratioHeight / divisor}"
}

private tailrec fun gcd(
    a: Int,
    b: Int,
): Int = if (b == 0) a else gcd(b, a % b)
