package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class RewindSettingsTest {
    @Test
    fun `reads a missing or unknown window as ten seconds`() {
        assertEquals(RewindWindow.S10, rewindWindowOf(null))
        assertEquals(RewindWindow.S10, rewindWindowOf("99"))
    }

    @Test
    fun `reads back each stored window`() {
        for (window in RewindWindow.entries) {
            assertEquals(window, rewindWindowOf(window.id))
        }
        assertEquals(listOf(5, 10, 20), RewindWindow.entries.map { it.seconds })
    }

    @Test
    fun `reads a missing or unknown rewind button as left trigger`() {
        assertEquals(FastForwardButton.L2, rewindButtonOf(null))
        assertEquals(FastForwardButton.L2, rewindButtonOf("x"))
    }

    @Test
    fun `reads back each stored rewind button`() {
        for (button in FastForwardButton.entries) {
            assertEquals(button, rewindButtonOf(button.id))
        }
    }
}
