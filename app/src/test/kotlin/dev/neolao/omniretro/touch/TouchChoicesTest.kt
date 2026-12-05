package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchChoicesTest {
    @Test
    fun `fast forward and menu are always available`() {
        assertEquals(listOf(TouchAction.FastForward, TouchAction.Menu), availableActions(false, false))
    }

    @Test
    fun `quick save and load need states`() {
        val actions = availableActions(statesSupported = true, rewindEnabled = false)

        assertEquals(
            listOf(TouchAction.QuickSave, TouchAction.QuickLoad, TouchAction.FastForward, TouchAction.Menu),
            actions,
        )
    }

    @Test
    fun `rewind needs rewind on`() {
        val actions = availableActions(statesSupported = false, rewindEnabled = true)

        assertEquals(listOf(TouchAction.FastForward, TouchAction.Rewind, TouchAction.Menu), actions)
    }

    @Test
    fun `a combination needs two buttons`() {
        assertFalse(isCombo(emptySet()))
        assertFalse(isCombo(setOf(PadButton.A)))
        assertTrue(isCombo(setOf(PadButton.A, PadButton.L)))
    }

    @Test
    fun `a combination label lists its buttons in pad order`() {
        assertEquals("A+B", comboLabel(setOf(PadButton.B, PadButton.A)))
        assertEquals("L+R+ST", comboLabel(setOf(PadButton.Start, PadButton.R, PadButton.L)))
        assertEquals("A+SE", comboLabel(setOf(PadButton.Select, PadButton.A)))
    }

    @Test
    fun `each action has its own short label`() {
        val labels = TouchAction.entries.map { actionLabel(it) }

        assertEquals(TouchAction.entries.size, labels.toSet().size)
        assertEquals("QS", actionLabel(TouchAction.QuickSave))
    }
}
