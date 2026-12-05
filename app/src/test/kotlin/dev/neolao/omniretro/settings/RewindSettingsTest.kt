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

    @Test
    fun `rewind takes the button fast forward shares with it`() {
        assertEquals(
            FastForwardButton.NONE,
            fastForwardButtonFor(FastForwardButton.R2, true, FastForwardButton.R2),
        )
    }

    @Test
    fun `fast forward keeps its button when the buttons differ, rewind is off or has none`() {
        assertEquals(
            FastForwardButton.R2,
            fastForwardButtonFor(FastForwardButton.R2, true, FastForwardButton.L2),
        )
        assertEquals(
            FastForwardButton.R2,
            fastForwardButtonFor(FastForwardButton.R2, false, FastForwardButton.R2),
        )
        assertEquals(
            FastForwardButton.NONE,
            fastForwardButtonFor(FastForwardButton.NONE, true, FastForwardButton.NONE),
        )
    }
}
