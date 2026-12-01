package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PressDiffTest {
    @Test
    fun `a newly pressed button goes down and vibrates`() {
        val change = padChange(emptySet(), setOf(PadButton.A))

        assertEquals(setOf(PadButton.A), change.down)
        assertEquals(emptySet<PadButton>(), change.up)
        assertTrue(change.vibrate)
    }

    @Test
    fun `a released button goes up without vibrating`() {
        val change = padChange(setOf(PadButton.A, PadButton.B), setOf(PadButton.B))

        assertEquals(emptySet<PadButton>(), change.down)
        assertEquals(setOf(PadButton.A), change.up)
        assertFalse(change.vibrate)
    }

    @Test
    fun `an unchanged set changes nothing and does not vibrate`() {
        val change = padChange(setOf(PadButton.L, PadButton.Up), setOf(PadButton.L, PadButton.Up))

        assertEquals(emptySet<PadButton>(), change.down)
        assertEquals(emptySet<PadButton>(), change.up)
        assertFalse(change.vibrate)
    }

    @Test
    fun `sliding from one button to another releases one and presses the other`() {
        val change = padChange(setOf(PadButton.A), setOf(PadButton.B))

        assertEquals(setOf(PadButton.B), change.down)
        assertEquals(setOf(PadButton.A), change.up)
        assertTrue(change.vibrate)
    }

    @Test
    fun `releasing everything vibrates nothing`() {
        val change = padChange(setOf(PadButton.Start, PadButton.A), emptySet())

        assertEquals(setOf(PadButton.Start, PadButton.A), change.up)
        assertFalse(change.vibrate)
    }

    @Test
    fun `D-pad axes follow the pressed directions with up negative`() {
        assertEquals(DpadAxes(0, -1), dpadAxes(setOf(PadButton.Up)))
        assertEquals(DpadAxes(1, 0), dpadAxes(setOf(PadButton.Right, PadButton.A)))
        assertEquals(DpadAxes(-1, 1), dpadAxes(setOf(PadButton.Down, PadButton.Left)))
    }

    @Test
    fun `opposite directions or none give a centred D-pad`() {
        assertEquals(DpadAxes(0, 0), dpadAxes(setOf(PadButton.Left, PadButton.Right)))
        assertEquals(DpadAxes(0, 0), dpadAxes(emptySet()))
    }
}
