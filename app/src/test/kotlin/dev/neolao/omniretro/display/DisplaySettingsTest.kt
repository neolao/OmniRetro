package dev.neolao.omniretro.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplaySettingsTest {
    @Test
    fun `default is the auto filter, HD off at medium quality, original aspect, integer scaling off`() {
        assertEquals(
            DisplaySettings(Filter.Auto, false, HdQuality.Medium, AspectRatio.Original, false),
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
        val decoded = displaySettingsOf("sharp", true, "high", "16:9", true)

        assertEquals(DisplaySettings(Filter.Sharp, true, HdQuality.High, AspectRatio.SixteenNine, true), decoded)
    }

    @Test
    fun `an unknown or missing id falls back to the default of its field`() {
        assertEquals(
            DisplaySettings(Filter.Auto, true, HdQuality.Medium, AspectRatio.Original, false),
            displaySettingsOf("blurry", true, null, null, false),
        )
        assertEquals(
            DisplaySettings(Filter.Smooth, false, HdQuality.Medium, AspectRatio.Original, true),
            displaySettingsOf("smooth", false, "ultra", "5:4", true),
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
}
