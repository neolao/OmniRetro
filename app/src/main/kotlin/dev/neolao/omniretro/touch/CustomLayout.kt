package dev.neolao.omniretro.touch

const val MIN_SIZE_FACTOR = 0.5f
const val MAX_SIZE_FACTOR = 2f
const val MIN_TOUCH_OPACITY = 0.1f
const val MAX_TOUCH_OPACITY = 1f

/** Where one control sits: its centre as a fraction (0 to 1) of the area, and its size as a factor of the nominal. */
data class ControlSpot(val x: Float, val y: Float, val size: Float)

/** A snapshot of every control's [ControlSpot], valid on any content size. */
data class CustomLayout(val spots: Map<TouchControl, ControlSpot>)

/** The area controls stay inside: the content without the system gesture insets. */
fun touchArea(
    content: ContentSize,
    insets: Insets,
): Rect = Rect(insets.left, insets.top, content.width - insets.right, content.height - insets.bottom)

/** The layout that puts every control where [placement] has it. */
fun customLayoutOf(
    placement: TouchPlacement,
    area: Rect,
): CustomLayout =
    CustomLayout(
        placement.controls.mapValues { (control, shape) ->
            val factor = shape.bounds.width / control.width
            spotOf(shape, factor, area)
        },
    )

/** [placement] with its controls moved and sized by this layout, each kept inside [area]. */
fun CustomLayout.applyTo(
    placement: TouchPlacement,
    area: Rect,
): TouchPlacement = placement.copy(controls = placement.controls.mapValues { (control, _) -> shapeAt(control, area) })

/** This layout with [control] moved by ([dx], [dy]) dp, kept inside [area]. */
fun CustomLayout.moved(
    control: TouchControl,
    dx: Float,
    dy: Float,
    area: Rect,
): CustomLayout {
    val now = shapeAt(control, area).center
    val size = spots.getValue(control).size
    val shape = shapeOf(control, Point(now.x + dx, now.y + dy), size, area)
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

private fun CustomLayout.withSpot(
    control: TouchControl,
    spot: ControlSpot,
): CustomLayout = CustomLayout(spots + (control to spot))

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
    val width = control.width * size
    val height = control.height * size
    val x = clampedCenter(center.x, width, area.left, area.right)
    val y = clampedCenter(center.y, height, area.top, area.bottom)
    if (control.round) {
        return Circle(Point(x, y), width / 2)
    }
    return Rect(x - width / 2, y - height / 2, x + width / 2, y + height / 2)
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
