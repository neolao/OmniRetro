package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderRowTest {
    @Test
    fun `a key moves a stepped slider by one stop`() {
        assertEquals(28f, steppedSliderValue(27f, 5f..30f, 24, 1), 0.001f)
        assertEquals(26f, steppedSliderValue(27f, 5f..30f, 24, -1), 0.001f)
    }

    @Test
    fun `a key stops at the ends of the range`() {
        assertEquals(30f, steppedSliderValue(30f, 5f..30f, 24, 1), 0.001f)
        assertEquals(5f, steppedSliderValue(5f, 5f..30f, 24, -1), 0.001f)
    }

    @Test
    fun `a key moves a continuous slider by a twentieth of its range`() {
        assertEquals(0.6f, steppedSliderValue(0.5f, 0f..2f, 0, 1), 0.001f)
        assertEquals(0.4f, steppedSliderValue(0.5f, 0f..2f, 0, -1), 0.001f)
    }
}
