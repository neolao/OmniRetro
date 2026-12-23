package dev.neolao.omniretro.game

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.touch.Circle
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Point
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.Shape
import dev.neolao.omniretro.touch.StickHolds
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.applyTo
import dev.neolao.omniretro.touch.buttonLabel
import dev.neolao.omniretro.touch.comboButtonsOf
import dev.neolao.omniretro.touch.controlAt
import dev.neolao.omniretro.touch.isCombo
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.SliderRow
import dev.neolao.omniretro.ui.focusRing
import java.text.NumberFormat
import java.util.Locale

private const val OUTLINE_WIDTH_DP = 1.5f
private const val SELECTED_WIDTH_DP = 3f
private const val DASH_DP = 6f
private val TOOLBAR_MAX_WIDTH = 380.dp

/**
 * What the touch editor starts from: the [defaultPlacement] of the screen, the [entry] layout being played with,
 * the [area] controls stay in and the current [opacity]; [vibrate] ticks when a drag snaps. [profileId] is the profile the editor opened on; [onSave]
 * gets it back with the orientation the editor was opened in, what to do with the stored layout and the opacity the
 * player kept, so a profile changed meanwhile is never written by mistake.
 */
class TouchEditSetup(
    val defaultPlacement: TouchPlacement,
    val entry: CustomLayout,
    val profileId: Int,
    val area: Rect,
    val opacity: Float,
    val actions: List<TouchAction>,
    val vibrate: Boolean,
    val system: String,
    val onSave: (Int, Boolean, LayoutChange, Float) -> Unit,
) {
    fun newEditor(): TouchEditor =
        TouchEditor(
            defaultPlacement = defaultPlacement,
            area = area,
            entry = entry,
            entryOpacity = opacity,
        )
}

/**
 * The controls over the frozen picture with a toolbar; touches here edit and never reach the game. A drag that
 * snaps ticks when [vibrate].
 */
@Composable
fun TouchEditScreen(
    editor: TouchEditor,
    system: String,
    actions: List<TouchAction>,
    vibrate: Boolean,
    onChange: (TouchEditor) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val placement = editor.layout.applyTo(editor.defaultPlacement, editor.area)
    val latestPlacement by rememberUpdatedState(placement)
    // The editor last sent or received: a move and the finger-up can come before the next recomposition.
    val latest = remember { Latest(editor) }
    latest.editor = editor
    val push: (TouchEditor) -> Unit = { next ->
        latest.editor = next
        onChange(next)
    }
    val density = LocalDensity.current.density
    val slop = LocalViewConfiguration.current.touchSlop
    val view = LocalView.current
    val idle = remember { mutableStateOf(emptySet<PadButton>()) }
    val noSticks = remember { mutableStateOf<StickHolds>(emptyMap()) }
    Box(Modifier.fillMaxSize()) {
        ControlsCanvas(placement, system, idle, noSticks, editor.opacity)
        val outline = MaterialTheme.colorScheme.onSurface
        val selected = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxSize()) { drawOutlines(placement, editor, outline, selected) }
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val target = controlAt(latestPlacement, Point(down.position.x / density, down.position.y / density))
                    val start = target?.let { latestPlacement.controls[it]?.center }
                    var travelled = Offset.Zero
                    var dragging = false
                    drag(down.id) { change ->
                        travelled += change.positionChange()
                        if (travelled.getDistance() > slop) {
                            dragging = true
                        }
                        if (dragging && target != null && start != null) {
                            val raw = Point(start.x + travelled.x / density, start.y + travelled.y / density)
                            val next = latest.editor.dragTo(target, raw)
                            if (next.snapEngaged && vibrate) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                            push(next)
                        }
                        change.consume()
                    }
                    if (dragging && target != null && start != null) {
                        push(latest.editor.endDrag())
                    }
                    if (!dragging) {
                        push(latest.editor.select(target))
                    }
                }
            },
        )
        Toolbar(
            editor,
            system,
            push,
            { latest.editor },
            actions,
            onCancel,
            onDone,
            Modifier.align(Alignment.TopCenter),
        ) { bounds ->
            val rect =
                Rect(bounds.left / density, bounds.top / density, bounds.right / density, bounds.bottom / density)
            if (rect != latest.editor.panel) {
                push(latest.editor.withPanel(rect))
            }
        }
    }
}

private class Latest(
    var editor: TouchEditor,
)

private fun DrawScope.drawOutlines(
    placement: TouchPlacement,
    editor: TouchEditor,
    outline: Color,
    selected: Color,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH_DP * density, DASH_DP * density))
    for ((control, shape) in placement.controls) {
        var color = outline
        var width = OUTLINE_WIDTH_DP
        if (control == editor.selected) {
            color = selected
            width = SELECTED_WIDTH_DP
        }
        drawOutline(shape, color, Stroke(width * density))
    }
    drawGuides(editor, selected)
    placement.abSpot?.let { drawOutline(it, outline, Stroke(OUTLINE_WIDTH_DP * density, pathEffect = dash)) }
}

private fun DrawScope.drawGuides(
    editor: TouchEditor,
    color: Color,
) {
    val area = editor.area
    val stroke = Stroke(OUTLINE_WIDTH_DP * density)
    editor.guides.x?.let {
        drawLine(
            color,
            Offset(it * density, area.top * density),
            Offset(it * density, area.bottom * density),
            stroke.width,
        )
    }
    editor.guides.y?.let {
        drawLine(
            color,
            Offset(area.left * density, it * density),
            Offset(area.right * density, it * density),
            stroke.width,
        )
    }
}

private fun DrawScope.drawOutline(
    shape: Shape,
    color: Color,
    style: Stroke,
) {
    if (shape is Circle) {
        drawCircle(
            color,
            shape.radius * density,
            Offset(shape.center.x * density, shape.center.y * density),
            style = style,
        )
        return
    }
    val bounds = shape.bounds
    drawRect(
        color,
        Offset(bounds.left * density, bounds.top * density),
        Size(bounds.width * density, bounds.height * density),
        style = style,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(
    editor: TouchEditor,
    system: String,
    onChange: (TouchEditor) -> Unit,
    current: () -> TouchEditor,
    actions: List<TouchAction>,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
    onPlaced: (androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val done = remember { FocusRequester() }
    LaunchedEffect(Unit) { done.requestFocus() }
    val selected = editor.selected
    var magnetLabel = R.string.touch_edit_magnet_off
    if (editor.magnet) {
        magnetLabel = R.string.touch_edit_magnet_on
    }
    var name = stringResource(R.string.touch_edit_select)
    if (selected != null) {
        name = descriptionText(selected, system)
    }
    var nudges = emptyList<CustomAccessibilityAction>()
    if (selected != null) {
        nudges = nudgeActions(current, onChange)
    }
    Column(
        modifier
            .widthIn(max = TOOLBAR_MAX_WIDTH)
            .fillMaxWidth()
            .blocksTouchesBelow()
            .onGloballyPositioned { onPlaced(it.boundsInParent()) }
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                Modifier.weight(1f).semantics {
                    liveRegion = LiveRegionMode.Polite
                    customActions = nudges
                },
                style = MaterialTheme.typography.titleSmall,
            )
            AppButton(ButtonKind.Text, { onChange(editor.toggleMagnet()) }) { Text(stringResource(magnetLabel)) }
        }
        SelectionRow(editor, onChange, current)
        SliderRow(
            stringResource(R.string.touch_edit_size),
            editor.selectedRelativeSize,
            editor.sliderRange,
            enabled = selected != null,
            valueText = percentText(editor.selectedRelativeSize, Locale.getDefault()),
        ) { value, dragged -> onChange(editor.resizeRelative(value, dragged)) }
        SliderRow(
            stringResource(R.string.touch_edit_opacity),
            editor.opacity,
            MIN_TOUCH_OPACITY..MAX_TOUCH_OPACITY,
            enabled = true,
            valueText = percentText(editor.opacity, Locale.getDefault()),
        ) { value, _ -> onChange(editor.withOpacity(value)) }
        ButtonsRow(editor, system, actions, onChange)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppButton(ButtonKind.Secondary, { onChange(editor.reset()) }) {
                Text(stringResource(R.string.touch_edit_reset))
            }
            AppButton(ButtonKind.Secondary, onCancel) { Text(stringResource(R.string.settings_cancel)) }
            AppButton(ButtonKind.Primary, onDone, Modifier.focusRequester(done)) {
                Text(stringResource(R.string.touch_edit_done))
            }
        }
    }
}

/** The four ways a TalkBack player moves the selected control; one that cannot move it further reports failure. */
@Composable
private fun nudgeActions(
    current: () -> TouchEditor,
    onChange: (TouchEditor) -> Unit,
): List<CustomAccessibilityAction> {
    val moves =
        listOf(
            R.string.touch_edit_move_left to Offset(-NUDGE_DP, 0f),
            R.string.touch_edit_move_right to Offset(NUDGE_DP, 0f),
            R.string.touch_edit_move_up to Offset(0f, -NUDGE_DP),
            R.string.touch_edit_move_down to Offset(0f, NUDGE_DP),
        )
    return moves.map { (label, delta) ->
        CustomAccessibilityAction(stringResource(label)) {
            val before = current()
            val after = before.nudge(delta.x, delta.y)
            onChange(after)
            after.layout != before.layout
        }
    }
}

/** Previous and next control, and for a gamepad or a remote the Move button that makes the arrows move the control. */
@Composable
private fun SelectionRow(
    editor: TouchEditor,
    onChange: (TouchEditor) -> Unit,
    current: () -> TouchEditor,
) {
    var moving by remember { mutableStateOf(false) }
    LaunchedEffect(editor.selected) {
        if (editor.selected == null) {
            moving = false
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ onChange(current().selectNext(-1)) }, Modifier.focusRing(CircleShape)) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.touch_edit_previous))
        }
        IconButton({ onChange(current().selectNext(1)) }, Modifier.focusRing(CircleShape)) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.touch_edit_next))
        }
        if (LocalInputModeManager.current.inputMode == InputMode.Keyboard) {
            var label = R.string.touch_edit_move
            if (moving) {
                label = R.string.touch_edit_stop
            }
            AppButton(
                ButtonKind.Secondary,
                {
                    if (!moving && current().selected == null) {
                        onChange(current().selectNext(1))
                    }
                    moving = !moving
                },
                // A touch takes the focus away: the arrows must not still move the control when it comes back.
                Modifier
                    .onFocusChanged { moving = moving && it.hasFocus }
                    .onPreviewKeyEvent { moving && arrowMoves(it, current, onChange) },
            ) { Text(stringResource(label)) }
            Text(
                stringResource(R.string.touch_edit_move_hint),
                Modifier.weight(1f).padding(start = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** An arrow key moves the selected control by one step on key down, key repeat included; its key up is consumed too. */
private fun arrowMoves(
    event: KeyEvent,
    current: () -> TouchEditor,
    onChange: (TouchEditor) -> Unit,
): Boolean {
    var delta = Offset.Zero
    when (event.key) {
        Key.DirectionLeft -> delta = Offset(-NUDGE_DP, 0f)
        Key.DirectionRight -> delta = Offset(NUDGE_DP, 0f)
        Key.DirectionUp -> delta = Offset(0f, -NUDGE_DP)
        Key.DirectionDown -> delta = Offset(0f, NUDGE_DP)
        else -> return false
    }
    if (event.type == KeyEventType.KeyDown) {
        onChange(current().nudge(delta.x, delta.y))
    }
    return true
}

/** Hide or remove the selected button, add a button, bring a hidden one back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsRow(
    editor: TouchEditor,
    system: String,
    actions: List<TouchAction>,
    onChange: (TouchEditor) -> Unit,
) {
    val selected = editor.selected
    var removeLabel = R.string.touch_edit_remove
    if (selected is TouchControl.Default) {
        removeLabel = R.string.touch_edit_hide
    }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppButton(ButtonKind.Secondary, { onChange(editor.hideOrRemove()) }, enabled = selected != null) {
            Text(stringResource(removeLabel))
        }
        AddMenu(editor, system, actions, onChange)
        HiddenMenu(editor, system, onChange)
    }
}

private fun TouchEditor.hideOrRemove(): TouchEditor {
    if (selected is TouchControl.Default) {
        return hide()
    }
    return remove()
}

@Composable
private fun AddMenu(
    editor: TouchEditor,
    system: String,
    actions: List<TouchAction>,
    onChange: (TouchEditor) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var comboDialog by remember { mutableStateOf(false) }
    Box {
        AppButton(ButtonKind.Secondary, { open = true }, enabled = editor.canAdd) {
            Text(stringResource(R.string.touch_edit_add))
        }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.touch_edit_combo)) },
                modifier = Modifier.focusRing(MaterialTheme.shapes.small),
                onClick = {
                    open = false
                    comboDialog = true
                },
            )
            for (action in actions) {
                DropdownMenuItem(
                    text = { Text(stringResource(descriptionOf(action))) },
                    modifier = Modifier.focusRing(MaterialTheme.shapes.small),
                    onClick = {
                        open = false
                        onChange(editor.addAction(action))
                    },
                )
            }
        }
    }
    if (comboDialog) {
        ComboDialog(
            buttons = comboButtonsOf(editor.pad),
            system = system,
            onAdd = {
                comboDialog = false
                onChange(editor.addCombo(it))
            },
            onCancel = { comboDialog = false },
        )
    }
}

@Composable
private fun HiddenMenu(
    editor: TouchEditor,
    system: String,
    onChange: (TouchEditor) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val hidden = editor.layout.hidden
    Box {
        AppButton(ButtonKind.Secondary, { open = true }, enabled = hidden.isNotEmpty()) {
            Text(stringResource(R.string.touch_edit_hidden))
        }
        DropdownMenu(open, { open = false }) {
            for (control in editor.pad.filter { it in hidden }) {
                DropdownMenuItem(
                    text = { Text(descriptionText(control, system)) },
                    modifier = Modifier.focusRing(MaterialTheme.shapes.small),
                    onClick = {
                        open = false
                        onChange(editor.show(control))
                    },
                )
            }
        }
    }
}

/** Checkboxes for the buttons of a combination; OK needs two or more and Cancel has the focus. */
@Composable
private fun ComboDialog(
    buttons: List<PadButton>,
    system: String,
    onAdd: (Set<PadButton>) -> Unit,
    onCancel: () -> Unit,
) {
    var checked by remember { mutableStateOf(emptySet<PadButton>()) }
    val cancel = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancel.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.touch_edit_combo)) },
        text = {
            Column {
                Text(stringResource(R.string.touch_edit_combo_message))
                for (button in buttons) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            button in checked,
                            { on -> checked = toggled(checked, button, on) },
                            Modifier.focusRing(MaterialTheme.shapes.small),
                        )
                        Text(buttonLabel(system, button))
                    }
                }
            }
        },
        confirmButton = {
            AppButton(ButtonKind.Text, { onAdd(checked) }, enabled = isCombo(checked)) {
                Text(stringResource(R.string.touch_edit_ok))
            }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onCancel, Modifier.focusRequester(cancel)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

private fun toggled(
    checked: Set<PadButton>,
    button: PadButton,
    on: Boolean,
): Set<PadButton> {
    if (on) {
        return checked + button
    }
    return checked - button
}

/** Makes the surface a pointer target, without consuming anything, so touches over it do not reach what is below. */
private fun Modifier.blocksTouchesBelow(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent()
            }
        }
    }

/** The [fraction] as a percentage written the way [locale] does. */
internal fun percentText(
    fraction: Float,
    locale: Locale,
): String = NumberFormat.getPercentInstance(locale).format(fraction)

/** Gamepad B acts as Back: the key up goes to [onBack], and both key events are consumed. */
private fun cancelOnGamepadB(
    event: KeyEvent,
    onBack: () -> Unit,
): Boolean {
    if (event.key != Key.ButtonB) {
        return false
    }
    if (event.type == KeyEventType.KeyUp) {
        onBack()
    }
    return true
}

/** Asks to throw the changes away; "Keep editing" has the focus. */
@Composable
fun DiscardDialog(
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
    onBack: () -> Unit,
) {
    val keep = remember { FocusRequester() }
    LaunchedEffect(Unit) { keep.requestFocus() }
    AlertDialog(
        onDismissRequest = onKeepEditing,
        modifier = Modifier.onPreviewKeyEvent { cancelOnGamepadB(it, onBack) },
        title = { Text(stringResource(R.string.touch_edit_discard_title)) },
        text = { Text(stringResource(R.string.touch_edit_discard_message)) },
        confirmButton = {
            AppButton(ButtonKind.Text, onKeepEditing, Modifier.focusRequester(keep)) {
                Text(stringResource(R.string.touch_edit_keep))
            }
        },
        dismissButton = {
            AppButton(ButtonKind.Destructive, onDiscard) { Text(stringResource(R.string.touch_edit_discard)) }
        },
    )
}
