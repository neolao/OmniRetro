package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DsScreenButtonTest {
    @Test
    fun `a missing or unknown button reads as none`() {
        assertEquals(FastForwardButton.NONE, dsScreenButtonOf(null))
        assertEquals(FastForwardButton.NONE, dsScreenButtonOf("x"))
    }

    @Test
    fun `reads back each stored button`() {
        for (button in FastForwardButton.entries) {
            assertEquals(button, dsScreenButtonOf(button.id))
        }
    }

    @Test
    fun `a screen button equal to the fast forward button clashes`() {
        assertTrue(buttonsClash(FastForwardButton.R2, FastForwardButton.R2))
        assertTrue(buttonsClash(FastForwardButton.L2, FastForwardButton.L2))
    }

    @Test
    fun `different buttons do not clash`() {
        assertFalse(buttonsClash(FastForwardButton.L2, FastForwardButton.R2))
        assertFalse(buttonsClash(FastForwardButton.R2, FastForwardButton.NONE))
    }

    @Test
    fun `none never clashes`() {
        assertFalse(buttonsClash(FastForwardButton.NONE, FastForwardButton.NONE))
        assertFalse(buttonsClash(FastForwardButton.NONE, FastForwardButton.L2))
    }
}
