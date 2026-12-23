package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `atari systems name their buttons as the consoles do`() {
        assertEquals("Fire", buttonLabel("atari2600", PadButton.B))
        assertEquals("Reset", buttonLabel("atari2600", PadButton.Start))
        assertEquals("Diff A", buttonLabel("atari2600", PadButton.L))
        assertEquals("Diff B", buttonLabel("atari2600", PadButton.L2))
        assertEquals("L2", buttonLabel("snes", PadButton.L2))
        assertEquals("1", buttonLabel("atari7800", PadButton.B))
        assertEquals("2", buttonLabel("atari7800", PadButton.A))
        assertEquals("Pause", buttonLabel("atari7800", PadButton.Start))
        assertEquals("Option 1", buttonLabel("lynx", PadButton.L))
        assertEquals("Option 2", buttonLabel("lynx", PadButton.R))
        assertEquals("Pause", buttonLabel("lynx", PadButton.Start))
        assertEquals("Select", buttonLabel("atari2600", PadButton.Select))
        assertEquals("A", buttonLabel("lynx", PadButton.A))
    }

    @Test
    fun `the pc engine names its buttons I, II and Run`() {
        assertEquals("I", buttonLabel("pce", PadButton.A))
        assertEquals("II", buttonLabel("pce", PadButton.B))
        assertEquals("Run", buttonLabel("pce", PadButton.Start))
        assertEquals("Select", buttonLabel("pce", PadButton.Select))
    }

    @Test
    fun `the neo geo pocket shows the RetroPad B and A as A and B and Start as Option`() {
        for (system in listOf("ngp", "ngc")) {
            assertEquals(system, "A", buttonLabel(system, PadButton.B))
            assertEquals(system, "B", buttonLabel(system, PadButton.A))
            assertEquals(system, "Option", buttonLabel(system, PadButton.Start))
        }
    }

    @Test
    fun `the horizontal wonderswan names the Y pad arms Y1 to Y4 and keeps A and B`() {
        for (system in listOf("ws", "wsc")) {
            assertEquals(system, "Y1", buttonLabel(system, PadButton.R2))
            assertEquals(system, "Y2", buttonLabel(system, PadButton.R))
            assertEquals(system, "Y3", buttonLabel(system, PadButton.L2))
            assertEquals(system, "Y4", buttonLabel(system, PadButton.L))
            assertEquals(system, "A", buttonLabel(system, PadButton.A))
            assertNull(system, ownLabel(system, PadButton.A))
            assertNull(system, ownLabelOf(TouchControl.Ypad, system))
        }
    }

    @Test
    fun `the vertical wonderswan names the X pad arms X1 to X4 and the L and R buttons A and B`() {
        for (system in listOf("ws_vertical", "wsc_vertical")) {
            assertEquals(system, "X1", buttonLabel(system, PadButton.Y))
            assertEquals(system, "X2", buttonLabel(system, PadButton.X))
            assertEquals(system, "X3", buttonLabel(system, PadButton.A))
            assertEquals(system, "X4", buttonLabel(system, PadButton.B))
            assertEquals(system, "A", ownLabelOf(TouchControl.RoundL, system))
            assertEquals(system, "B", ownLabelOf(TouchControl.RoundR, system))
            assertNull(system, ownLabelOf(TouchControl.Xpad, system))
        }
    }

    @Test
    fun `the gamepad shows both names of a wonderswan button used by both pads`() {
        assertEquals(listOf("Y4", "A"), buttonNames("ws", PadButton.L))
        assertEquals(listOf("Y2", "B"), buttonNames("wsc", PadButton.R))
        assertEquals(listOf("A", "X3"), buttonNames("ws", PadButton.A))
        assertEquals(listOf("B", "X4"), buttonNames("ws", PadButton.B))
    }

    @Test
    fun `the gamepad shows one name for a wonderswan button used by one pad or named the same`() {
        assertEquals(listOf("Y1"), buttonNames("ws", PadButton.R2))
        assertEquals(listOf("Y3"), buttonNames("ws", PadButton.L2))
        assertEquals(listOf("X1"), buttonNames("ws", PadButton.Y))
        assertEquals(listOf("X2"), buttonNames("wsc", PadButton.X))
        assertEquals(listOf("Start"), buttonNames("ws", PadButton.Start))
    }

    @Test
    fun `the gamepad shows the one name of a button of any other console`() {
        assertEquals(listOf("A"), buttonNames("gba", PadButton.A))
        assertEquals(listOf("A"), buttonNames("md", PadButton.Y))
        assertEquals(listOf("Fire"), buttonNames("atari2600", PadButton.B))
        assertEquals(listOf("A"), buttonNames("unknown", PadButton.A))
    }

    @Test
    fun `a control is described by the label of its single button when it has one of its own`() {
        assertEquals("Diff B", ownLabelOf(TouchControl.L2, "atari2600"))
        assertEquals("Reset", ownLabelOf(TouchControl.Start, "atari2600"))
        assertEquals("Option 1", ownLabelOf(TouchControl.L, "lynx"))
        assertEquals("C", ownLabelOf(TouchControl.A, "md"))
    }

    @Test
    fun `a control with no label of its own, a combination or an action has no own label`() {
        assertNull(ownLabelOf(TouchControl.A, "gba"))
        assertNull(ownLabelOf(TouchControl.Start, "md"))
        assertNull(ownLabelOf(TouchControl.Dpad, "atari2600"))
        assertNull(ownLabelOf(TouchControl.Combo(1, setOf(PadButton.A, PadButton.B)), "md"))
        assertNull(ownLabelOf(TouchControl.Action(1, TouchAction.Menu), "md"))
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
            assertTrue("$system is not a known pad", system in KNOWN_PADS)
            for (button in labels.keys) {
                assertTrue("$system has no $button button", padOf(system).orEmpty().any { button in it.buttons })
            }
        }
    }

    @Test
    fun `a console label of Start or Select replaces the generic text, other consoles have none`() {
        assertEquals("Pause", ownLabel("lynx", PadButton.Start))
        assertEquals("Reset", ownLabel("atari2600", PadButton.Start))
        assertEquals(null, ownLabel("gba", PadButton.Start))
        assertEquals(null, ownLabel("lynx", PadButton.Select))
    }

    @Test
    fun `arcade pads number the six face buttons and name Select Coin`() {
        for (padId in listOf("arcade", "arcade_vertical")) {
            val labels = listOf(PadButton.B, PadButton.A, PadButton.Y, PadButton.X, PadButton.L, PadButton.R)
            assertEquals(padId, listOf("1", "2", "3", "4", "5", "6"), labels.map { buttonLabel(padId, it) })
            assertEquals(padId, "Coin", buttonLabel(padId, PadButton.Select))
            assertEquals(padId, "Start", buttonLabel(padId, PadButton.Start))
        }
        assertEquals(listOf("1"), buttonNames("arcade", PadButton.B))
    }

    @Test
    fun `the playstation shows its face and shoulder buttons by their symbols`() {
        assertEquals("\u2715", buttonLabel("psx", PadButton.B))
        assertEquals("\u25CB", buttonLabel("psx", PadButton.A))
        assertEquals("\u25A1", buttonLabel("psx", PadButton.Y))
        assertEquals("\u25B3", buttonLabel("psx", PadButton.X))
        assertEquals("L1", buttonLabel("psx", PadButton.L))
        assertEquals("R1", buttonLabel("psx", PadButton.R))
        assertEquals("L2", buttonLabel("psx", PadButton.L2))
        assertEquals("R2", buttonLabel("psx", PadButton.R2))
    }

    @Test
    fun `the pc engine cd shows the pc engine labels`() {
        for (button in listOf(PadButton.A, PadButton.B, PadButton.Start, PadButton.Select)) {
            assertEquals(button.name, buttonLabel("pce", button), buttonLabel("pcecd", button))
        }
        assertEquals("Run", buttonLabel("pcecd", PadButton.Start))
    }

    @Test
    fun `the sega cd shows the mega drive labels`() {
        assertEquals("A", buttonLabel("segacd", PadButton.Y))
        assertEquals("B", buttonLabel("segacd", PadButton.B))
        assertEquals("C", buttonLabel("segacd", PadButton.A))
    }

    @Test
    fun `the nintendo 64 shows A, B, Z and the C arms`() {
        assertEquals("A", buttonLabel("n64", PadButton.B))
        assertEquals("B", buttonLabel("n64", PadButton.Y))
        assertEquals("Z", buttonLabel("n64", PadButton.L2))
        for (arm in listOf(
            PadButton.RightStickUp,
            PadButton.RightStickDown,
            PadButton.RightStickLeft,
            PadButton.RightStickRight,
        )) {
            assertEquals("C", buttonLabel("n64", arm))
        }
    }

    @Test
    fun `the psp shows the playstation symbols and plain L and R`() {
        assertEquals("\u2715", buttonLabel("psp", PadButton.B))
        assertEquals("\u25CB", buttonLabel("psp", PadButton.A))
        assertEquals("\u25A1", buttonLabel("psp", PadButton.Y))
        assertEquals("\u25B3", buttonLabel("psp", PadButton.X))
        assertEquals("L", buttonLabel("psp", PadButton.L))
        assertEquals("R", buttonLabel("psp", PadButton.R))
    }
}
