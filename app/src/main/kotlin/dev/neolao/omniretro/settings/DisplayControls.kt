package dev.neolao.omniretro.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsOrientationSetting
import dev.neolao.omniretro.display.DsScreensSetting
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality
import dev.neolao.omniretro.display.MAX_BAND_PERCENT
import dev.neolao.omniretro.display.MIN_BAND_PERCENT
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.display.autoFilter
import dev.neolao.omniretro.display.effectiveQuality
import dev.neolao.omniretro.game.supportsGles3
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.MIN_TOUCH_TARGET
import dev.neolao.omniretro.ui.SliderRow
import dev.neolao.omniretro.ui.SwitchRow
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.rememberIsTelevision
import kotlin.math.roundToInt

/** Whether the GPU can do the Medium and High HD shaders, which need OpenGL ES 3.0. */
fun isHdCapable(context: Context): Boolean = supportsGles3(context)

/**
 * The picture filter, HD mode, aspect ratio, integer scaling and side bands of one system, shared by the settings and the pause panel.
 * A control that does not apply stays visible with its reason; the side bands and their width slider are left out on a television, the slider shown only while side bands are on. [firstFocus] goes to the first control that can be used.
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
        val filterUsable = !value.hdMode
        val focus = if (firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier
        val filterFocus = if (filterUsable) focus else Modifier
        val hdFocus = if (filterUsable) Modifier else focus
        ChoiceRow(
            title = stringResource(R.string.display_filter),
            values = Filter.entries,
            current = value.filter,
            labelOf = { filterLabel(it, screen) },
            onPick = { onChange(value.copy(filter = it)) },
            modifier = filterFocus,
            enabled = filterUsable,
        )
        if (value.hdMode) {
            GroupNote(stringResource(R.string.display_filter_replaced))
        }
        SwitchRow(
            label = stringResource(R.string.display_hd_mode),
            checked = value.hdMode,
            onCheckedChange = { onChange(value.copy(hdMode = it)) },
            modifier = hdFocus,
        )
        ChoiceRow(
            title = stringResource(R.string.display_hd_quality),
            values = HdQuality.entries,
            current = effectiveQuality(value, hdCapable),
            labelOf = { qualityLabel(it) },
            onPick = { onChange(value.copy(hdQuality = it)) },
            enabled = value.hdMode && hdCapable,
        )
        if (!value.hdMode) {
            GroupNote(stringResource(R.string.display_hd_quality_needs_hd))
        }
        if (!hdCapable) {
            GroupNote(stringResource(R.string.display_hd_quality_low_only))
        }
        ChoiceRow(
            title = stringResource(R.string.display_aspect),
            values = AspectRatio.entries,
            current = value.aspect,
            labelOf = { aspectLabel(it, gameSize) },
            onPick = { onChange(value.copy(aspect = it)) },
        )
        SwitchRow(
            label = stringResource(R.string.display_integer_scaling),
            description = stringResource(R.string.display_integer_scaling_hint),
            checked = value.integerScaling,
            onCheckedChange = { onChange(value.copy(integerScaling = it)) },
        )
        ChoiceRow(
            title = stringResource(R.string.display_position),
            values = PicturePosition.entries,
            current = value.picturePosition,
            labelOf = { positionLabel(it) },
            onPick = { onChange(value.copy(picturePosition = it)) },
        )
        GroupNote(stringResource(R.string.display_position_hint))
        if (!rememberIsTelevision()) {
            SwitchRow(
                label = stringResource(R.string.display_side_bands),
                description = stringResource(R.string.display_side_bands_hint),
                checked = value.sideBands,
                onCheckedChange = { onChange(value.copy(sideBands = it)) },
            )
            if (value.sideBands) {
                BandWidthSlider(
                    label = stringResource(R.string.display_band_width),
                    width = value.sideBandWidth,
                    onCommit = { onChange(value.copy(sideBandWidth = it)) },
                )
            }
        }
    }
}

/** The Nintendo DS screen layout of each orientation, with the small screen size and the gap where the layout uses them. */
@Composable
fun DsScreensControls(
    value: DsScreensSetting,
    onChange: (DsScreensSetting) -> Unit,
) {
    Column {
        DsOrientationControls(stringResource(R.string.ds_portrait_title), false, value, onChange)
        DsOrientationControls(stringResource(R.string.ds_landscape_title), true, value, onChange)
    }
}

@Composable
private fun DsOrientationControls(
    title: String,
    landscape: Boolean,
    value: DsScreensSetting,
    onChange: (DsScreensSetting) -> Unit,
) {
    val half = value.half(landscape)
    val change: (DsOrientationSetting) -> Unit = { picked ->
        if (landscape) {
            onChange(value.copy(landscape = picked))
        } else {
            onChange(value.copy(portrait = picked))
        }
    }
    GroupSubtitle(title)
    ChoiceRow(
        title = stringResource(R.string.ds_screens_title),
        values = DsLayout.entries,
        current = half.layout,
        labelOf = { dsLayoutLabel(it) },
        onPick = { change(half.copy(layout = it)) },
        valueBelow = true,
    )
    SwitchRow(
        label = stringResource(R.string.ds_swap),
        description = dsSwapHint(half.layout),
        checked = half.swap,
        onCheckedChange = { change(half.copy(swap = it)) },
    )
    if (half.layout == DsLayout.HYBRID) {
        ChoiceRow(
            title = stringResource(R.string.ds_hybrid_ratio),
            values = DsHybridRatio.entries,
            current = value.hybridRatio,
            labelOf = { dsRatioLabel(it) },
            onPick = { onChange(value.copy(hybridRatio = it)) },
            valueBelow = true,
        )
    }
    if (half.layout == DsLayout.STACKED) {
        ChoiceRow(
            title = stringResource(R.string.ds_gap),
            values = DsGap.entries,
            current = value.gap,
            labelOf = { dsGapLabel(it) },
            onPick = { onChange(value.copy(gap = it)) },
            valueBelow = true,
        )
    }
}

@Composable
internal fun dsLayoutLabel(layout: DsLayout): String =
    when (layout) {
        DsLayout.STACKED -> stringResource(R.string.ds_layout_stacked)
        DsLayout.SIDE_BY_SIDE -> stringResource(R.string.ds_layout_side_by_side)
        DsLayout.HYBRID -> stringResource(R.string.ds_layout_hybrid)
        DsLayout.ONE_SCREEN -> stringResource(R.string.ds_layout_one_screen)
    }

/** What the swap does to [layout] when it is not the plain trade of places; null otherwise. */
@Composable
internal fun dsSwapHint(layout: DsLayout): String? {
    if (layout == DsLayout.HYBRID) {
        return stringResource(R.string.ds_swap_hybrid_hint)
    }
    return null
}

@Composable
internal fun dsRatioLabel(ratio: DsHybridRatio): String =
    when (ratio) {
        DsHybridRatio.HALF -> stringResource(R.string.ds_ratio_half)
        DsHybridRatio.THIRD -> stringResource(R.string.ds_ratio_third)
    }

@Composable
internal fun dsGapLabel(gap: DsGap): String =
    when (gap) {
        DsGap.NONE -> stringResource(R.string.ds_gap_none)
        DsGap.SMALL -> stringResource(R.string.ds_gap_small)
        DsGap.MEDIUM -> stringResource(R.string.ds_gap_medium)
        DsGap.LARGE -> stringResource(R.string.ds_gap_large)
    }

@Composable
internal fun Choice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.small)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = MIN_TOUCH_TARGET)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
            Text(label)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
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

@Composable
internal fun positionLabel(position: PicturePosition): String =
    when (position) {
        PicturePosition.Centred -> stringResource(R.string.display_position_centred)
        PicturePosition.Top -> stringResource(R.string.display_position_top)
        PicturePosition.Bottom -> stringResource(R.string.display_position_bottom)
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

/** The slider of a side band's width; [onCommit] gets the width once when a drag ends, or at once for a tap or a D-pad step. */
@Composable
internal fun BandWidthSlider(
    label: String,
    width: Int,
    onCommit: (Int) -> Unit,
) {
    var draggedWidth by remember { mutableStateOf<Int?>(null) }
    val shown = draggedWidth ?: width
    SliderRow(
        label = label,
        value = shown.toFloat(),
        range = MIN_BAND_PERCENT.toFloat()..MAX_BAND_PERCENT.toFloat(),
        enabled = true,
        valueText = stringResource(R.string.percent_value, shown),
        steps = MAX_BAND_PERCENT - MIN_BAND_PERCENT - 1,
        onDragEnd = {
            draggedWidth?.let(onCommit)
            draggedWidth = null
        },
    ) { picked, dragged ->
        if (dragged) {
            draggedWidth = picked.roundToInt()
        } else {
            onCommit(picked.roundToInt())
        }
    }
}
