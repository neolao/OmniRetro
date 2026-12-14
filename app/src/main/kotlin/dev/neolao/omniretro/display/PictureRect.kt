package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize
import kotlin.math.roundToInt

/** A size in pixels. */
data class PixelSize(
    val width: Int,
    val height: Int,
)

/**
 * A picture's place in pixels: from the slot's top left corner when [pictureRect] returns it, from the screen's top
 * left corner in [PictureLayout.rect].
 */
data class PictureRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

/** A slot in dp on the screen: where its top left corner is and how big it is. */
data class SlotDp(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * The part of [slot] between the side bands of [settings] on a screen [contentWidth] dp wide: each band is its
 * percentage of that width. A band only takes room away from [slot]; in portrait, or with the bands off, [slot] is
 * returned as it is.
 */
fun bandedSlot(
    slot: SlotDp,
    contentWidth: Float,
    landscape: Boolean,
    settings: DisplaySettings,
): SlotDp {
    if (!landscape || !settings.sideBands) {
        return slot
    }
    val band = contentWidth * settings.sideBandWidth / 100f
    val left = maxOf(slot.left, band)
    val right = minOf(slot.left + slot.width, contentWidth - band)
    return slot.copy(left = left, width = right - left)
}

/**
 * The slot of the picture on a [contentWidth] by [contentHeight] dp screen: with touch controls shown, [controlsSlot]
 * narrowed to the room between the side bands (landscape only), and in landscape stretched to the whole content
 * height when the picture is not centred, so that it can reach the top or the bottom; without touch controls (a
 * gamepad is connected) the whole content, bands ignored.
 */
fun pictureSlot(
    touchShown: Boolean,
    controlsSlot: SlotDp,
    contentWidth: Float,
    contentHeight: Float,
    landscape: Boolean,
    settings: DisplaySettings,
): SlotDp {
    if (!touchShown) {
        return SlotDp(0f, 0f, contentWidth, contentHeight)
    }
    val banded = bandedSlot(controlsSlot, contentWidth, landscape, settings)
    if (landscape && settings.picturePosition != PicturePosition.Centred) {
        return banded.copy(top = 0f, height = contentHeight)
    }
    return banded
}

/** Where the game view goes on the screen, in pixels, and the size of the surface buffer behind it. */
data class PictureLayout(
    val rect: PictureRect,
    val buffer: PixelSize,
)

/**
 * The width over height of the picture of [aspect] for a [game]; null for Stretch, which has none. Four to three is the
 * 4:3 screen in the game's orientation: three to four for a game taller than wide.
 */
fun pictureAspect(
    aspect: AspectRatio,
    game: GameSize,
): Float? =
    when (aspect) {
        AspectRatio.Original -> game.aspect
        AspectRatio.FourThree -> fourThree(game)
        AspectRatio.SixteenNine -> 16f / 9f
        AspectRatio.Stretch -> null
    }

private fun fourThree(game: GameSize): Float {
    if (game.aspect < 1f) {
        return 3f / 4f
    }
    return 4f / 3f
}

/**
 * Where the picture of [game] goes in a slot of [slotWidth] by [slotHeight] pixels: centred horizontally (the odd
 * pixel goes to the right), and vertically at the top, the middle (the odd pixel goes to the bottom) or the bottom
 * of the slot as [DisplaySettings.picturePosition] says. A side derived from the aspect is rounded to the nearest
 * pixel.
 *
 * Without integer scaling it is the largest picture of the chosen aspect that fits, or the whole slot for Stretch.
 * With integer scaling the picture is a whole multiple of the game's size, on the width in portrait and on the
 * height in landscape, the largest that fits; the other side follows the aspect (the slot's side for Stretch). When
 * not even one multiple fits, it is the plain fit.
 */
fun pictureRect(
    slotWidth: Int,
    slotHeight: Int,
    landscape: Boolean,
    game: GameSize,
    settings: DisplaySettings,
): PictureRect {
    val aspect = pictureAspect(settings.aspect, game)
    if (settings.integerScaling) {
        val size = integerSize(slotWidth, slotHeight, landscape, game, aspect)
        if (size != null) {
            return placed(slotWidth, slotHeight, size, settings.picturePosition)
        }
    }
    return placed(slotWidth, slotHeight, fitSize(slotWidth, slotHeight, aspect), settings.picturePosition)
}

private fun fitSize(
    slotWidth: Int,
    slotHeight: Int,
    aspect: Float?,
): PixelSize {
    if (aspect == null) {
        return PixelSize(slotWidth, slotHeight)
    }
    val height = (slotWidth / aspect).roundToInt()
    if (height <= slotHeight) {
        return PixelSize(slotWidth, height)
    }
    return PixelSize(minOf(slotWidth, (slotHeight * aspect).roundToInt()), slotHeight)
}

private fun integerSize(
    slotWidth: Int,
    slotHeight: Int,
    landscape: Boolean,
    game: GameSize,
    aspect: Float?,
): PixelSize? {
    var multiple = if (landscape) slotHeight / game.height else slotWidth / game.width
    while (multiple >= 1) {
        val size = multipleSize(multiple, slotWidth, slotHeight, landscape, game, aspect)
        if (size.width <= slotWidth && size.height <= slotHeight) {
            return size
        }
        multiple--
    }
    return null
}

private fun multipleSize(
    multiple: Int,
    slotWidth: Int,
    slotHeight: Int,
    landscape: Boolean,
    game: GameSize,
    aspect: Float?,
): PixelSize {
    if (landscape) {
        val height = multiple * game.height
        val width = if (aspect == null) slotWidth else (height * aspect).roundToInt()
        return PixelSize(width, height)
    }
    val width = multiple * game.width
    val height = if (aspect == null) slotHeight else (width / aspect).roundToInt()
    return PixelSize(width, height)
}

private fun placed(
    slotWidth: Int,
    slotHeight: Int,
    size: PixelSize,
    position: PicturePosition,
): PictureRect {
    val room = slotHeight - size.height
    val top =
        when (position) {
            PicturePosition.Centred -> room / 2
            PicturePosition.Top -> 0
            PicturePosition.Bottom -> room
        }
    return PictureRect((slotWidth - size.width) / 2, top, size.width, size.height)
}

/**
 * The size of the surface buffer behind a view of [viewWidth] by [viewHeight] pixels, so that the core keeps its own
 * aspect and the compositor stretches the buffer to the view. The view's width gives the scale in portrait and its
 * height in landscape; the other side follows the core's aspect, rounded to the nearest pixel.
 */
fun surfaceBufferSize(
    viewWidth: Int,
    viewHeight: Int,
    landscape: Boolean,
    game: GameSize,
): PixelSize {
    if (landscape) {
        return PixelSize((viewHeight * game.aspect).roundToInt(), viewHeight)
    }
    return PixelSize(viewWidth, (viewWidth / game.aspect).roundToInt())
}

/**
 * The game view for the picture of [game] in [slot], on a screen of [density] pixels per dp: its place on the screen
 * (the picture's place in the slot plus the slot's offset) and its surface buffer. Each dp value is rounded to the
 * nearest pixel.
 */
fun pictureLayout(
    slot: SlotDp,
    density: Float,
    landscape: Boolean,
    game: GameSize,
    settings: DisplaySettings,
): PictureLayout {
    val inSlot =
        pictureRect(
            (slot.width * density).roundToInt(),
            (slot.height * density).roundToInt(),
            landscape,
            game,
            settings,
        )
    val rect =
        PictureRect(
            (slot.left * density).roundToInt() + inSlot.left,
            (slot.top * density).roundToInt() + inSlot.top,
            inSlot.width,
            inSlot.height,
        )
    return PictureLayout(rect, surfaceBufferSize(rect.width, rect.height, landscape, game))
}
