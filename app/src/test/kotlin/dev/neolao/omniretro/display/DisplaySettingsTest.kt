package dev.neolao.omniretro.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplaySettingsTest {
    @Test
    fun `default is the auto filter with HD off at medium quality`() {
        assertEquals(DisplaySettings(Filter.Auto, false, HdQuality.Medium), DisplaySettings.DEFAULT)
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
        val decoded = displaySettingsOf("sharp", true, "high")

        assertEquals(DisplaySettings(Filter.Sharp, true, HdQuality.High), decoded)
    }

    @Test
    fun `an unknown or missing id falls back to the default of its field`() {
        assertEquals(DisplaySettings(Filter.Auto, true, HdQuality.Medium), displaySettingsOf("blurry", true, null))
        assertEquals(
            DisplaySettings(Filter.Smooth, false, HdQuality.Medium),
            displaySettingsOf("smooth", false, "ultra"),
        )
    }
}
