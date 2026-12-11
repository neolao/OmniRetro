package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class FastForwardSettingsTest {
    @Test
    fun `reads a missing or unknown speed as times two`() {
        assertEquals(FastForwardSpeed.X2, fastForwardSpeedOf(null))
        assertEquals(FastForwardSpeed.X2, fastForwardSpeedOf("9"))
    }

    @Test
    fun `reads back each stored speed`() {
        for (speed in FastForwardSpeed.entries) {
            assertEquals(speed, fastForwardSpeedOf(speed.id))
        }
        assertEquals(listOf(2, 3, 4), FastForwardSpeed.entries.map { it.factor })
    }

    @Test
    fun `reads a missing or unknown button as right trigger`() {
        assertEquals(FastForwardButton.R2, fastForwardButtonOf(null))
        assertEquals(FastForwardButton.R2, fastForwardButtonOf("x"))
    }

    @Test
    fun `reads back each stored button`() {
        for (button in FastForwardButton.entries) {
            assertEquals(button, fastForwardButtonOf(button.id))
        }
    }
}
