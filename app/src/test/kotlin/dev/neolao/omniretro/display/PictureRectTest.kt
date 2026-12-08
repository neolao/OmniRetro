package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.gameSizeOf
import org.junit.Assert.assertEquals
import org.junit.Test

private val GBA = GameSize(240, 160)

private fun settings(
    aspect: AspectRatio,
    integerScaling: Boolean,
) = DisplaySettings.DEFAULT.copy(aspect = aspect, integerScaling = integerScaling)

class PictureRectTest {
    @Test
    fun `original fits the largest core aspect picture in the slot and centres it`() {
        val rect = pictureRect(1000, 1000, false, GBA, settings(AspectRatio.Original, false))

        assertEquals(PictureRect(0, 166, 1000, 667), rect)
    }

    @Test
    fun `a slot wider than the aspect is fitted by height`() {
        val rect = pictureRect(1200, 400, true, GBA, settings(AspectRatio.FourThree, false))

        assertEquals(PictureRect(333, 0, 533, 400), rect)
    }

    @Test
    fun `stretch without integer scaling is the slot`() {
        val rect = pictureRect(1080, 1300, false, GBA, settings(AspectRatio.Stretch, false))

        assertEquals(PictureRect(0, 0, 1080, 1300), rect)
    }

    @Test
    fun `portrait integer original is the largest width multiple, centred`() {
        val rect = pictureRect(1080, 1500, false, GBA, settings(AspectRatio.Original, true))

        assertEquals(PictureRect(60, 430, 960, 640), rect)
    }

    @Test
    fun `landscape integer 16 to 9 is the largest height multiple with the width rounded`() {
        val rect = pictureRect(2000, 1080, true, GBA, settings(AspectRatio.SixteenNine, true))

        assertEquals(PictureRect(146, 60, 1707, 960), rect)
    }

    @Test
    fun `integer scaling lowers the multiple until the other side fits`() {
        val rect = pictureRect(1000, 1080, true, GBA, settings(AspectRatio.SixteenNine, true))

        assertEquals(PictureRect(73, 300, 853, 480), rect)
    }

    @Test
    fun `integer scaling falls back to the plain fit when the slot is narrower than the game`() {
        val rect = pictureRect(200, 500, false, GBA, settings(AspectRatio.Original, true))

        assertEquals(PictureRect(0, 183, 200, 133), rect)
    }

    @Test
    fun `integer scaling falls back to the plain fit when even one multiple is too wide`() {
        val rect = pictureRect(250, 160, true, GBA, settings(AspectRatio.SixteenNine, true))

        assertEquals(PictureRect(0, 9, 250, 141), rect)
    }

    @Test
    fun `integer stretch in portrait is a width multiple as tall as the slot`() {
        val rect = pictureRect(1080, 1300, false, GBA, settings(AspectRatio.Stretch, true))

        assertEquals(PictureRect(60, 0, 960, 1300), rect)
    }

    @Test
    fun `integer stretch in landscape is a height multiple as wide as the slot`() {
        val rect = pictureRect(1500, 1000, true, GBA, settings(AspectRatio.Stretch, true))

        assertEquals(PictureRect(0, 20, 1500, 960), rect)
    }

    @Test
    fun `original view gets a buffer of its own size`() {
        assertEquals(PixelSize(960, 640), surfaceBufferSize(960, 640, false, GBA))
        assertEquals(PixelSize(1440, 960), surfaceBufferSize(1440, 960, true, GBA))
    }

    @Test
    fun `landscape 16 to 9 view gets the core aspect from its height`() {
        assertEquals(PixelSize(1440, 960), surfaceBufferSize(1706, 960, true, GBA))
    }

    @Test
    fun `portrait 4 to 3 view gets the core aspect from its width`() {
        assertEquals(PixelSize(960, 640), surfaceBufferSize(960, 720, false, GBA))
    }

    @Test
    fun `layout converts the slot from dp to pixels, rounding each side`() {
        val layout =
            pictureLayout(SlotDp(0f, 0f, 361f, 240f), 2.625f, false, GBA, settings(AspectRatio.Original, false))

        assertEquals(PictureRect(1, 0, 945, 630), layout.rect)
        assertEquals(PixelSize(945, 630), layout.buffer)
    }

    @Test
    fun `layout adds the slot offset to the picture place on screen`() {
        val layout =
            pictureLayout(SlotDp(8f, 100f, 360f, 240f), 2.625f, false, GBA, settings(AspectRatio.Original, false))

        assertEquals(PictureRect(21, 263, 945, 630), layout.rect)
    }

    @Test
    fun `layout in landscape scales by height and sizes the buffer from it`() {
        val layout = pictureLayout(SlotDp(0f, 0f, 640f, 360f), 1f, true, GBA, settings(AspectRatio.Original, true))

        assertEquals(PictureRect(80, 20, 480, 320), layout.rect)
        assertEquals(PixelSize(480, 320), layout.buffer)
    }

    @Test
    fun `original is 4 by 3 for the Game Gear, whose core draws wide pixels`() {
        assertEquals(4f / 3f, pictureAspect(AspectRatio.Original, gameSizeOf("gg")!!))
    }

    @Test
    fun `original keeps the size ratio for the Game Boy, Mega Drive and Master System`() {
        assertEquals(160f / 144f, pictureAspect(AspectRatio.Original, gameSizeOf("gb")!!))
        assertEquals(320f / 224f, pictureAspect(AspectRatio.Original, gameSizeOf("md")!!))
        assertEquals(256f / 192f, pictureAspect(AspectRatio.Original, gameSizeOf("sms")!!))
    }

    @Test
    fun `the Game Gear picture fills a 4 by 3 slot without a margin`() {
        val rect = pictureRect(800, 600, false, gameSizeOf("gg")!!, settings(AspectRatio.Original, false))

        assertEquals(PictureRect(0, 0, 800, 600), rect)
    }

    @Test
    fun `the Game Gear integer scale is a multiple of its height with a 4 by 3 width`() {
        val rect = pictureRect(1000, 600, true, gameSizeOf("gg")!!, settings(AspectRatio.Original, true))

        assertEquals(PictureRect(116, 12, 768, 576), rect)
    }
}
