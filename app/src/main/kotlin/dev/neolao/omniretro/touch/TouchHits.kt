package dev.neolao.omniretro.touch

import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot

private const val MIN_HIT_SIZE = 48f
private const val DEAD_ZONE_FRACTION = 0.2f
private const val SECTOR_DEGREES = 45.0

/** The D-pad directions of each 45 degree sector, counter-clockwise from Right. */
private val DPAD_SECTORS =
    listOf(
        setOf(PadButton.Right),
        setOf(PadButton.Up, PadButton.Right),
        setOf(PadButton.Up),
        setOf(PadButton.Up, PadButton.Left),
        setOf(PadButton.Left),
        setOf(PadButton.Down, PadButton.Left),
        setOf(PadButton.Down),
        setOf(PadButton.Down, PadButton.Right),
    )

/** The buttons pressed by fingers at [pointers], from where they are now: nothing is remembered between calls. */
fun pressedButtons(
    placement: TouchPlacement,
    pointers: List<Point>,
): Set<PadButton> = pointers.flatMapTo(mutableSetOf()) { buttonsAt(placement, it) }

/** The actions whose button is under a finger at [pointers]: nothing is remembered between calls. */
fun touchedActions(
    placement: TouchPlacement,
    pointers: List<Point>,
): Set<TouchAction> {
    val actions = mutableSetOf<TouchAction>()
    for ((control, shape) in placement.controls) {
        if (control is TouchControl.Action && pointers.any { hitArea(shape).contains(it) }) {
            actions += control.action
        }
    }
    return actions
}

/** The control under a finger when editing: the last one drawn, as it covers the others; null on empty space. */
fun controlAt(
    placement: TouchPlacement,
    point: Point,
): TouchControl? =
    placement.controls.entries
        .lastOrNull { hitArea(it.value).contains(point) }
        ?.key

/** Every control under the finger is pressed; the A and B spot counts only where the finger is on neither. */
private fun buttonsAt(
    placement: TouchPlacement,
    point: Point,
): Set<PadButton> {
    val buttons = mutableSetOf<PadButton>()
    for ((control, shape) in placement.controls) {
        buttons += buttonsOf(control, shape, point)
    }
    val onA = placement.controls[TouchControl.A]?.contains(point) == true
    val onB = placement.controls[TouchControl.B]?.contains(point) == true
    if (!onA && !onB && placement.abSpot?.contains(point) == true) {
        buttons += setOf(PadButton.A, PadButton.B)
    }
    return buttons
}

private fun buttonsOf(
    control: TouchControl,
    shape: Shape,
    point: Point,
): Set<PadButton> {
    if (!hitArea(shape).contains(point)) {
        return emptySet()
    }
    if (control == TouchControl.Dpad) {
        return dpadDirections(shape, point)
    }
    val arms = control.crossButtons()
    if (arms != null) {
        val directions = dpadDirections(shape, point)
        if (control == TouchControl.Cpad && directions.size > 1) {
            return emptySet()
        }
        return directions.map { arms.getValue(it) }.toSet()
    }
    return control.buttons
}

private fun hitArea(shape: Shape): Shape {
    if (shape is Rect) {
        return shape.atLeast(MIN_HIT_SIZE)
    }
    return shape
}

/** Nothing in the centre dead zone (the second crosses read their arms the same way); else the sector of the finger's angle, with up being negative y on screen. */
private fun dpadDirections(
    dpad: Shape,
    point: Point,
): Set<PadButton> {
    val dx = point.x - dpad.center.x
    val dy = point.y - dpad.center.y
    if (hypot(dx, dy) < dpad.bounds.width / 2 * DEAD_ZONE_FRACTION) {
        return emptySet()
    }
    val degrees = Math.toDegrees(atan2(-dy, dx).toDouble())
    val sector = floor((degrees + SECTOR_DEGREES / 2) / SECTOR_DEGREES).toInt()
    return DPAD_SECTORS[Math.floorMod(sector, DPAD_SECTORS.size)]
}
