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

private fun buttonsAt(
    placement: TouchPlacement,
    point: Point,
): Set<PadButton> {
    if (placement.dpad.contains(point)) {
        return dpadDirections(placement.dpad, point)
    }
    if (placement.a.contains(point)) {
        return setOf(PadButton.A)
    }
    if (placement.b.contains(point)) {
        return setOf(PadButton.B)
    }
    if (placement.abZone.contains(point)) {
        return setOf(PadButton.A, PadButton.B)
    }
    val rects =
        listOf(
            PadButton.L to placement.l,
            PadButton.R to placement.r,
            PadButton.Start to placement.start,
            PadButton.Select to placement.select,
        )
    return rects.filter { (_, rect) -> rect.atLeast(MIN_HIT_SIZE).contains(point) }.map { it.first }.toSet()
}

/** Nothing in the centre dead zone; else the sector of the finger's angle, with up being negative y on screen. */
private fun dpadDirections(
    dpad: Circle,
    point: Point,
): Set<PadButton> {
    val dx = point.x - dpad.center.x
    val dy = point.y - dpad.center.y
    if (hypot(dx, dy) < dpad.radius * DEAD_ZONE_FRACTION) {
        return emptySet()
    }
    val degrees = Math.toDegrees(atan2(-dy, dx).toDouble())
    val sector = floor((degrees + SECTOR_DEGREES / 2) / SECTOR_DEGREES).toInt()
    return DPAD_SECTORS[Math.floorMod(sector, DPAD_SECTORS.size)]
}
