package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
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
}
