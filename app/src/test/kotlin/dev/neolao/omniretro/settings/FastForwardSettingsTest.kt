package dev.neolao.omniretro.settings

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `a button matches only its own key`() {
        assertTrue(FastForwardButton.R2.matches(KeyEvent.KEYCODE_BUTTON_R2))
        assertFalse(FastForwardButton.R2.matches(KeyEvent.KEYCODE_BUTTON_L2))
        assertTrue(FastForwardButton.L2.matches(KeyEvent.KEYCODE_BUTTON_L2))
        assertFalse(FastForwardButton.L2.matches(KeyEvent.KEYCODE_BUTTON_R2))
    }

    @Test
    fun `none matches no key`() {
        assertFalse(FastForwardButton.NONE.matches(KeyEvent.KEYCODE_BUTTON_R2))
        assertFalse(FastForwardButton.NONE.matches(KeyEvent.KEYCODE_BUTTON_L2))
        assertFalse(FastForwardButton.NONE.matches(0))
    }

    @Test
    fun buttons_carry_their_trigger_axes() {
        assertEquals(listOf(18, 22), FastForwardButton.R2.axes)
        assertEquals(listOf(17, 23), FastForwardButton.L2.axes)
        assertTrue(FastForwardButton.NONE.axes.isEmpty())
    }
}
