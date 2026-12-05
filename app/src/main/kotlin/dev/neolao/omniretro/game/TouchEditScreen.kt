package dev.neolao.omniretro.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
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
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.applyTo
import dev.neolao.omniretro.touch.controlAt

private val EDIT_OUTLINE = Color(0xFFE0E3F5)
private val EDIT_SELECTED = Color(0xFFFFC857)
private val TOOLBAR = Color(0xE6101223)
private const val OUTLINE_WIDTH_DP = 1.5f
private const val SELECTED_WIDTH_DP = 3f
private const val DASH_DP = 6f
private const val PERCENT = 100
private val TOOLBAR_MAX_WIDTH = 380.dp

/**
 * What the touch editor starts from: the [defaultPlacement] of the screen, the [entry] layout being played with,
 * the [area] controls stay in and the current [opacity]. [onSave] gets the orientation the editor was opened in,
 * what to do with the stored layout and the opacity the player kept.
 */
class TouchEditSetup(
    val defaultPlacement: TouchPlacement,
    val entry: CustomLayout,
    val area: Rect,
    val opacity: Float,
    val onSave: (Boolean, LayoutChange, Float) -> Unit,
) {
    fun newEditor(): TouchEditor =
        TouchEditor(
            defaultPlacement = defaultPlacement,
            area = area,
            entry = entry,
            entryOpacity = opacity,
        )
}

/** The controls over the frozen picture with a toolbar; touches here edit and never reach the game. */
@Composable
fun TouchEditScreen(
    editor: TouchEditor,
    onChange: (TouchEditor) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val placement = editor.layout.applyTo(editor.defaultPlacement, editor.area)
    val latestPlacement by rememberUpdatedState(placement)
    val latestEditor by rememberUpdatedState(editor)
    val density = LocalDensity.current.density
    val slop = LocalViewConfiguration.current.touchSlop
    val idle = remember { mutableStateOf(emptySet<PadButton>()) }
    Box(Modifier.fillMaxSize()) {
        ControlsCanvas(placement, idle, editor.opacity)
        Canvas(Modifier.fillMaxSize()) { drawOutlines(placement, editor) }
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val target = controlAt(latestPlacement, Point(down.position.x / density, down.position.y / density))
                    var travelled = Offset.Zero
                    var dragging = false
                    drag(down.id) { change ->
                        val step = change.positionChange()
                        travelled += step
                        if (travelled.getDistance() > slop) {
                            dragging = true
                        }
                        if (dragging && target != null) {
                            onChange(latestEditor.drag(target, step.x / density, step.y / density))
                        }
                        change.consume()
                    }
                    if (!dragging) {
                        onChange(latestEditor.select(target))
                    }
                }
            },
        )
        Toolbar(
            editor,
            onChange,
            onCancel,
            onDone,
            Modifier.align(Alignment.TopCenter),
        ) { bounds ->
            val rect =
                Rect(bounds.left / density, bounds.top / density, bounds.right / density, bounds.bottom / density)
            if (rect != latestEditor.panel) {
                onChange(latestEditor.withPanel(rect))
            }
        }
    }
}

private fun DrawScope.drawOutlines(
    placement: TouchPlacement,
    editor: TouchEditor,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH_DP * density, DASH_DP * density))
    for ((control, shape) in placement.controls) {
        var color = EDIT_OUTLINE
        var width = OUTLINE_WIDTH_DP
        if (control == editor.selected) {
            color = EDIT_SELECTED
            width = SELECTED_WIDTH_DP
        }
        drawOutline(shape, color, Stroke(width * density))
    }
    placement.abSpot?.let { drawOutline(it, EDIT_OUTLINE, Stroke(OUTLINE_WIDTH_DP * density, pathEffect = dash)) }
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

@Composable
private fun Toolbar(
    editor: TouchEditor,
    onChange: (TouchEditor) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
    onPlaced: (androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val done = remember { FocusRequester() }
    LaunchedEffect(Unit) { done.requestFocus() }
    val selected = editor.selected
    var name = stringResource(R.string.touch_edit_select)
    if (selected != null) {
        name = stringResource(descriptionOf(selected))
    }
    Column(
        modifier
            .widthIn(max = TOOLBAR_MAX_WIDTH)
            .fillMaxWidth()
            .blocksTouchesBelow()
            .onGloballyPositioned { onPlaced(it.boundsInParent()) }
            .padding(8.dp)
            .background(TOOLBAR, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(name, style = MaterialTheme.typography.titleSmall)
        SliderRow(
            stringResource(R.string.touch_edit_size),
            editor.selectedRelativeSize,
            editor.sliderRange,
            enabled = selected != null,
        ) { onChange(editor.resizeRelative(it)) }
        SliderRow(
            stringResource(R.string.touch_edit_opacity),
            editor.opacity,
            MIN_TOUCH_OPACITY..MAX_TOUCH_OPACITY,
            enabled = true,
        ) { onChange(editor.withOpacity(it)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ onChange(editor.reset()) }) { Text(stringResource(R.string.touch_edit_reset)) }
            OutlinedButton(onCancel) { Text(stringResource(R.string.settings_cancel)) }
            Button(onDone, Modifier.focusRequester(done)) { Text(stringResource(R.string.touch_edit_done)) }
        }
    }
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

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.widthIn(min = 64.dp))
        Slider(value, onValueChange, Modifier.weight(1f), enabled = enabled, valueRange = range)
        Text("${(value * PERCENT).toInt()}%", Modifier.widthIn(min = 44.dp))
    }
}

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
            TextButton(onKeepEditing, Modifier.focusRequester(keep)) { Text(stringResource(R.string.touch_edit_keep)) }
        },
        dismissButton = { TextButton(onDiscard) { Text(stringResource(R.string.touch_edit_discard)) } },
    )
}
