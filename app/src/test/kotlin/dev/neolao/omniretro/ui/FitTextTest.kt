package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FitTextTest {
    @Test
    fun `shrinks a size by a tenth`() {
        assertEquals(10.8f, smallerFontSize(12f)!!, 0.001f)
    }

    @Test
    fun `stops at the minimum size`() {
        assertEquals(8f, smallerFontSize(8.5f)!!, 0.001f)
    }

    @Test
    fun `returns null when already at the minimum`() {
        assertNull(smallerFontSize(8f))
    }

    @Test
    fun `returns null below the minimum`() {
        assertNull(smallerFontSize(6f))
    }
}
