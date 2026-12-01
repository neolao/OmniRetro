package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Test

class PadEventsTest {
    @Test
    fun `a newly pressed button is sent down`() {
        assertEquals(listOf(PadEvent.ButtonDown(PadButton.A)), padEvents(emptySet(), setOf(PadButton.A)))
    }

    @Test
    fun `releases come before presses when sliding from one button to another`() {
        val events = padEvents(setOf(PadButton.A), setOf(PadButton.B))

        assertEquals(listOf(PadEvent.ButtonUp(PadButton.A), PadEvent.ButtonDown(PadButton.B)), events)
    }

    @Test
    fun `an unchanged set sends nothing`() {
        assertEquals(
            emptyList<PadEvent>(),
            padEvents(setOf(PadButton.L, PadButton.Up), setOf(PadButton.L, PadButton.Up)),
        )
    }

    @Test
    fun `directions move the D-pad instead of sending buttons`() {
        assertEquals(
            listOf(PadEvent.DpadMoved(DpadAxes(1, -1))),
            padEvents(emptySet(), setOf(PadButton.Up, PadButton.Right)),
        )
    }

    @Test
    fun `the D-pad moves only when an axis changes`() {
        val events = padEvents(setOf(PadButton.Up), setOf(PadButton.Up, PadButton.A))

        assertEquals(listOf(PadEvent.ButtonDown(PadButton.A)), events)
    }

    @Test
    fun `leaving a direction centres the D-pad after the button events`() {
        val events = padEvents(setOf(PadButton.Left, PadButton.B), setOf(PadButton.A))

        assertEquals(
            listOf(
                PadEvent.ButtonUp(PadButton.B),
                PadEvent.ButtonDown(PadButton.A),
                PadEvent.DpadMoved(DpadAxes(0, 0)),
            ),
            events,
        )
    }

    @Test
    fun `releasing everything releases each held button and centres the D-pad`() {
        val events = padEvents(setOf(PadButton.Start, PadButton.Down), emptySet())

        assertEquals(listOf(PadEvent.ButtonUp(PadButton.Start), PadEvent.DpadMoved(DpadAxes(0, 0))), events)
    }
}
