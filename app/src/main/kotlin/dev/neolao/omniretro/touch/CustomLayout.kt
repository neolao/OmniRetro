package dev.neolao.omniretro.touch

/** The slider range, as a share of a control's default size. */
const val MIN_RELATIVE_SIZE = 0.5f
const val MAX_RELATIVE_SIZE = 2f

/**
 * The factors the slider can produce, over every default scale and size (a cross-sized control being YPAD_SIZE / DPAD_SIZE
 * of the nominal); the codec accepts exactly these.
 */
const val MIN_SIZE_FACTOR = MIN_RELATIVE_SIZE * MIN_SCALE * YPAD_SIZE / DPAD_SIZE
const val MAX_SIZE_FACTOR = MAX_RELATIVE_SIZE * MAX_SCALE
const val MIN_TOUCH_OPACITY = 0.1f
const val MAX_TOUCH_OPACITY = 1f

/** Where one control sits: its centre as a fraction (0 to 1) of the area, and its size as a factor of the nominal. */
data class ControlSpot(
    val x: Float,
    val y: Float,
    val size: Float,
)

/** The most buttons a player can add to a layout. */
const val MAX_ADDED_BUTTONS = 8

/**
 * A snapshot of every shown control's [ControlSpot], valid on any content size: the default controls that are not
 * [hidden], and the buttons the player added.
 */
data class CustomLayout(
    val spots: Map<TouchControl, ControlSpot>,
    val hidden: Set<TouchControl.Default> = emptySet(),
) {
    /** The buttons the player added, in the order they were added. */
    val added: List<TouchControl> get() = spots.keys.filter { it !is TouchControl.Default }
}

/** The id the next added button gets: one more than the largest id in use. */
fun CustomLayout.nextId(): Int = (added.maxOfOrNull { idOf(it) } ?: 0) + 1

internal fun idOf(control: TouchControl): Int =
    when (control) {
        is TouchControl.Combo -> control.id
        is TouchControl.Action -> control.id
        is TouchControl.Default -> 0
    }

/** This layout without the default [control]: neither drawn nor hit. */
fun CustomLayout.hiding(control: TouchControl.Default): CustomLayout = CustomLayout(spots - control, hidden + control)

/** This layout with the hidden default [control] shown again at [spot]. */
fun CustomLayout.showing(
    control: TouchControl.Default,
    spot: ControlSpot,
): CustomLayout = CustomLayout(spots + (control to spot), hidden - control)

/** This layout with [control] added at the centre of [area] at [size]; as it is once [MAX_ADDED_BUTTONS] are. */
fun CustomLayout.adding(
    control: TouchControl,
    area: Rect,
    size: Float = 1f,
): CustomLayout {
    if (added.size >= MAX_ADDED_BUTTONS) {
        return this
    }
    val shape = shapeOf(control, area.center, size, area)
    return withSpot(control, spotOf(shape, size, area))
}

/** This layout without the added [control]. */
fun CustomLayout.removing(control: TouchControl): CustomLayout = copy(spots = spots - control)

/** The area controls stay inside: the content without the system gesture insets. */
fun touchArea(
    content: ContentSize,
    insets: Insets,
): Rect = Rect(insets.left, insets.top, content.width - insets.right, content.height - insets.bottom)

/** The layout that puts every control where the default [placement] has it, each sized by its own shape's width. */
fun customLayoutOf(
    placement: TouchPlacement,
    area: Rect,
): CustomLayout =
    CustomLayout(
        placement.controls.mapValues { (control, shape) -> spotOf(shape, shape.bounds.width / control.width, area) },
    )

/** The layout editing starts from: the [saved] one as it is, else the default [placement]'s. */
fun playedLayout(
    placement: TouchPlacement,
    saved: CustomLayout?,
    area: Rect,
): CustomLayout = saved ?: customLayoutOf(placement, area)

/** The default [placement] with the [saved] layout, if any, applied. */
fun playedPlacement(
    placement: TouchPlacement,
    saved: CustomLayout?,
    area: Rect,
): TouchPlacement = playedLayout(placement, saved, area).applyTo(placement, area)

/** [placement] with its controls moved and sized by this layout, each kept inside [area]. */
fun CustomLayout.applyTo(
    placement: TouchPlacement,
    area: Rect,
): TouchPlacement {
    val defaults = placement.controls.filterKeys { it in spots }
    val shown = defaults.keys + added
    return placement.copy(controls = shown.associateWith { shapeAt(it, area) })
}

/** This layout with [control] centred on [centre], kept inside [area]. */
fun CustomLayout.movedTo(
    control: TouchControl,
    centre: Point,
    area: Rect,
): CustomLayout {
    val size = spots.getValue(control).size
    val shape = shapeOf(control, centre, size, area)
    return withSpot(control, spotOf(shape, size, area))
}

/** This layout with [control] sized to [factor] of its nominal size, limited to the allowed range, kept inside [area]. */
fun CustomLayout.resized(
    control: TouchControl,
    factor: Float,
    area: Rect,
): CustomLayout {
    val size = factor.coerceIn(MIN_SIZE_FACTOR, MAX_SIZE_FACTOR)
    val shape = shapeOf(control, shapeAt(control, area).center, size, area)
    return withSpot(control, spotOf(shape, size, area))
}

/**
 * This layout with every control whose drawn bounds overlap the [panel] put just below it, keeping its x and kept
 * inside [area]; a panel reaching the bottom of the area cannot be cleared.
 */
fun CustomLayout.clearOf(
    panel: Rect,
    area: Rect,
): CustomLayout = copy(spots = spots.mapValues { (control, spot) -> spotBelow(control, spot, panel, area) })

private fun CustomLayout.spotBelow(
    control: TouchControl,
    spot: ControlSpot,
    panel: Rect,
    area: Rect,
): ControlSpot {
    val shape = shapeAt(control, area)
    val bounds = shape.bounds
    val overlaps =
        bounds.left < panel.right && bounds.right > panel.left && bounds.top < panel.bottom && bounds.bottom > panel.top
    if (!overlaps) {
        return spot
    }
    val below = Point(shape.center.x, panel.bottom + bounds.height / 2)
    return spotOf(shapeOf(control, below, spot.size, area), spot.size, area)
}

private fun CustomLayout.withSpot(
    control: TouchControl,
    spot: ControlSpot,
): CustomLayout = copy(spots = spots + (control to spot))

private fun CustomLayout.shapeAt(
    control: TouchControl,
    area: Rect,
): Shape {
    val spot = spots.getValue(control)
    val center = Point(area.left + spot.x * area.width, area.top + spot.y * area.height)
    return shapeOf(control, center, spot.size, area)
}

private fun spotOf(
    shape: Shape,
    size: Float,
    area: Rect,
): ControlSpot = ControlSpot((shape.center.x - area.left) / area.width, (shape.center.y - area.top) / area.height, size)

/** The control drawn at [size] around [center], moved the least needed to lie fully inside [area]. */
private fun shapeOf(
    control: TouchControl,
    center: Point,
    size: Float,
    area: Rect,
): Shape {
    val bounds = control.shapeAround(center, size).bounds
    val x = clampedCenter(center.x, bounds.width, area.left, area.right)
    val y = clampedCenter(center.y, bounds.height, area.top, area.bottom)
    return control.shapeAround(Point(x, y), size)
}

/** The centre kept [extent] wide inside [low]..[high]; centred when it cannot fit. */
private fun clampedCenter(
    center: Float,
    extent: Float,
    low: Float,
    high: Float,
): Float {
    if (extent >= high - low) {
        return (low + high) / 2
    }
    return center.coerceIn(low + extent / 2, high - extent / 2)
}
