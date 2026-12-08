package dev.neolao.omniretro.touch

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonLabelsTest {
    @Test
    fun `mega drive shows the RetroPad Y, B and A as A, B and C`() {
        assertEquals("A", buttonLabel("md", PadButton.Y))
        assertEquals("B", buttonLabel("md", PadButton.B))
        assertEquals("C", buttonLabel("md", PadButton.A))
    }

    @Test
    fun `master system and game gear show the RetroPad B and A as 1 and 2`() {
        for (system in listOf("sms", "gg")) {
            assertEquals(system, "1", buttonLabel(system, PadButton.B))
            assertEquals(system, "2", buttonLabel(system, PadButton.A))
        }
    }

    @Test
    fun `other systems and other buttons keep the button name`() {
        assertEquals("A", buttonLabel("gba", PadButton.A))
        assertEquals("Y", buttonLabel("snes", PadButton.Y))
        assertEquals("Start", buttonLabel("md", PadButton.Start))
        assertEquals("A", buttonLabel("unknown", PadButton.A))
    }

    @Test
    fun `every labelled system is known and every labelled button is on its pad`() {
        for ((system, labels) in BUTTON_LABELS_BY_SYSTEM) {
            assertTrue("$system is not a known system", system in KNOWN_SYSTEMS)
            for (button in labels.keys) {
                assertTrue("$system has no $button button", padOf(system).orEmpty().any { button in it.buttons })
            }
        }
    }
}
