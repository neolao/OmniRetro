package dev.neolao.omniretro.touch

import kotlin.math.hypot
import kotlin.math.sqrt

private const val MARGIN = 16f
private const val COLUMN_GAP = 8f
private const val ROW_GAP = 8f
internal const val DPAD_SIZE = 144f
internal const val AB_DIAMETER = 64f
private const val AB_EDGE_GAP = 12f
private const val AB_ZONE_RADIUS = 20f
internal const val SHOULDER_WIDTH = 88f
internal const val SHOULDER_HEIGHT = 44f
internal const val PILL_WIDTH = 72f
internal const val PILL_HEIGHT = 32f
private const val PILL_GAP = 8f
private const val STACK_HEIGHT = SHOULDER_HEIGHT + ROW_GAP + DPAD_SIZE + ROW_GAP + PILL_HEIGHT
private const val MAX_SCALE = 1f
private const val MIN_SCALE = 0.75f

/** What a system's touch controls need to know about its picture: its aspect, or null to fill the room left. */
data class TouchLayout(val pictureAspect: Float?) {
    companion object {
        val GBA = TouchLayout(pictureAspect = 3f / 2f)
        val FILL = TouchLayout(pictureAspect = null)
    }
}

/** The size of the area that holds the picture and the controls, in dp. */
data class ContentSize(val width: Float, val height: Float)

/** The system gesture insets to keep controls out of, in dp. */
data class Insets(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Where the picture and each control sit, in dp, in the content area. [scale] is the one factor shared by every
 * default control (1 down to 0.75); [overlapsPicture] tells that the controls did not fit beside or below the
 * picture and cover part of it. [abSpot] is where a finger presses both A and B: null while they are too far apart.
 */
data class TouchPlacement(
    val picture: Rect,
    val scale: Float,
    val landscape: Boolean,
    val overlapsPicture: Boolean,
    val controls: Map<TouchControl, Shape>,
) {
    val abSpot: Circle? = abSpotOf(controls.getValue(TouchControl.A), controls.getValue(TouchControl.B))
}

/** The edge gap under which A and B still share a spot, as a fraction of their mean radius. */
private const val AB_MAX_GAP_RATIO = 0.75f

private fun abSpotOf(
    a: Shape,
    b: Shape,
): Circle? {
    val radius = (a.bounds.width + b.bounds.width) / 4
    val gap = hypot(a.center.x - b.center.x, a.center.y - b.center.y) - 2 * radius
    if (gap > radius * AB_MAX_GAP_RATIO) {
        return null
    }
    val middle = Point((a.center.x + b.center.x) / 2, (a.center.y + b.center.y) / 2)
    return Circle(middle, radius * AB_ZONE_RADIUS / (AB_DIAMETER / 2))
}

/** The horizontal centre of each control. */
private class Columns(
    val l: Float,
    val dpad: Float,
    val select: Float,
    val start: Float,
    val r: Float,
    val ab: Float,
)

/**
 * Splits the content area between the picture and the controls. The orientation is landscape when the area is wider
 * than tall.
 *
 * Portrait: the picture takes the full width at the top; the controls stack in the region below, with L and R at
 * its top corners, D-pad and A/B above Select and Start, which sit at the bottom centre. The scale is the room left
 * below the picture divided by the stack's nominal height, kept between 1 and 0.75.
 *
 * Landscape: the picture is as large as the area allows, centred; the controls form a column on each side (L, D-pad,
 * Select on the left; R, A/B, Start on the right), aligned to the screen edges. The scale is the smaller of the
 * column width left beside the picture over the nominal column width, and the column height over the stack's
 * nominal height, kept between 1 and 0.75.
 *
 * A picture with no aspect fills the room the controls leave at their smallest scale: in portrait the full width
 * above the stack, in landscape the full height between the two columns.
 *
 * Whenever the unclamped scale is under 0.75 the controls stop shrinking at 0.75 and [TouchPlacement.overlapsPicture]
 * is true.
 */
fun splitScreen(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
): TouchPlacement {
    if (content.width > content.height) {
        return splitLandscape(content, insets, layout)
    }
    return splitPortrait(content, insets, layout)
}

private fun splitPortrait(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
): TouchPlacement {
    val bottom = content.height - MARGIN - insets.bottom
    val aspect = layout.pictureAspect
    if (aspect == null) {
        val picture = Rect(0f, 0f, content.width, bottom - STACK_HEIGHT * MIN_SCALE)
        return portraitControls(picture, MIN_SCALE, content, insets, bottom)
    }
    val picture = Rect(0f, 0f, content.width, content.width / aspect)
    return portraitControls(picture, (bottom - picture.bottom) / STACK_HEIGHT, content, insets, bottom)
}

private fun portraitControls(
    picture: Rect,
    wanted: Float,
    content: ContentSize,
    insets: Insets,
    bottom: Float,
): TouchPlacement {
    val scale = wanted.coerceIn(MIN_SCALE, MAX_SCALE)
    val left = MARGIN + insets.left
    val right = content.width - MARGIN - insets.right
    val pillOffset = (PILL_GAP / 2 + PILL_WIDTH / 2) * scale
    val columns =
        Columns(
            l = left + SHOULDER_WIDTH / 2 * scale,
            dpad = left + DPAD_SIZE / 2 * scale,
            select = content.width / 2 - pillOffset,
            start = content.width / 2 + pillOffset,
            r = right - SHOULDER_WIDTH / 2 * scale,
            ab = right - abSide(scale) / 2,
        )
    val top = minOf(picture.bottom, bottom - STACK_HEIGHT * scale)
    return place(picture, scale, false, wanted < MIN_SCALE, columns, top, bottom)
}

private fun splitLandscape(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
): TouchPlacement {
    val left = MARGIN + insets.left
    val right = content.width - MARGIN - insets.right
    val top = MARGIN + insets.top
    val bottom = content.height - MARGIN - insets.bottom
    val heightScale = (bottom - top) / STACK_HEIGHT
    val aspect = layout.pictureAspect
    if (aspect == null) {
        val side = DPAD_SIZE * MIN_SCALE + COLUMN_GAP
        val picture = Rect(left + side, 0f, right - side, content.height)
        return landscapeControls(picture, minOf(MIN_SCALE, heightScale), left, right, top, bottom)
    }
    val pictureWidth = minOf(content.width, content.height * aspect)
    val pictureHeight = pictureWidth / aspect
    val pictureLeft = (content.width - pictureWidth) / 2
    val pictureTop = (content.height - pictureHeight) / 2
    val picture = Rect(pictureLeft, pictureTop, pictureLeft + pictureWidth, pictureTop + pictureHeight)
    val columnWidth = minOf(picture.left - left, right - picture.right) - COLUMN_GAP
    return landscapeControls(picture, minOf(columnWidth / DPAD_SIZE, heightScale), left, right, top, bottom)
}

private fun landscapeControls(
    picture: Rect,
    wanted: Float,
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
): TouchPlacement {
    val scale = wanted.coerceIn(MIN_SCALE, MAX_SCALE)
    val leftColumn = left + DPAD_SIZE / 2 * scale
    val rightColumn = right - DPAD_SIZE / 2 * scale
    val columns = Columns(leftColumn, leftColumn, leftColumn, rightColumn, rightColumn, rightColumn)
    return place(picture, scale, true, wanted < MIN_SCALE, columns, top, bottom)
}

/** The A and B bounding square: their centres are a diagonal apart, [AB_EDGE_GAP] between their edges. */
private fun abSide(scale: Float): Float = (abOffset(scale) + AB_DIAMETER * scale)

private fun abOffset(scale: Float): Float = (AB_DIAMETER + AB_EDGE_GAP) * scale / sqrt(2f)

private fun place(
    picture: Rect,
    scale: Float,
    landscape: Boolean,
    overlapsPicture: Boolean,
    columns: Columns,
    top: Float,
    bottom: Float,
): TouchPlacement {
    val pillTop = bottom - PILL_HEIGHT * scale
    val rowBottom = pillTop - ROW_GAP * scale
    val abCenter = Point(columns.ab, rowBottom - abSide(scale) / 2)
    val half = abOffset(scale) / 2
    val abRadius = AB_DIAMETER / 2 * scale
    val dpadRadius = DPAD_SIZE / 2 * scale
    return TouchPlacement(
        picture = picture,
        scale = scale,
        landscape = landscape,
        overlapsPicture = overlapsPicture,
        controls =
            mapOf(
                TouchControl.Dpad to Circle(Point(columns.dpad, rowBottom - dpadRadius), dpadRadius),
                TouchControl.A to Circle(Point(abCenter.x + half, abCenter.y - half), abRadius),
                TouchControl.B to Circle(Point(abCenter.x - half, abCenter.y + half), abRadius),
                TouchControl.L to box(columns.l, top, SHOULDER_WIDTH * scale, SHOULDER_HEIGHT * scale),
                TouchControl.R to box(columns.r, top, SHOULDER_WIDTH * scale, SHOULDER_HEIGHT * scale),
                TouchControl.Start to box(columns.start, pillTop, PILL_WIDTH * scale, PILL_HEIGHT * scale),
                TouchControl.Select to box(columns.select, pillTop, PILL_WIDTH * scale, PILL_HEIGHT * scale),
            ),
    )
}

private fun box(
    centerX: Float,
    top: Float,
    width: Float,
    height: Float,
): Rect = Rect(centerX - width / 2, top, centerX + width / 2, top + height)
