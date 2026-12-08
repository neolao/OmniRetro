package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRingTest {
    @Test
    fun `parents keep 9 dp around a focusable item`() {
        assertEquals(9f, FOCUS_RING_ROOM.value, 0f)
    }

    @Test
    fun `grows a focused element by 4 percent when animations are on`() {
        assertEquals(1.04f, focusScale(animationsOn = true), 0f)
    }

    @Test
    fun `keeps a focused element at its size when animations are off`() {
        assertEquals(1f, focusScale(animationsOn = false), 0f)
    }

    @Test
    fun `animations are on at the default and slowed system speeds`() {
        assertTrue(animationsEnabled(1f))
        assertTrue(animationsEnabled(0.5f))
        assertTrue(animationsEnabled(10f))
    }

    @Test
    fun `animations are off when the system duration scale is zero`() {
        assertFalse(animationsEnabled(0f))
    }

    @Test
    fun `animations are off for a negative duration scale`() {
        assertFalse(animationsEnabled(-1f))
    }
}
