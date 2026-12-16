package dev.neolao.omniretro.touch

import kotlin.math.hypot

/** The two analog sticks, each drawn as one [control]. */
enum class StickSide(
    val control: TouchControl.Default,
) {
    Left(TouchControl.LeftStick),
    Right(TouchControl.RightStick),
}

/** A stick's push: each axis runs from -1 to 1, the whole push being at most 1 long; down is positive, like a gamepad's. */
data class StickAxes(
    val x: Float,
    val y: Float,
)

/** A finger holding a stick: it centred the stick at [anchor] and is now at [point]. */
data class StickHold(
    val side: StickSide,
    val anchor: Point,
    val point: Point,
)

/** The stick holds by finger id. */
typealias StickHolds = Map<Long, StickHold>

/**
 * The stick holds after this event: a finger holding a stick keeps it wherever it moves until it lifts, and a finger
 * that just went down inside a stick that no finger holds takes it, centring it there (ADR 035).
 */
fun nextSticks(
    placement: TouchPlacement,
    fingers: List<Finger>,
    holds: StickHolds,
): StickHolds {
    val next = mutableMapOf<Long, StickHold>()
    for (finger in fingers) {
        val hold = holds[finger.id]
        if (hold != null && finger.pressed) {
            next[finger.id] = hold.copy(point = finger.point)
        }
    }
    for (finger in fingers.filter { it.justPressed }) {
        val side = StickSide.entries.firstOrNull { placement.controls[it.control]?.contains(finger.point) == true }
        if (side != null && next.values.none { it.side == side }) {
            next[finger.id] = StickHold(side, finger.point, finger.point)
        }
    }
    return next
}

/** The push of each held stick: the finger's distance from where it landed over the stick's radius, at most 1. */
fun stickAxes(
    placement: TouchPlacement,
    holds: StickHolds,
): Map<StickSide, StickAxes> =
    holds.values.associate { hold ->
        val circle = placement.controls.getValue(hold.side.control)
        hold.side to axesOf(hold, circle.bounds.width / 2)
    }

private fun axesOf(
    hold: StickHold,
    radius: Float,
): StickAxes {
    val x = (hold.point.x - hold.anchor.x) / radius
    val y = (hold.point.y - hold.anchor.y) / radius
    val length = hypot(x, y)
    if (length <= 1f) {
        return StickAxes(x, y)
    }
    return StickAxes(x / length, y / length)
}

/** The events that take the sticks from [previous] to [current]: each stick whose push changed, neutral once released. */
fun stickEvents(
    previous: Map<StickSide, StickAxes>,
    current: Map<StickSide, StickAxes>,
): List<PadEvent> {
    val neutral = StickAxes(0f, 0f)
    val events = mutableListOf<PadEvent>()
    for (side in StickSide.entries) {
        val before = previous[side] ?: neutral
        val after = current[side] ?: neutral
        if (before != after) {
            events += PadEvent.StickMoved(side, after)
        }
    }
    return events
}
