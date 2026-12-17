package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchChoicesTest {
    @Test
    fun `fast forward and menu are always available`() {
        assertEquals(listOf(TouchAction.FastForward, TouchAction.Menu), availableActions(false, false, false))
    }

    @Test
    fun `quick save and load need states`() {
        val actions = availableActions(statesSupported = true, rewindEnabled = false, oneScreen = false)

        assertEquals(
            listOf(TouchAction.QuickSave, TouchAction.QuickLoad, TouchAction.FastForward, TouchAction.Menu),
            actions,
        )
    }

    @Test
    fun `rewind needs rewind on`() {
        val actions = availableActions(statesSupported = false, rewindEnabled = true, oneScreen = false)

        assertEquals(listOf(TouchAction.FastForward, TouchAction.Rewind, TouchAction.Menu), actions)
    }

    @Test
    fun `screen switch needs a game drawing one screen`() {
        val actions = availableActions(statesSupported = false, rewindEnabled = false, oneScreen = true)

        assertEquals(listOf(TouchAction.FastForward, TouchAction.Screen, TouchAction.Menu), actions)
        assertFalse(TouchAction.Screen in availableActions(true, true, oneScreen = false))
    }

    @Test
    fun `a combination needs two buttons`() {
        assertFalse(isCombo(emptySet()))
        assertFalse(isCombo(setOf(PadButton.A)))
        assertTrue(isCombo(setOf(PadButton.A, PadButton.L)))
    }

    @Test
    fun `a combination label lists its buttons in PadButton order`() {
        assertEquals("A+B", comboLabel(setOf(PadButton.B, PadButton.A), "gba"))
        assertEquals("L+R+ST", comboLabel(setOf(PadButton.Start, PadButton.R, PadButton.L), "gba"))
        assertEquals("A+SE", comboLabel(setOf(PadButton.Select, PadButton.A), "gba"))
        assertEquals("L+L2", comboLabel(setOf(PadButton.L2, PadButton.L), "snes"))
    }

    @Test
    fun `a combination label uses the labels of the system`() {
        assertEquals("C+A", comboLabel(setOf(PadButton.Y, PadButton.A), "md"))
        assertEquals("2+1", comboLabel(setOf(PadButton.B, PadButton.A), "sms"))
    }

    @Test
    fun `each action has its own short label`() {
        val labels = TouchAction.entries.map { actionLabel(it, "QS", "QL") }

        assertEquals(TouchAction.entries.size, labels.toSet().size)
        assertEquals("QS", actionLabel(TouchAction.QuickSave, "QS", "QL"))
    }

    @Test
    fun `the quick save and load labels are the ones given`() {
        assertEquals("SR", actionLabel(TouchAction.QuickSave, "SR", "CR"))
        assertEquals("CR", actionLabel(TouchAction.QuickLoad, "SR", "CR"))
        assertEquals("▶▶", actionLabel(TouchAction.FastForward, "SR", "CR"))
    }
}
