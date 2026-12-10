package dev.neolao.omniretro.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplaySettingsTest {
    @Test
    fun `default is the auto filter, HD off at medium quality, original aspect, integer scaling off`() {
        assertEquals(
            DisplaySettings(
                Filter.Auto,
                false,
                HdQuality.Medium,
                AspectRatio.Original,
                false,
                DsScreensSetting.DEFAULT,
                false,
                15,
            ),
            DisplaySettings.DEFAULT,
        )
    }

    @Test
    fun `filter ids are the stored words`() {
        assertEquals(
            listOf("auto", "sharp", "smooth", "lcd", "crt"),
            Filter.entries.map { it.id },
        )
        assertEquals(Filter.Crt, Filter.fromId("crt"))
        assertEquals(Filter.Lcd, Filter.fromId("lcd"))
    }

    @Test
    fun `quality ids are the stored words`() {
        assertEquals(listOf("low", "medium", "high"), HdQuality.entries.map { it.id })
        assertEquals(HdQuality.High, HdQuality.fromId("high"))
    }

    @Test
    fun `an unknown or missing id is not a filter or a quality`() {
        assertNull(Filter.fromId("CRT"))
        assertNull(Filter.fromId(null))
        assertNull(HdQuality.fromId("ultra"))
        assertNull(HdQuality.fromId(null))
    }

    @Test
    fun `stored ids give back the settings`() {
        val decoded =
            displaySettingsOf("gba", "sharp", true, "high", "16:9", true, DsScreensSetting.DEFAULT, false, null, null)

        assertEquals(
            DisplaySettings(
                Filter.Sharp,
                true,
                HdQuality.High,
                AspectRatio.SixteenNine,
                true,
                DsScreensSetting.DEFAULT,
                false,
                15,
            ),
            decoded,
        )
    }

    @Test
    fun `an unknown or missing id falls back to the default of its field`() {
        assertEquals(
            DisplaySettings(
                Filter.Auto,
                true,
                HdQuality.Medium,
                AspectRatio.Original,
                false,
                DsScreensSetting.DEFAULT,
                false,
                15,
            ),
            displaySettingsOf("gba", "blurry", true, null, null, false, DsScreensSetting.DEFAULT, false, null, null),
        )
        assertEquals(
            DisplaySettings(
                Filter.Smooth,
                false,
                HdQuality.Medium,
                AspectRatio.Original,
                true,
                DsScreensSetting.DEFAULT,
                false,
                15,
            ),
            displaySettingsOf(
                "gba",
                "smooth",
                false,
                "ultra",
                "5:4",
                true,
                DsScreensSetting.DEFAULT,
                false,
                null,
                null,
            ),
        )
    }

    @Test
    fun `aspect ids are the stored words`() {
        assertEquals(listOf("original", "4:3", "16:9", "stretch"), AspectRatio.entries.map { it.id })
        assertEquals(AspectRatio.FourThree, AspectRatio.fromId("4:3"))
        assertEquals(AspectRatio.Stretch, AspectRatio.fromId("stretch"))
    }

    @Test
    fun `an unknown or missing id is not an aspect`() {
        assertNull(AspectRatio.fromId("Stretch"))
        assertNull(AspectRatio.fromId(null))
    }

    @Test
    fun `a television system is 4 to 3 by default and a handheld keeps its original shape`() {
        for (system in listOf("nes", "snes")) {
            assertEquals(AspectRatio.FourThree, defaultDisplayOf(system).aspect)
        }
        for (system in listOf("gba", "gb", "gbc")) {
            assertEquals(AspectRatio.Original, defaultDisplayOf(system).aspect)
        }
    }

    @Test
    fun `the default of a television differs from the base default only by its aspect`() {
        assertEquals(DisplaySettings.DEFAULT.copy(aspect = AspectRatio.FourThree), defaultDisplayOf("snes"))
    }

    @Test
    fun `an unknown system gets the original shape`() {
        assertEquals(DisplaySettings.DEFAULT, defaultDisplayOf("saturn"))
    }

    @Test
    fun `a missing aspect id falls back to the system default and a stored one wins`() {
        assertEquals(
            AspectRatio.FourThree,
            displaySettingsOf(
                "snes",
                null,
                false,
                null,
                null,
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                null,
            ).aspect,
        )
        assertEquals(
            AspectRatio.FourThree,
            displaySettingsOf(
                "nes",
                null,
                false,
                null,
                "5:4",
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                null,
            ).aspect,
        )
        assertEquals(
            AspectRatio.Original,
            displaySettingsOf(
                "snes",
                null,
                false,
                null,
                "original",
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                null,
            ).aspect,
        )
        assertEquals(
            AspectRatio.Original,
            displaySettingsOf("gb", null, false, null, null, false, DsScreensSetting.DEFAULT, false, null, null).aspect,
        )
    }

    @Test
    fun `stored bands give back the bands and their width`() {
        val decoded = displaySettingsOf("gba", null, false, null, null, false, DsScreensSetting.DEFAULT, true, 22, null)

        assertEquals(true, decoded.sideBands)
        assertEquals(22, decoded.sideBandWidth)
    }

    @Test
    fun `a missing band width is 15 percent`() {
        val decoded =
            displaySettingsOf("gba", null, false, null, null, false, DsScreensSetting.DEFAULT, true, null, null)

        assertEquals(15, decoded.sideBandWidth)
    }

    @Test
    fun `a band width out of 5 to 30 is brought to the nearest limit`() {
        val narrow = displaySettingsOf("gba", null, false, null, null, false, DsScreensSetting.DEFAULT, true, 3, null)
        val wide = displaySettingsOf("gba", null, false, null, null, false, DsScreensSetting.DEFAULT, true, 99, null)
        val negative =
            displaySettingsOf("gba", null, false, null, null, false, DsScreensSetting.DEFAULT, true, -4, null)

        assertEquals(5, narrow.sideBandWidth)
        assertEquals(30, wide.sideBandWidth)
        assertEquals(5, negative.sideBandWidth)
    }

    @Test
    fun `every system starts with the bands off at 15 percent`() {
        for (system in listOf("gba", "nes", "snes", "gb", "nds", "lynx", "saturn")) {
            assertEquals(false, defaultDisplayOf(system).sideBands)
            assertEquals(15, defaultDisplayOf(system).sideBandWidth)
        }
    }

    @Test
    fun `position ids are the stored words`() {
        assertEquals("centred", PicturePosition.Centred.id)
        assertEquals("top", PicturePosition.Top.id)
        assertEquals("bottom", PicturePosition.Bottom.id)
        for (position in PicturePosition.entries) {
            assertEquals(position, PicturePosition.fromId(position.id))
        }
        assertNull(PicturePosition.fromId("middle"))
        assertNull(PicturePosition.fromId(null))
    }

    @Test
    fun `a stored position is read and an unknown or missing one is centred`() {
        assertEquals(
            PicturePosition.Bottom,
            displaySettingsOf(
                "gba",
                null,
                false,
                null,
                null,
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                "bottom",
            ).picturePosition,
        )
        assertEquals(
            PicturePosition.Centred,
            displaySettingsOf(
                "gba",
                null,
                false,
                null,
                null,
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                "middle",
            ).picturePosition,
        )
        assertEquals(
            PicturePosition.Centred,
            displaySettingsOf(
                "gba",
                null,
                false,
                null,
                null,
                false,
                DsScreensSetting.DEFAULT,
                false,
                null,
                null,
            ).picturePosition,
        )
    }

    @Test
    fun `the default position is centred`() {
        assertEquals(PicturePosition.Centred, DisplaySettings.DEFAULT.picturePosition)
    }
}
