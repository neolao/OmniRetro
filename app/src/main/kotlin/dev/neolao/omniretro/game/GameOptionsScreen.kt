package dev.neolao.omniretro.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOrientationOverride
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.OptionRow
import dev.neolao.omniretro.options.OptionSource
import dev.neolao.omniretro.options.OverrideChoice
import dev.neolao.omniretro.options.TILT_ANGLES
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.options.TiltSetting
import dev.neolao.omniretro.options.gameChoices
import dev.neolao.omniretro.options.needsRestart
import dev.neolao.omniretro.options.overrideChoices
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.settings.BandWidthSlider
import dev.neolao.omniretro.settings.Choice
import dev.neolao.omniretro.settings.ChoiceDialog
import dev.neolao.omniretro.settings.aspectLabel
import dev.neolao.omniretro.settings.dsGapLabel
import dev.neolao.omniretro.settings.dsLayoutLabel
import dev.neolao.omniretro.settings.dsRatioLabel
import dev.neolao.omniretro.settings.filterLabel
import dev.neolao.omniretro.settings.positionLabel
import dev.neolao.omniretro.settings.valueChoiceText
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.startFocus

/**
 * What the game options screen shows and does for the played game: its option [rows], its own display fields over the
 * [systemDisplay]; [saved] is false when the changes cannot be kept because the config folder cannot be reached. A null value to a callback takes the override back.
 */
class GameOptionsActions(
    val rows: List<OptionRow>,
    val display: DisplayOverrides,
    val saved: Boolean,
    val systemDisplay: DisplaySettings,
    val screen: ScreenKind,
    val gameSize: GameSize,
    val hasDsScreens: Boolean,
    val hasConsoleHeld: Boolean,
    /** What the tilt can drive in this game; empty when the phone cannot sense it. */
    val tiltControls: List<TiltControl>,
    val tilt: TiltSetting,
    /** The adapters for players 3 and 4 this console offers; empty when it needs none. */
    val multitaps: List<Multitap>,
    val multitap: Multitap,
    val gamepadPresent: Boolean,
    val onOption: (CoreOption, String?) -> Unit,
    val onDisplay: (DisplayOverrides) -> Unit,
    val onTilt: (TiltSetting) -> Unit,
    val onMultitap: (Multitap) -> Unit,
    /** A television has no side bands to set: they belong to the touch controls. */
    val television: Boolean,
)

private enum class DisplayField(
    val landscape: Boolean = false,
) {
    Filter,
    Hd,
    Aspect,
    Integer,
    Position,
    PortraitLayout,
    PortraitSwap,
    LandscapeLayout(landscape = true),
    LandscapeSwap(landscape = true),
    HybridRatio,
    Gap,
    Bands,
    BandWidth,
}

private val DS_FIELDS =
    setOf(
        DisplayField.PortraitLayout,
        DisplayField.PortraitSwap,
        DisplayField.LandscapeLayout,
        DisplayField.LandscapeSwap,
        DisplayField.HybridRatio,
        DisplayField.Gap,
    )

private val BAND_FIELDS = setOf(DisplayField.Bands, DisplayField.BandWidth)

/** Whether a DS row is worth showing: the small screen size and the gap only when a layout in force uses them. */
private fun isShown(
    field: DisplayField,
    actions: GameOptionsActions,
): Boolean {
    if (field !in DS_FIELDS) {
        return true
    }
    if (!actions.hasDsScreens) {
        return false
    }
    val layouts = actions.display.ds.over(actions.systemDisplay.dsScreens)
    val used = listOf(layouts.portrait.layout, layouts.landscape.layout)
    if (field == DisplayField.HybridRatio) {
        return DsLayout.HYBRID in used
    }
    if (field == DisplayField.Gap) {
        return DsLayout.STACKED in used
    }
    return true
}

/** Whether a row can be opened: the band width needs the side bands on for this game. */
private fun isEnabled(
    field: DisplayField,
    actions: GameOptionsActions,
): Boolean {
    if (field != DisplayField.BandWidth) {
        return true
    }
    return actions.display.over(actions.systemDisplay).sideBands
}

/** The options of this game only; [onReset] opens the reset confirmation and [onBack] leaves the screen. */
@Composable
fun GameOptionsScreen(
    actions: GameOptionsActions,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var restartNeeded by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<OptionRow?>(null) }
    var editingField by remember { mutableStateOf<DisplayField?>(null) }
    var editingHeld by remember { mutableStateOf(false) }
    var editingMultitap by remember { mutableStateOf(false) }
    var editingTilt by remember { mutableStateOf<TiltField?>(null) }
    val television = actions.television
    PausePage(stringResource(R.string.pause_game_options), onBack, contentModifier = Modifier.startFocus()) {
        if (actions.rows.isEmpty()) {
            GroupNote(stringResource(R.string.core_options_empty), Modifier.padding(4.dp))
        }
        for (row in actions.rows) {
            ListRow(
                row.option.label,
                onClick = { editing = row },
                supporting = stringResource(R.string.core_option_row, row.value, sourceText(row.source)),
            )
        }
        if (!actions.saved) {
            Text(
                stringResource(R.string.config_unreachable_options),
                Modifier.padding(8.dp),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (restartNeeded) {
            Text(
                stringResource(R.string.core_option_restart_needed),
                Modifier.padding(8.dp),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (actions.hasConsoleHeld) {
            ListRow(
                stringResource(R.string.console_held),
                onClick = { editingHeld = true },
                supporting = heldLabel(actions.display.consoleHeld),
            )
        }
        if (actions.tiltControls.isNotEmpty()) {
            TiltRows(actions, onEdit = { editingTilt = it })
        }
        if (actions.multitaps.isNotEmpty()) {
            MultitapRow(actions, onEdit = { editingMultitap = true })
        }
        GroupSubtitle(stringResource(R.string.game_options_display))
        for (field in DisplayField.entries) {
            if (!isShown(field, actions) || (television && field in BAND_FIELDS)) {
                continue
            }
            ListRow(
                fieldTitle(field),
                onClick = { editingField = field },
                supporting = fieldValueText(field, actions),
                enabled = isEnabled(field, actions),
            )
        }
        AppButton(ButtonKind.Secondary, onReset, Modifier.padding(top = 12.dp)) {
            Text(stringResource(R.string.game_options_reset))
        }
    }
    editing?.let { row ->
        OptionDialog(
            row,
            onPick = { value ->
                actions.onOption(row.option, value)
                restartNeeded = restartNeeded || row.option.needsRestart
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
    if (editingHeld) {
        HeldDialog(actions, onDone = { editingHeld = false })
    }
    if (editingMultitap) {
        MultitapDialog(actions, onDone = { editingMultitap = false })
    }
    editingTilt?.let { field ->
        TiltDialog(field, actions, onDone = { editingTilt = null })
    }
    editingField?.let { field ->
        FieldDialog(
            field,
            actions,
            onDone = { editingField = null },
        )
    }
}

@Composable
private fun MultitapRow(
    actions: GameOptionsActions,
    onEdit: () -> Unit,
) {
    var text = multitapLabel(actions.multitap)
    if (actions.multitap != Multitap.NONE) {
        text += "\n" + stringResource(R.string.multitap_hint)
    }
    ListRow(stringResource(R.string.multitap_title), onClick = onEdit, supporting = text)
}

@Composable
private fun MultitapDialog(
    actions: GameOptionsActions,
    onDone: () -> Unit,
) {
    ChoiceDialog(
        title = stringResource(R.string.multitap_title),
        labels = actions.multitaps.map { multitapLabel(it) },
        selected = actions.multitaps.indexOf(actions.multitap),
        onPick = {
            actions.onMultitap(actions.multitaps[it])
            onDone()
        },
        onDismiss = onDone,
    )
}

@Composable
private fun multitapLabel(multitap: Multitap): String =
    when (multitap) {
        Multitap.NONE -> stringResource(R.string.multitap_none)
        Multitap.MULTITAP -> stringResource(R.string.multitap_on)
        Multitap.TEAM_PLAYER -> stringResource(R.string.multitap_team_player)
        Multitap.FOUR_WAY_PLAY -> stringResource(R.string.multitap_four_way_play)
    }

private enum class TiltField { Control, Angle }

@Composable
private fun TiltRows(
    actions: GameOptionsActions,
    onEdit: (TiltField) -> Unit,
) {
    var controlText = tiltControlLabel(actions.tilt.control)
    if (actions.gamepadPresent) {
        controlText += "\n" + stringResource(R.string.tilt_touch_only)
    }
    ListRow(
        stringResource(R.string.tilt_control),
        onClick = { onEdit(TiltField.Control) },
        supporting = controlText,
    )
    if (actions.tilt.control != TiltControl.OFF) {
        ListRow(
            stringResource(R.string.tilt_sensitivity),
            onClick = { onEdit(TiltField.Angle) },
            supporting = stringResource(R.string.tilt_degrees, actions.tilt.angle),
        )
    }
}

@Composable
private fun tiltControlLabel(control: TiltControl): String =
    when (control) {
        TiltControl.OFF -> stringResource(R.string.display_off)
        TiltControl.DPAD -> stringResource(R.string.touch_dpad)
        TiltControl.LEFT_STICK -> stringResource(R.string.touch_left_stick)
    }

@Composable
private fun TiltDialog(
    field: TiltField,
    actions: GameOptionsActions,
    onDone: () -> Unit,
) {
    if (field == TiltField.Control) {
        ChoiceDialog(
            title = stringResource(R.string.tilt_control),
            labels = actions.tiltControls.map { tiltControlLabel(it) },
            selected = actions.tiltControls.indexOf(actions.tilt.control),
            onPick = {
                actions.onTilt(actions.tilt.copy(control = actions.tiltControls[it]))
                onDone()
            },
            onDismiss = onDone,
        )
        return
    }
    ChoiceDialog(
        title = stringResource(R.string.tilt_sensitivity),
        labels = TILT_ANGLES.map { stringResource(R.string.tilt_degrees, it) },
        selected = TILT_ANGLES.indexOf(actions.tilt.angle),
        onPick = {
            actions.onTilt(actions.tilt.copy(angle = TILT_ANGLES[it]))
            onDone()
        },
        onDismiss = onDone,
    )
}

@Composable
private fun heldLabel(held: ConsoleHeld): String =
    when (held) {
        ConsoleHeld.HORIZONTALLY -> stringResource(R.string.console_held_horizontally)
        ConsoleHeld.VERTICALLY -> stringResource(R.string.console_held_vertically)
    }

@Composable
private fun HeldDialog(
    actions: GameOptionsActions,
    onDone: () -> Unit,
) {
    ChoiceDialog(
        title = stringResource(R.string.console_held),
        labels = ConsoleHeld.entries.map { heldLabel(it) },
        selected = ConsoleHeld.entries.indexOf(actions.display.consoleHeld),
        onPick = {
            actions.onDisplay(actions.display.copy(consoleHeld = ConsoleHeld.entries[it]))
            onDone()
        },
        onDismiss = onDone,
    )
}

@Composable
private fun sourceText(source: OptionSource): String {
    if (source == OptionSource.Game) {
        return stringResource(R.string.core_option_this_game)
    }
    return stringResource(R.string.core_option_system)
}

@Composable
private fun OptionDialog(
    row: OptionRow,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val choices = gameChoices(row.option)
    val inForce = if (row.source == OptionSource.Game) row.value else null
    ChoiceDialog(
        title = row.option.label,
        labels = choices.map { valueChoiceText(it) },
        selected = choices.indexOfFirst { it.value == inForce },
        onPick = { onPick(choices[it].value) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun fieldTitle(field: DisplayField): String =
    when (field) {
        DisplayField.Filter -> stringResource(R.string.display_filter)
        DisplayField.Hd -> stringResource(R.string.display_hd_mode)
        DisplayField.Aspect -> stringResource(R.string.display_aspect)
        DisplayField.Integer -> stringResource(R.string.display_integer_scaling)
        DisplayField.Position -> stringResource(R.string.display_position)
        DisplayField.PortraitLayout -> stringResource(R.string.ds_layout_portrait_label)
        DisplayField.LandscapeLayout -> stringResource(R.string.ds_layout_landscape_label)
        DisplayField.PortraitSwap -> stringResource(R.string.ds_swap_portrait_label)
        DisplayField.LandscapeSwap -> stringResource(R.string.ds_swap_landscape_label)
        DisplayField.HybridRatio -> stringResource(R.string.ds_hybrid_ratio)
        DisplayField.Gap -> stringResource(R.string.ds_gap)
        DisplayField.Bands -> stringResource(R.string.display_side_bands)
        DisplayField.BandWidth -> stringResource(R.string.display_band_width)
    }

@Composable
private fun onOff(value: Boolean): String {
    if (value) {
        return stringResource(R.string.display_on)
    }
    return stringResource(R.string.display_off)
}

/** The text of the value of one field: the game's own, or "System (value)" when it follows the system. */
@Composable
private fun fieldValueText(
    field: DisplayField,
    actions: GameOptionsActions,
): String {
    val system = actions.systemDisplay
    val own = actions.display
    return when (field) {
        DisplayField.Filter -> {
            val filter = own.filter
            if (filter == null) {
                stringResource(R.string.display_override_system, filterLabel(system.filter, actions.screen))
            } else {
                filterLabel(filter, actions.screen)
            }
        }
        DisplayField.Hd -> {
            val hd = own.hdMode
            if (hd == null) {
                stringResource(R.string.display_override_system, onOff(system.hdMode))
            } else {
                onOff(hd)
            }
        }
        DisplayField.Aspect -> {
            val aspect = own.aspect
            if (aspect == null) {
                stringResource(R.string.display_override_system, aspectLabel(system.aspect, actions.gameSize))
            } else {
                aspectLabel(aspect, actions.gameSize)
            }
        }
        DisplayField.Integer -> {
            val integer = own.integerScaling
            if (integer == null) {
                stringResource(R.string.display_override_system, onOff(system.integerScaling))
            } else {
                onOff(integer)
            }
        }
        DisplayField.Position -> {
            val position = own.picturePosition
            if (position == null) {
                stringResource(R.string.display_override_system, positionLabel(system.picturePosition))
            } else {
                positionLabel(position)
            }
        }
        DisplayField.PortraitLayout, DisplayField.LandscapeLayout -> {
            val layout = own.ds.half(field.landscape).layout
            if (layout == null) {
                stringResource(
                    R.string.display_override_system,
                    dsLayoutLabel(system.dsScreens.half(field.landscape).layout),
                )
            } else {
                dsLayoutLabel(layout)
            }
        }
        DisplayField.PortraitSwap, DisplayField.LandscapeSwap -> {
            val swap = own.ds.half(field.landscape).swap
            if (swap == null) {
                stringResource(R.string.display_override_system, onOff(system.dsScreens.half(field.landscape).swap))
            } else {
                onOff(swap)
            }
        }
        DisplayField.HybridRatio -> {
            val ratio = own.ds.hybridRatio
            if (ratio == null) {
                stringResource(R.string.display_override_system, dsRatioLabel(system.dsScreens.hybridRatio))
            } else {
                dsRatioLabel(ratio)
            }
        }
        DisplayField.Gap -> {
            val gap = own.ds.gap
            if (gap == null) {
                stringResource(R.string.display_override_system, dsGapLabel(system.dsScreens.gap))
            } else {
                dsGapLabel(gap)
            }
        }
        DisplayField.Bands -> {
            val bands = own.sideBands
            if (bands == null) {
                stringResource(R.string.display_override_system, onOff(system.sideBands))
            } else {
                onOff(bands)
            }
        }
        DisplayField.BandWidth -> bandWidthText(actions)
    }
}

@Composable
private fun bandWidthText(actions: GameOptionsActions): String {
    if (!isEnabled(DisplayField.BandWidth, actions)) {
        return stringResource(R.string.display_band_width_needs_bands)
    }
    val width = actions.display.sideBandWidth
    if (width == null) {
        val system = stringResource(R.string.percent_value, actions.systemDisplay.sideBandWidth)
        return stringResource(R.string.display_override_system, system)
    }
    return stringResource(R.string.percent_value, width)
}

@Composable
private fun FieldDialog(
    field: DisplayField,
    actions: GameOptionsActions,
    onDone: () -> Unit,
) {
    val own = actions.display
    val system = actions.systemDisplay
    when (field) {
        DisplayField.Filter ->
            FieldChoices(
                field,
                overrideChoices(Filter.entries, own.filter),
                text = { filterLabel(it, actions.screen) },
                systemText = { filterLabel(system.filter, actions.screen) },
                onPick = { actions.onDisplay(own.copy(filter = it)) },
                onDone = onDone,
            )
        DisplayField.Hd ->
            FieldChoices(
                field,
                overrideChoices(listOf(true, false), own.hdMode),
                text = { onOff(it) },
                systemText = { onOff(system.hdMode) },
                onPick = { actions.onDisplay(own.copy(hdMode = it)) },
                onDone = onDone,
            )
        DisplayField.Aspect ->
            FieldChoices(
                field,
                overrideChoices(AspectRatio.entries, own.aspect),
                text = { aspectLabel(it, actions.gameSize) },
                systemText = { aspectLabel(system.aspect, actions.gameSize) },
                onPick = { actions.onDisplay(own.copy(aspect = it)) },
                onDone = onDone,
            )
        DisplayField.Integer ->
            FieldChoices(
                field,
                overrideChoices(listOf(true, false), own.integerScaling),
                text = { onOff(it) },
                systemText = { onOff(system.integerScaling) },
                onPick = { actions.onDisplay(own.copy(integerScaling = it)) },
                onDone = onDone,
            )
        DisplayField.Position ->
            FieldChoices(
                field,
                overrideChoices(PicturePosition.entries, own.picturePosition),
                text = { positionLabel(it) },
                systemText = { positionLabel(system.picturePosition) },
                onPick = { actions.onDisplay(own.copy(picturePosition = it)) },
                onDone = onDone,
            )
        DisplayField.PortraitLayout, DisplayField.LandscapeLayout ->
            FieldChoices(
                field,
                overrideChoices(DsLayout.entries, own.ds.half(field.landscape).layout),
                text = { dsLayoutLabel(it) },
                systemText = { dsLayoutLabel(system.dsScreens.half(field.landscape).layout) },
                onPick = { picked -> actions.onDisplay(own.withDsHalf(field.landscape) { it.copy(layout = picked) }) },
                onDone = onDone,
            )
        DisplayField.PortraitSwap, DisplayField.LandscapeSwap ->
            FieldChoices(
                field,
                overrideChoices(listOf(true, false), own.ds.half(field.landscape).swap),
                text = { onOff(it) },
                systemText = { onOff(system.dsScreens.half(field.landscape).swap) },
                onPick = { picked -> actions.onDisplay(own.withDsHalf(field.landscape) { it.copy(swap = picked) }) },
                onDone = onDone,
            )
        DisplayField.HybridRatio ->
            FieldChoices(
                field,
                overrideChoices(DsHybridRatio.entries, own.ds.hybridRatio),
                text = { dsRatioLabel(it) },
                systemText = { dsRatioLabel(system.dsScreens.hybridRatio) },
                onPick = { actions.onDisplay(own.copy(ds = own.ds.copy(hybridRatio = it))) },
                onDone = onDone,
            )
        DisplayField.Gap ->
            FieldChoices(
                field,
                overrideChoices(DsGap.entries, own.ds.gap),
                text = { dsGapLabel(it) },
                systemText = { dsGapLabel(system.dsScreens.gap) },
                onPick = { actions.onDisplay(own.copy(ds = own.ds.copy(gap = it))) },
                onDone = onDone,
            )
        DisplayField.Bands ->
            FieldChoices(
                field,
                overrideChoices(listOf(true, false), own.sideBands),
                text = { onOff(it) },
                systemText = { onOff(system.sideBands) },
                onPick = { actions.onDisplay(own.copy(sideBands = it)) },
                onDone = onDone,
            )
        DisplayField.BandWidth -> BandWidthDialog(actions, onDone)
    }
}

/** "System" or a width set with the slider, kept by OK; [onDone] closes the dialog, also on Cancel or dismiss. */
@Composable
private fun BandWidthDialog(
    actions: GameOptionsActions,
    onDone: () -> Unit,
) {
    val systemWidth = actions.systemDisplay.sideBandWidth
    var width by remember { mutableStateOf(actions.display.sideBandWidth) }
    val shown = width ?: systemWidth
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(fieldTitle(DisplayField.BandWidth)) },
        text = {
            Column {
                Choice(
                    label =
                        stringResource(
                            R.string.display_override_system,
                            stringResource(R.string.percent_value, systemWidth),
                        ),
                    selected = width == null,
                    onClick = { width = null },
                )
                BandWidthSlider(
                    label = stringResource(R.string.display_band_width_custom),
                    width = shown,
                    onCommit = { width = it },
                )
            }
        },
        confirmButton = {
            AppButton(
                ButtonKind.Text,
                onClick = {
                    actions.onDisplay(actions.display.copy(sideBandWidth = width))
                    onDone()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDone) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}

private fun DisplayOverrides.withDsHalf(
    landscape: Boolean,
    change: (DsOrientationOverride) -> DsOrientationOverride,
): DisplayOverrides = copy(ds = ds.withHalf(landscape, change(ds.half(landscape))))

@Composable
private fun <T> FieldChoices(
    field: DisplayField,
    choices: List<OverrideChoice<T>>,
    text: @Composable (T) -> String,
    systemText: @Composable () -> String,
    onPick: (T?) -> Unit,
    onDone: () -> Unit,
) {
    val labels =
        choices.map { choice ->
            val value = choice.value
            if (value == null) {
                stringResource(R.string.display_override_system, systemText())
            } else {
                text(value)
            }
        }
    ChoiceDialog(
        title = fieldTitle(field),
        labels = labels,
        selected = choices.indexOfFirst { it.selected },
        onPick = {
            onPick(choices[it].value)
            onDone()
        },
        onDismiss = onDone,
    )
}
