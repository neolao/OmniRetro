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
internal const val YPAD_SIZE = 96f
internal const val SHOULDER_WIDTH = 88f
internal const val SHOULDER_HEIGHT = 44f
internal const val PILL_WIDTH = 72f
internal const val PILL_HEIGHT = 32f
private const val PILL_GAP = 8f
const val MAX_SCALE = 1f
const val MIN_SCALE = 0.75f

/**
 * What a system's touch controls need to know about its picture: its aspect, or null to fill the room left; and
 * whether the picture holds a touch area ([keepClear]) that the default controls stay below in portrait. In
 * landscape the picture is as large as its shape allows and the controls are drawn over it.
 */
data class TouchLayout(
    val pictureAspect: Float?,
    val keepClear: Boolean = false,
) {
    companion object {
        val GBA = TouchLayout(pictureAspect = 3f / 2f, keepClear = false)
        val FILL = TouchLayout(pictureAspect = null, keepClear = false)
    }
}

/** The size of the area that holds the picture and the controls, in dp. */
data class ContentSize(
    val width: Float,
    val height: Float,
)

/** The system gesture insets to keep controls out of, in dp. */
data class Insets(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * Where the picture and each control sit, in dp, in the content area. [scale] is the base factor of the default
 * controls (1 down to 0.75); the D-pad above a stick and the right stick are drawn at scale * YPAD_SIZE / DPAD_SIZE.
 * [overlapsPicture] tells that the controls did not fit beside or below the picture and cover part of it. [abSpot] is
 * where a finger presses both A and B: null while they are too far apart.
 */
data class TouchPlacement(
    val picture: Rect,
    val scale: Float,
    val landscape: Boolean,
    val overlapsPicture: Boolean,
    val controls: Map<TouchControl, Shape>,
) {
    val abSpot: Circle? = abSpotOf(controls[TouchControl.A], controls[TouchControl.B])
}

/** The edge gap under which A and B still share a spot, as a fraction of their mean radius. */
private const val AB_MAX_GAP_RATIO = 0.75f

private fun abSpotOf(
    a: Shape?,
    b: Shape?,
): Circle? {
    if (a == null || b == null) {
        return null
    }
    val radius = (a.bounds.width + b.bounds.width) / 4
    val gap = hypot(a.center.x - b.center.x, a.center.y - b.center.y) - 2 * radius
    if (gap > radius * AB_MAX_GAP_RATIO) {
        return null
    }
    val middle = Point((a.center.x + b.center.x) / 2, (a.center.y + b.center.y) / 2)
    return Circle(middle, radius * AB_ZONE_RADIUS / (AB_DIAMETER / 2))
}

/** Whether the pad has the shoulder buttons: without them the stack has no top row. */
private fun hasShoulders(pad: List<TouchControl.Default>): Boolean = TouchControl.L in pad

/** Whether the pad has a second row of shoulders above L and R: R2, or L2 beside R (the Nintendo 64 Z). */
private fun hasTwoShoulderRows(pad: List<TouchControl.Default>): Boolean =
    TouchControl.R2 in pad || (TouchControl.L2 in pad && TouchControl.R in pad)

/**
 * Whether the pad has a row above the face buttons: a second cross (Y, X or C pad), or a stick, which takes the D-pad's
 * place and sends the D-pad up to that row at the cross size.
 */
private fun hasUpperRow(pad: List<TouchControl.Default>): Boolean =
    TouchControl.Ypad in pad || TouchControl.Xpad in pad || TouchControl.Cpad in pad || TouchControl.LeftStick in pad

/** Whether the face buttons are the four of a diamond (X top, Y left, A right, B bottom) rather than A and B. */
private fun hasDiamond(pad: List<TouchControl.Default>): Boolean = TouchControl.X in pad

/** Whether the face buttons are the three of the Mega Drive in a row (Y, B, A from the left). */
private fun hasFaceButtonRow(pad: List<TouchControl.Default>): Boolean =
    TouchControl.Y in pad && TouchControl.B in pad && TouchControl.A in pad && !hasDiamond(pad)

/** The height of the row the D-pad and the face buttons need at scale 1. */
private fun faceHeight(pad: List<TouchControl.Default>): Float {
    if (hasDiamond(pad)) {
        return diamondSide(1f)
    }
    return DPAD_SIZE
}

/** The width of the column the D-pad and the face buttons need at scale 1. */
private fun faceExtent(pad: List<TouchControl.Default>): Float = maxOf(faceHeight(pad), faceSide(1f, pad))

/** The height of the stack at scale 1: shoulders (one or two rows), the row above the face buttons (if any), D-pad or stick and face buttons, then Start and Select. */
private fun stackHeight(pad: List<TouchControl.Default>): Float {
    var height = faceHeight(pad) + ROW_GAP + PILL_HEIGHT
    if (hasUpperRow(pad)) {
        height += YPAD_SIZE + ROW_GAP
    }
    if (hasShoulders(pad)) {
        height += SHOULDER_HEIGHT + ROW_GAP
    }
    if (hasTwoShoulderRows(pad)) {
        height += SHOULDER_HEIGHT + ROW_GAP
    }
    return height
}

/** The side of the square holding the face buttons. */
private fun faceSide(
    scale: Float,
    pad: List<TouchControl.Default>,
): Float {
    if (hasDiamond(pad)) {
        return diamondSide(scale)
    }
    if (hasFaceButtonRow(pad)) {
        return rowSide(scale)
    }
    return abSide(scale)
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
 * Only the controls of [pad] are placed. A pad without L and R has no top row in the stack, so the controls can be
 * larger; with X and Y the face buttons form a diamond (X top, Y left, A right, B bottom) in a wider column, which
 * keeps A and B adjacent, so they keep their shared spot; with Y but no X they form a row of three (Y, B, A) level with the D-pad. The scale also stops shrinking the D-pad and the face
 * buttons apart in a narrow portrait screen.
 *
 * Whenever the unclamped scale is under 0.75 the controls stop shrinking at 0.75 and [TouchPlacement.overlapsPicture]
 * is true.
 */
fun splitScreen(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    if (content.width > content.height) {
        return splitLandscape(content, insets, layout, pad)
    }
    return splitPortrait(content, insets, layout, pad)
}

private fun splitPortrait(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    val bottom = content.height - MARGIN - insets.bottom
    val aspect = layout.pictureAspect
    if (aspect == null) {
        val picture = Rect(0f, 0f, content.width, bottom - stackHeight(pad) * MIN_SCALE)
        return portraitControls(picture, MIN_SCALE, content, insets, bottom, pad)
    }
    var pictureHeight = content.width / aspect
    if (layout.keepClear) {
        pictureHeight = minOf(pictureHeight, bottom - stackHeight(pad) * MIN_SCALE)
    }
    val pictureWidth = pictureHeight * aspect
    val pictureLeft = (content.width - pictureWidth) / 2
    val picture = Rect(pictureLeft, 0f, pictureLeft + pictureWidth, pictureHeight)
    return portraitControls(picture, (bottom - picture.bottom) / stackHeight(pad), content, insets, bottom, pad)
}

private fun portraitControls(
    picture: Rect,
    wanted: Float,
    content: ContentSize,
    insets: Insets,
    bottom: Float,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    val left = MARGIN + insets.left
    val right = content.width - MARGIN - insets.right
    // The D-pad and the face buttons share the width: shrink them before they would touch.
    var gap = 0f
    if (hasFaceButtonRow(pad)) {
        // The row is level with the D-pad: they would touch without a gap.
        gap = COLUMN_GAP
    }
    val widthScale = (right - left - gap) / (DPAD_SIZE + faceSide(1f, pad))
    val scale = minOf(wanted, widthScale).coerceIn(MIN_SCALE, MAX_SCALE)
    val pillOffset = (PILL_GAP / 2 + PILL_WIDTH / 2) * scale
    val columns =
        Columns(
            l = left + SHOULDER_WIDTH / 2 * scale,
            dpad = left + DPAD_SIZE / 2 * scale,
            select = content.width / 2 - pillOffset,
            start = content.width / 2 + pillOffset,
            r = right - SHOULDER_WIDTH / 2 * scale,
            ab = right - faceSide(scale, pad) / 2,
        )
    val top = minOf(picture.bottom, bottom - stackHeight(pad) * scale)
    return place(picture, scale, false, wanted < MIN_SCALE, columns, top, bottom, pad)
}

private fun splitLandscape(
    content: ContentSize,
    insets: Insets,
    layout: TouchLayout,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    val left = MARGIN + insets.left
    val right = content.width - MARGIN - insets.right
    val top = MARGIN + insets.top
    val bottom = content.height - MARGIN - insets.bottom
    val heightScale = (bottom - top) / stackHeight(pad)
    val aspect = layout.pictureAspect
    if (aspect == null) {
        val side = faceExtent(pad) * MIN_SCALE + COLUMN_GAP
        val picture = Rect(left + side, 0f, right - side, content.height)
        return landscapeControls(picture, minOf(MIN_SCALE, heightScale), left, right, top, bottom, pad)
    }
    var pictureWidth = minOf(content.width, content.height * aspect)
    if (hasFaceButtonRow(pad)) {
        // shortcut: only the row pad narrows the picture, the others keep overlapping it; upgrade if they should too.
        // Without room the picture keeps its size and the controls overlap it, like the other pads.
        val room = minOf(content.width / 2 - left, right - content.width / 2) - faceExtent(pad) * MIN_SCALE - COLUMN_GAP
        if (room > 0f) {
            pictureWidth = minOf(pictureWidth, 2 * room)
        }
    }
    val pictureHeight = pictureWidth / aspect
    val pictureLeft = (content.width - pictureWidth) / 2
    val pictureTop = (content.height - pictureHeight) / 2
    val picture = Rect(pictureLeft, pictureTop, pictureLeft + pictureWidth, pictureTop + pictureHeight)
    val columnWidth = minOf(picture.left - left, right - picture.right) - COLUMN_GAP
    return landscapeControls(picture, minOf(columnWidth / faceExtent(pad), heightScale), left, right, top, bottom, pad)
}

private fun landscapeControls(
    picture: Rect,
    wanted: Float,
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    val scale = wanted.coerceIn(MIN_SCALE, MAX_SCALE)
    val leftColumn = left + faceExtent(pad) / 2 * scale
    val rightColumn = right - faceExtent(pad) / 2 * scale
    val columns = Columns(leftColumn, leftColumn, leftColumn, rightColumn, rightColumn, rightColumn)
    return place(picture, scale, true, wanted < MIN_SCALE, columns, top, bottom, pad)
}

/** The A and B bounding square: their centres are a diagonal apart, [AB_EDGE_GAP] between their edges. */
private fun abSide(scale: Float): Float = (abOffset(scale) + AB_DIAMETER * scale)

private fun abOffset(scale: Float): Float = (AB_DIAMETER + AB_EDGE_GAP) * scale / sqrt(2f)

/** The diamond's bounding square: its buttons' centres are [abOffset] from the middle, [AB_EDGE_GAP] between edges. */
private fun diamondSide(scale: Float): Float = 2 * abOffset(scale) + AB_DIAMETER * scale

/** The width of the three Mega Drive buttons in a row, [AB_EDGE_GAP] between their edges. */
private fun rowSide(scale: Float): Float = (3 * AB_DIAMETER + 2 * AB_EDGE_GAP) * scale

/** Where each face button sits from the middle of the face buttons' square. */
private fun faceOffsets(
    scale: Float,
    pad: List<TouchControl.Default>,
): Map<TouchControl.Default, Point> {
    val offset = abOffset(scale)
    if (hasDiamond(pad)) {
        return mapOf(
            TouchControl.A to Point(offset, 0f),
            TouchControl.B to Point(0f, offset),
            TouchControl.X to Point(0f, -offset),
            TouchControl.Y to Point(-offset, 0f),
        )
    }
    if (hasFaceButtonRow(pad)) {
        val step = (AB_DIAMETER + AB_EDGE_GAP) * scale
        // The row is level with the D-pad, not centred in the (wider) square it is measured by.
        val down = rowSide(scale) / 2 - DPAD_SIZE / 2 * scale
        return mapOf(
            TouchControl.Y to Point(-step, down),
            TouchControl.B to Point(0f, down),
            TouchControl.A to Point(step, down),
        )
    }
    val half = offset / 2
    if (TouchControl.Y in pad) {
        // The Nintendo 64's two buttons (its A is the pad's B, its B the pad's Y) sit as the A and B of a two button pad.
        return mapOf(
            TouchControl.B to Point(half, -half),
            TouchControl.Y to Point(-half, half),
        )
    }
    return mapOf(
        TouchControl.A to Point(half, -half),
        TouchControl.B to Point(-half, half),
        TouchControl.RoundL to Point(half, -half),
        TouchControl.RoundR to Point(-half, half),
    )
}

/** A stick takes the D-pad's place at the bottom and sends the D-pad to the row above it. */
private fun dpadCenter(
    columns: Columns,
    rowBottom: Float,
    crossMiddle: Float,
    scale: Float,
    pad: List<TouchControl.Default>,
): Point {
    if (TouchControl.LeftStick in pad) {
        return Point(columns.dpad, crossMiddle)
    }
    return Point(columns.dpad, rowBottom - DPAD_SIZE / 2 * scale)
}

/** The size of [control] as a factor of its nominal size: the D-pad above a stick and the right stick are as small as a cross. */
private fun sizeOf(
    control: TouchControl.Default,
    scale: Float,
    pad: List<TouchControl.Default>,
): Float {
    val crossSized = control == TouchControl.Dpad || control == TouchControl.RightStick
    if (crossSized && TouchControl.LeftStick in pad) {
        return scale * YPAD_SIZE / DPAD_SIZE
    }
    return scale
}

private fun place(
    picture: Rect,
    scale: Float,
    landscape: Boolean,
    overlapsPicture: Boolean,
    columns: Columns,
    top: Float,
    bottom: Float,
    pad: List<TouchControl.Default>,
): TouchPlacement {
    val pillTop = bottom - PILL_HEIGHT * scale
    val rowBottom = pillTop - ROW_GAP * scale
    val abCenter = Point(columns.ab, rowBottom - faceSide(scale, pad) / 2)
    val firstShoulderMiddle = top + SHOULDER_HEIGHT * scale / 2
    var shoulderMiddle = firstShoulderMiddle
    var l2 = Point(columns.r, shoulderMiddle)
    var shoulderRows = 0
    if (hasShoulders(pad)) {
        shoulderRows = 1
    }
    if (hasTwoShoulderRows(pad)) {
        shoulderMiddle += (SHOULDER_HEIGHT + ROW_GAP) * scale
        l2 = Point(columns.l, firstShoulderMiddle)
        shoulderRows = 2
    }
    val crossMiddle = top + shoulderRows * (SHOULDER_HEIGHT + ROW_GAP) * scale + YPAD_SIZE * scale / 2
    val pillMiddle = pillTop + PILL_HEIGHT * scale / 2
    val faces = faceOffsets(scale, pad).mapValues { (_, offset) -> Point(abCenter.x + offset.x, abCenter.y + offset.y) }
    val centers: Map<TouchControl.Default, Point> =
        faces +
            mapOf(
                TouchControl.Dpad to dpadCenter(columns, rowBottom, crossMiddle, scale, pad),
                TouchControl.LeftStick to Point(columns.dpad, rowBottom - DPAD_SIZE / 2 * scale),
                TouchControl.RightStick to Point(columns.ab, crossMiddle),
                TouchControl.L to Point(columns.l, shoulderMiddle),
                TouchControl.R to Point(columns.r, shoulderMiddle),
                TouchControl.L2 to l2,
                TouchControl.R2 to Point(columns.r, firstShoulderMiddle),
                TouchControl.Ypad to Point(columns.ab, crossMiddle),
                TouchControl.Xpad to Point(columns.ab, crossMiddle),
                TouchControl.Cpad to Point(columns.ab, crossMiddle),
                TouchControl.Start to Point(columns.start, pillMiddle),
                TouchControl.Select to Point(columns.select, pillMiddle),
            )
    val controls: Map<TouchControl, Shape> =
        pad.associate { control ->
            val size = sizeOf(control, scale, pad)
            control to control.shapeAround(centers.getValue(control), size)
        }
    return TouchPlacement(
        picture = picture,
        scale = scale,
        landscape = landscape,
        overlapsPicture = overlapsPicture,
        controls = controls,
    )
}
