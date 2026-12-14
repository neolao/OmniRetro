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

    private val bandsOn = DisplaySettings.DEFAULT.copy(sideBands = true, sideBandWidth = 15)
    private val content = SlotDp(0f, 0f, 915f, 412f)

    @Test
    fun `bands of 15 percent leave the room between them in landscape`() {
        assertEquals(SlotDp(137.25f, 0f, 640.5f, 412f), bandedSlot(content, 915f, true, bandsOn))
    }

    @Test
    fun `bands of 30 percent leave 40 percent of the width`() {
        val slot = bandedSlot(content, 915f, true, bandsOn.copy(sideBandWidth = 30))

        assertEquals(SlotDp(274.5f, 0f, 366f, 412f), slot)
    }

    @Test
    fun `bands never widen a slot that is already narrower`() {
        val gba = SlotDp(148.5f, 0f, 618f, 412f)

        assertEquals(gba, bandedSlot(gba, 915f, true, bandsOn.copy(sideBandWidth = 5)))
    }

    @Test
    fun `bands wider than one side of the slot only take that side`() {
        val shifted = SlotDp(100f, 0f, 600f, 412f)

        assertEquals(SlotDp(137.25f, 0f, 562.75f, 412f), bandedSlot(shifted, 915f, true, bandsOn))
    }

    @Test
    fun `portrait ignores the bands`() {
        assertEquals(content, bandedSlot(content, 915f, false, bandsOn))
    }

    @Test
    fun `bands off leave the slot as it is`() {
        assertEquals(content, bandedSlot(content, 915f, true, bandsOn.copy(sideBands = false)))
    }

    @Test
    fun `the picture keeps its aspect between the bands`() {
        val ds = GameSize(512, 192)
        val slot = bandedSlot(content, 915f, true, bandsOn)

        val layout = pictureLayout(slot, 1f, true, ds, bandsOn)

        assertEquals(PictureRect(137, 86, 641, 240), layout.rect)
    }

    @Test
    fun `integer scaling still applies between the bands`() {
        val slot = bandedSlot(content, 915f, true, bandsOn.copy(sideBandWidth = 30, integerScaling = true))

        val layout = pictureLayout(slot, 1f, true, GBA, bandsOn.copy(sideBandWidth = 30, integerScaling = true))

        assertEquals(PictureRect(338, 126, 240, 160), layout.rect)
    }

    @Test
    fun `a gamepad gets the whole content even with bands on`() {
        val controls = SlotDp(148.5f, 0f, 618f, 412f)

        assertEquals(content, pictureSlot(false, controls, 915f, 412f, true, bandsOn))
    }

    @Test
    fun `touch controls shown give the banded slot`() {
        assertEquals(SlotDp(137.25f, 0f, 640.5f, 412f), pictureSlot(true, content, 915f, 412f, true, bandsOn))
    }

    @Test
    fun `touch controls shown without bands give the controls slot`() {
        val controls = SlotDp(148.5f, 0f, 618f, 412f)

        assertEquals(controls, pictureSlot(true, controls, 915f, 412f, true, bandsOn.copy(sideBands = false)))
    }

    private val top =
        DisplaySettings.DEFAULT.copy(
            aspect = AspectRatio.FourThree,
            picturePosition = PicturePosition.Top,
        )
    private val bottom = top.copy(picturePosition = PicturePosition.Bottom)
    private val centred = top.copy(picturePosition = PicturePosition.Centred)

    @Test
    fun `centred keeps the picture in the middle of the slot`() {
        assertEquals(PictureRect(0, 25, 1000, 750), pictureRect(1000, 800, false, GBA, centred))
    }

    @Test
    fun `top puts the picture against the top of the slot with the same size`() {
        assertEquals(PictureRect(0, 0, 1000, 750), pictureRect(1000, 800, false, GBA, top))
    }

    @Test
    fun `bottom puts the picture against the bottom of the slot with the same size`() {
        assertEquals(PictureRect(0, 50, 1000, 750), pictureRect(1000, 800, false, GBA, bottom))
    }

    @Test
    fun `the position moves the picture only vertically`() {
        val integer = bottom.copy(integerScaling = true)

        assertEquals(PictureRect(20, 80, 960, 720), pictureRect(1000, 800, false, GBA, integer))
        assertEquals(
            PictureRect(20, 40, 960, 720),
            pictureRect(1000, 800, false, GBA, integer.copy(picturePosition = PicturePosition.Centred)),
        )
    }

    @Test
    fun `top with integer scaling in portrait keeps the whole multiple`() {
        val settings = top.copy(integerScaling = true)

        assertEquals(
            PictureRect(20, 0, 960, 720),
            pictureRect(1000, 800, false, GBA, settings.copy(aspect = AspectRatio.FourThree)),
        )
    }

    @Test
    fun `a picture that fills the slot does not move`() {
        assertEquals(
            PictureRect(0, 0, 1000, 800),
            pictureRect(1000, 800, false, GBA, top.copy(aspect = AspectRatio.Stretch)),
        )
    }

    @Test
    fun `landscape with touch controls and a position takes the whole content height keeping the bands`() {
        val controls = SlotDp(148.5f, 20f, 618f, 372f)

        assertEquals(
            SlotDp(137.25f, 0f, 640.5f, 412f),
            pictureSlot(
                true,
                controls.copy(left = 0f, width = 915f),
                915f,
                412f,
                true,
                bandsOn.copy(picturePosition = PicturePosition.Top),
            ),
        )
        assertEquals(
            SlotDp(148.5f, 0f, 618f, 412f),
            pictureSlot(
                true,
                controls,
                915f,
                412f,
                true,
                DisplaySettings.DEFAULT.copy(picturePosition = PicturePosition.Bottom),
            ),
        )
    }

    @Test
    fun `portrait with a position keeps the controls slot`() {
        val controls = SlotDp(0f, 0f, 412f, 500f)

        assertEquals(
            controls,
            pictureSlot(
                true,
                controls,
                412f,
                915f,
                false,
                DisplaySettings.DEFAULT.copy(picturePosition = PicturePosition.Bottom),
            ),
        )
    }

    @Test
    fun `landscape centred keeps the controls slot exactly`() {
        val controls = SlotDp(148.5f, 20f, 618f, 372f)

        assertEquals(controls, pictureSlot(true, controls, 915f, 412f, true, DisplaySettings.DEFAULT))
    }

    @Test
    fun `a gamepad gets the whole content with a position`() {
        val controls = SlotDp(148.5f, 20f, 618f, 372f)

        assertEquals(
            content,
            pictureSlot(
                false,
                controls,
                915f,
                412f,
                true,
                DisplaySettings.DEFAULT.copy(picturePosition = PicturePosition.Top),
            ),
        )
    }

    @Test
    fun `four to three is three to four for a game taller than wide`() {
        assertEquals(0.75f, pictureAspect(AspectRatio.FourThree, GameSize(224, 256))!!, 0.0001f)
    }

    @Test
    fun `four to three stays four to three for a game wider than tall`() {
        assertEquals(4f / 3f, pictureAspect(AspectRatio.FourThree, GameSize(384, 224))!!, 0.0001f)
    }

    @Test
    fun `original keeps the core aspect of a tall game`() {
        assertEquals(224f / 256f, pictureAspect(AspectRatio.Original, GameSize(224, 256))!!, 0.0001f)
    }

    @Test
    fun `a tall game at four to three is taller than wide in a portrait slot`() {
        val rect = pictureRect(900, 1600, false, GameSize(224, 256), settings(AspectRatio.FourThree, false))

        assertEquals(PictureRect(0, 200, 900, 1200), rect)
    }
}
