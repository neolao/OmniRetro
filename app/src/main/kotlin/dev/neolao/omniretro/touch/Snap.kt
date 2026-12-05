package dev.neolao.omniretro.touch

import kotlin.math.abs

/** How close, in dp, a line of the dragged control must come to another line to snap onto it. */
const val SNAP_DISTANCE_DP = 8f

/** How close, as a share of the default size, a slider size must come to another size to snap onto it. */
const val SIZE_SNAP_THRESHOLD = 0.03f

private const val HELD_TOLERANCE_DP = 0.01f

/** The alignment lines a control holds, in dp: a vertical line at [x] and a horizontal line at [y]. */
data class Guides(
    val x: Float? = null,
    val y: Float? = null,
) {
    /** Whether a line here was not in [previous]. */
    fun isNewSince(previous: Guides): Boolean = (x != null && x != previous.x) || (y != null && y != previous.y)
}

private class Alignment(
    val shift: Float,
    val line: Float,
)

/**
 * The centre of a control whose [bounds] sit at the finger, moved on each axis onto the nearest line of
 * [candidates] within [SNAP_DISTANCE_DP]: left with left, centre with centre, right with right, and the same for the
 * top. On a tie the earlier candidate wins, so the touch area comes last.
 */
fun snapCentre(
    bounds: Rect,
    candidates: List<Rect>,
): Point {
    var x = bounds.center.x
    var y = bounds.center.y
    val alongX = nearestLine(bounds.xLines(), candidates.map { it.xLines() }, SNAP_DISTANCE_DP)
    if (alongX != null) {
        x += alongX.shift
    }
    val alongY = nearestLine(bounds.yLines(), candidates.map { it.yLines() }, SNAP_DISTANCE_DP)
    if (alongY != null) {
        y += alongY.shift
    }
    return Point(x, y)
}

/** The lines of [candidates] that the final [bounds] sit on, at most one per axis. */
fun heldGuides(
    bounds: Rect,
    candidates: List<Rect>,
): Guides {
    val alongX = nearestLine(bounds.xLines(), candidates.map { it.xLines() }, HELD_TOLERANCE_DP)
    val alongY = nearestLine(bounds.yLines(), candidates.map { it.yLines() }, HELD_TOLERANCE_DP)
    return Guides(alongX?.line, alongY?.line)
}

/** [relative] moved onto the nearest of [candidates] within [SIZE_SNAP_THRESHOLD]. */
fun snapSize(
    relative: Float,
    candidates: List<Float>,
): Float {
    val nearest = candidates.minByOrNull { abs(it - relative) }
    if (nearest == null || abs(nearest - relative) > SIZE_SNAP_THRESHOLD) {
        return relative
    }
    return nearest
}

private fun Rect.xLines(): List<Float> = listOf(left, center.x, right)

private fun Rect.yLines(): List<Float> = listOf(top, center.y, bottom)

/** The candidate line, paired by position with the [own] ones, that needs the smallest shift of at most [reach]. */
private fun nearestLine(
    own: List<Float>,
    candidates: List<List<Float>>,
    reach: Float,
): Alignment? {
    var best: Alignment? = null
    for (lines in candidates) {
        for (index in own.indices) {
            val shift = lines[index] - own[index]
            val current = best
            if (abs(shift) <= reach && (current == null || abs(shift) < abs(current.shift))) {
                best = Alignment(shift, lines[index])
            }
        }
    }
    return best
}
