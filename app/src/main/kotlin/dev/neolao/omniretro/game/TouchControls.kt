package dev.neolao.omniretro.game

import android.graphics.Paint
import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.touch.ActionChange
import dev.neolao.omniretro.touch.Circle
import dev.neolao.omniretro.touch.Insets
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.Point
import dev.neolao.omniretro.touch.Rect
import dev.neolao.omniretro.touch.Shape
import dev.neolao.omniretro.touch.StickAxes
import dev.neolao.omniretro.touch.StickHolds
import dev.neolao.omniretro.touch.StickSide
import dev.neolao.omniretro.touch.StylusEvent
import dev.neolao.omniretro.touch.StylusTracker
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchPlacement
import dev.neolao.omniretro.touch.actionChange
import dev.neolao.omniretro.touch.actionLabel
import dev.neolao.omniretro.touch.buttonLabel
import dev.neolao.omniretro.touch.comboLabel
import dev.neolao.omniretro.touch.controlPoints
import dev.neolao.omniretro.touch.crossButtons
import dev.neolao.omniretro.touch.isOnControl
import dev.neolao.omniretro.touch.isPressedIn
import dev.neolao.omniretro.touch.nextActions
import dev.neolao.omniretro.touch.nextSticks
import dev.neolao.omniretro.touch.ownLabel
import dev.neolao.omniretro.touch.ownLabelOf
import dev.neolao.omniretro.touch.padChange
import dev.neolao.omniretro.touch.padEvents
import dev.neolao.omniretro.touch.pressedButtons
import dev.neolao.omniretro.touch.stickAxes
import dev.neolao.omniretro.touch.stickEvents

private val NEUTRAL_FILL = Color(0xFF3A3F5C)
private val NEUTRAL_PRESSED_FILL = Color(0xFF5A6190)
private val ACCENT_FILL = Color(0xFF6A3DE8)
private val ACCENT_PRESSED_FILL = Color(0xFF8A66F0)
private val RIM = Color(0xFFB9BEDD)
private const val RIM_WIDTH_DP = 2f
private const val PRESSED_SCALE = 0.94f
private const val DPAD_ARM_WIDTH = 48f
private const val DPAD_ARM_LENGTH = 72f
private const val LABEL_SIZE_SP = 14f
private const val ARM_LABEL_FRACTION = 0.6f
private const val KNOB_FRACTION = 0.45f

/**
 * The system gesture insets still to keep controls out of, in dp, measured inside the safe drawing area the game
 * content is padded with: what that padding already removes is not counted twice.
 */
@Composable
fun rememberGestureInsets(): Insets {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val gestures = WindowInsets.systemGestures
    val safe = WindowInsets.safeDrawing
    return with(density) {
        Insets(
            left =
                (gestures.getLeft(density, direction) - safe.getLeft(density, direction))
                    .coerceAtLeast(
                        0,
                    ).toDp()
                    .value,
            top = (gestures.getTop(density) - safe.getTop(density)).coerceAtLeast(0).toDp().value,
            right =
                (gestures.getRight(density, direction) - safe.getRight(density, direction))
                    .coerceAtLeast(
                        0,
                    ).toDp()
                    .value,
            bottom = (gestures.getBottom(density) - safe.getBottom(density)).coerceAtLeast(0).toDp().value,
        )
    }
}

/**
 * The gamepad drawn over the whole game content, sending what the fingers press to [sink]. Every pressed
 * button is released when the controls leave the screen or [placement] changes. Action buttons go to [onActions]
 * instead, never to [sink]; the ones held are released the same way. [opacity] fades the drawing only:
 * the controls answer touches as much as ever. A finger that goes down on the [lowerScreen] (in dp, null when there is
 * none) and no control is the stylus: it goes to [onStylus] only.
 */
@Composable
fun TouchControls(
    placement: TouchPlacement,
    system: String,
    sink: PadSink,
    onActions: (ActionChange) -> Unit,
    vibrate: Boolean,
    opacity: Float,
    lowerScreen: Rect?,
    onStylus: (StylusEvent) -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val vibrateNow by rememberUpdatedState(vibrate)
    val held = remember(placement, sink) { mutableStateOf(emptySet<PadButton>()) }
    val heldActions = remember(placement, sink) { mutableStateOf(emptySet<TouchAction>()) }
    val sticks = remember(placement, sink) { mutableStateOf<StickHolds>(emptyMap()) }
    val latestOnActions by rememberUpdatedState(onActions)
    val latestLowerScreen by rememberUpdatedState(lowerScreen)
    val latestOnStylus by rememberUpdatedState(onStylus)
    val stylus = remember(placement, sink) { StylusTracker() }

    fun setPressed(next: Set<PadButton>) {
        val previous = held.value
        for (event in padEvents(previous, next)) {
            sink(event)
        }
        if (padChange(previous, next).vibrate && vibrateNow) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        held.value = next
    }

    fun setSticks(next: StickHolds) {
        for (event in stickEvents(stickAxes(placement, sticks.value), stickAxes(placement, next))) {
            sink(event)
        }
        sticks.value = next
    }

    fun setActions(next: Set<TouchAction>) {
        val change = actionChange(heldActions.value, next)
        heldActions.value = next
        if (change.pressed.isEmpty() && change.released.isEmpty()) {
            return
        }
        latestOnActions(change)
        if (change.pressed.isNotEmpty() && vibrateNow) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    val onControl = { point: Point -> isOnControl(placement, point) }
    DisposableEffect(held) {
        onDispose {
            setPressed(emptySet())
            setSticks(emptyMap())
            setActions(emptySet())
            stylus.cancel()?.let { latestOnStylus(it) }
        }
    }

    Box(
        Modifier.fillMaxSize().pointerInput(held) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.map { it.toFinger(density, onControl) }
                    stylus.update(fingers, latestLowerScreen)?.let { latestOnStylus(it) }
                    val controlFingers = fingers.filter { it.id !in stylus.excluded }
                    setSticks(nextSticks(placement, controlFingers, sticks.value))
                    val buttonFingers = controlFingers.filter { it.id !in sticks.value }
                    setPressed(pressedButtons(placement, controlPoints(buttonFingers)))
                    setActions(nextActions(placement, buttonFingers, heldActions.value))
                }
            }
        },
    ) {
        ControlsCanvas(placement, system, held, sticks, opacity)
        ControlDescriptions(placement, system)
    }
}

@Composable
private fun ControlDescriptions(
    placement: TouchPlacement,
    system: String,
) {
    for ((control, shape) in placement.controls) {
        Description(shape.bounds, descriptionText(control, system))
    }
}

@StringRes
internal fun descriptionOf(control: TouchControl): Int =
    when (control) {
        TouchControl.Dpad -> R.string.touch_dpad
        TouchControl.Ypad -> R.string.touch_ypad
        TouchControl.Cpad -> R.string.touch_cpad
        TouchControl.LeftStick -> R.string.touch_left_stick
        TouchControl.RightStick -> R.string.touch_right_stick
        TouchControl.Xpad -> R.string.touch_xpad
        TouchControl.RoundL -> R.string.touch_l
        TouchControl.RoundR -> R.string.touch_r
        TouchControl.A -> R.string.touch_a
        TouchControl.B -> R.string.touch_b
        TouchControl.X -> R.string.touch_x
        TouchControl.Y -> R.string.touch_y
        TouchControl.L -> R.string.touch_l
        TouchControl.R -> R.string.touch_r
        TouchControl.L2 -> R.string.touch_l2
        TouchControl.R2 -> R.string.touch_r2
        TouchControl.Start -> R.string.touch_start
        TouchControl.Select -> R.string.touch_select
        is TouchControl.Combo -> R.string.touch_combo
        is TouchControl.Action -> descriptionOf(control.action)
    }

@StringRes
internal fun descriptionOf(action: TouchAction): Int =
    when (action) {
        TouchAction.QuickSave -> R.string.touch_quick_save
        TouchAction.QuickLoad -> R.string.touch_quick_load
        TouchAction.FastForward -> R.string.touch_fast_forward
        TouchAction.Rewind -> R.string.touch_rewind
        TouchAction.Screen -> R.string.touch_screen
        TouchAction.Menu -> R.string.touch_menu
    }

/** What the control is called for the player on [system]: a combination names its buttons, a control with a label of its own on the system that label. */
@Composable
internal fun descriptionText(
    control: TouchControl,
    system: String,
): String {
    if (control is TouchControl.Combo) {
        return stringResource(R.string.touch_combo, comboLabel(control.buttons, system))
    }
    val label = ownLabelOf(control, system)
    if (label != null) {
        return stringResource(R.string.touch_button, label)
    }
    return stringResource(descriptionOf(control))
}

/** What the control shows on its button on [system]. */
private fun labelOf(
    control: TouchControl,
    system: String,
    quickSave: String,
    quickLoad: String,
): String {
    if (control is TouchControl.Combo) {
        return comboLabel(control.buttons, system)
    }
    if (control is TouchControl.Action) {
        return actionLabel(control.action, quickSave, quickLoad)
    }
    return ownLabelOf(control, system) ?: control.name
}

@Composable
private fun Description(
    bounds: Rect,
    text: String,
) {
    Box(
        Modifier
            .offset(bounds.left.dp, bounds.top.dp)
            .size(bounds.width.dp, bounds.height.dp)
            .semantics { contentDescription = text },
    )
}

@Composable
internal fun ControlsCanvas(
    placement: TouchPlacement,
    system: String,
    held: State<Set<PadButton>>,
    sticks: State<StickHolds>,
    opacity: Float,
) {
    val start = ownLabel(system, PadButton.Start) ?: stringResource(R.string.touch_start).uppercase()
    val select = ownLabel(system, PadButton.Select) ?: stringResource(R.string.touch_select).uppercase()
    val quickSave = stringResource(R.string.touch_quick_save_label)
    val quickLoad = stringResource(R.string.touch_quick_load_label)
    val paint = remember { labelPaint() }
    Canvas(Modifier.fillMaxSize().alpha(opacity)) {
        val pressed = held.value
        val pushes = stickAxes(placement, sticks.value)
        for ((control, shape) in placement.controls) {
            var label = labelOf(control, system, quickSave, quickLoad)
            if (control == TouchControl.Start) {
                label = start
            }
            if (control == TouchControl.Select) {
                label = select
            }
            drawControl(control, shape, pressed, pushes, label, system, paint)
        }
    }
}

private fun DrawScope.drawControl(
    control: TouchControl,
    shape: Shape,
    pressed: Set<PadButton>,
    pushes: Map<StickSide, StickAxes>,
    label: String,
    system: String,
    paint: Paint,
) {
    when (shape) {
        is Rect -> drawPill(shape, control.isPressedIn(pressed), label, paint)
        is Circle -> drawCircleControl(control, shape, pressed, pushes, label, system, paint)
    }
}

private fun DrawScope.drawCircleControl(
    control: TouchControl,
    circle: Circle,
    pressed: Set<PadButton>,
    pushes: Map<StickSide, StickAxes>,
    label: String,
    system: String,
    paint: Paint,
) {
    val side = StickSide.entries.firstOrNull { it.control == control }
    if (side != null) {
        drawStick(circle, pushes[side])
        return
    }
    if (control == TouchControl.Dpad) {
        drawDpad(circle, pressed, emptyMap(), paint)
        return
    }
    val arms = control.crossButtons()
    if (arms != null) {
        val labels = arms.mapValues { (_, button) -> buttonLabel(system, button) }
        drawDpad(circle, arms.filterValues { it in pressed }.keys, labels, paint)
        return
    }
    drawRound(circle, control.isPressedIn(pressed), label, paint)
}

private fun labelPaint(): Paint =
    Paint().apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }

private fun DrawScope.px(dp: Float): Float = dp * density

private fun DrawScope.drawLabel(
    text: String,
    center: Point,
    paint: Paint,
) {
    paint.textSize = LABEL_SIZE_SP * density
    drawContext.canvas.nativeCanvas.drawText(text, px(center.x), px(center.y) + paint.textSize / 3, paint)
}

private fun DrawScope.drawRound(
    circle: Circle,
    pressed: Boolean,
    label: String,
    paint: Paint,
) {
    val factor = pressedFactor(pressed)
    val center = Offset(px(circle.center.x), px(circle.center.y))
    val radius = px(circle.radius) * factor
    val fill = if (pressed) ACCENT_PRESSED_FILL else ACCENT_FILL
    drawCircle(fill, radius, center)
    drawCircle(rim(pressed), radius, center, style = Stroke(px(RIM_WIDTH_DP)))
    drawLabel(label, circle.center, paint)
}

/** A base ring with a knob at its centre, or, while a finger holds the stick, pushed by [axes] to at most the ring's edge. */
private fun DrawScope.drawStick(
    base: Circle,
    axes: StickAxes?,
) {
    val center = Offset(px(base.center.x), px(base.center.y))
    val radius = px(base.radius)
    drawCircle(NEUTRAL_FILL, radius, center)
    drawCircle(RIM, radius, center, style = Stroke(px(RIM_WIDTH_DP)))
    val knobRadius = radius * KNOB_FRACTION
    var knob = center
    if (axes != null) {
        knob = Offset(center.x + axes.x * (radius - knobRadius), center.y + axes.y * (radius - knobRadius))
    }
    drawCircle(ACCENT_FILL, knobRadius, knob)
    drawCircle(rim(axes != null), knobRadius, knob, style = Stroke(px(RIM_WIDTH_DP)))
}

private fun DrawScope.drawPill(
    rect: Rect,
    pressed: Boolean,
    label: String,
    paint: Paint,
) {
    val factor = pressedFactor(pressed)
    val width = px(rect.width) * factor
    val height = px(rect.height) * factor
    val topLeft = Offset(px(rect.center.x) - width / 2, px(rect.center.y) - height / 2)
    val fill = if (pressed) NEUTRAL_PRESSED_FILL else NEUTRAL_FILL
    drawRoundRect(fill, topLeft, Size(width, height), CornerRadius(height / 2))
    drawRoundRect(rim(pressed), topLeft, Size(width, height), CornerRadius(height / 2), Stroke(px(RIM_WIDTH_DP)))
    drawLabel(label, rect.center, paint)
}

/**
 * The four arms of a cross (the D-pad, or a second cross with its arms' directions), each with an outward triangle
 * or, when [labels] has a text for its direction, that text; only the [pressed] arms are highlighted.
 */
private fun DrawScope.drawDpad(
    dpad: Circle,
    pressed: Set<PadButton>,
    labels: Map<PadButton, String>,
    paint: Paint,
) {
    val scale = dpad.radius / DPAD_ARM_LENGTH
    val width = DPAD_ARM_WIDTH * scale
    val arms =
        listOf(
            PadButton.Up to (0f to -1f),
            PadButton.Down to (0f to 1f),
            PadButton.Left to (-1f to 0f),
            PadButton.Right to (1f to 0f),
        )
    // Rims first, slightly larger, so the arms read as one cross with a single outline.
    for ((button, direction) in arms) {
        drawArm(dpad, direction, width, rim(button in pressed), grow = RIM_WIDTH_DP)
    }
    for ((button, direction) in arms) {
        val fill = if (button in pressed) NEUTRAL_PRESSED_FILL else NEUTRAL_FILL
        drawArm(dpad, direction, width, fill, grow = 0f)
        val text = labels[button]
        if (text == null) {
            drawTriangle(dpad, direction, scale)
        } else {
            drawArmLabel(dpad, direction, text, paint)
        }
    }
}

private fun DrawScope.drawArmLabel(
    dpad: Circle,
    direction: Pair<Float, Float>,
    text: String,
    paint: Paint,
) {
    val (dx, dy) = direction
    val distance = dpad.radius * ARM_LABEL_FRACTION
    drawLabel(text, Point(dpad.center.x + dx * distance, dpad.center.y + dy * distance), paint)
}

private fun DrawScope.drawArm(
    dpad: Circle,
    direction: Pair<Float, Float>,
    width: Float,
    color: Color,
    grow: Float,
) {
    val (dx, dy) = direction
    val length = dpad.radius
    val cx = dpad.center.x + dx * length / 2
    val cy = dpad.center.y + dy * length / 2
    var spanX = width
    var spanY = length
    if (dx != 0f) {
        spanX = length
        spanY = width
    }
    val halfWidth = spanX / 2 + grow
    val halfHeight = spanY / 2 + grow
    val topLeft = Offset(px(cx - halfWidth), px(cy - halfHeight))
    drawRect(color, topLeft, Size(px(halfWidth * 2), px(halfHeight * 2)))
}

private fun DrawScope.drawTriangle(
    dpad: Circle,
    direction: Pair<Float, Float>,
    scale: Float,
) {
    val (dx, dy) = direction
    val tip = 62f * scale
    val base = 44f * scale
    val half = 10f * scale
    val path = Path()
    path.moveTo(px(dpad.center.x + dx * tip), px(dpad.center.y + dy * tip))
    path.lineTo(px(dpad.center.x + dx * base - dy * half), px(dpad.center.y + dy * base + dx * half))
    path.lineTo(px(dpad.center.x + dx * base + dy * half), px(dpad.center.y + dy * base - dx * half))
    path.close()
    drawPath(path, Color.White)
}

private fun pressedFactor(pressed: Boolean): Float {
    if (pressed) {
        return PRESSED_SCALE
    }
    return 1f
}

private fun rim(pressed: Boolean): Color {
    if (pressed) {
        return Color.White
    }
    return RIM
}
