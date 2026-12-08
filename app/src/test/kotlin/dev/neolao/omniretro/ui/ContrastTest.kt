package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    @Test
    fun `dark ink on white is 16_9`() {
        assertEquals(16.9, contrastRatio(0xFF1C1B2AL, 0xFFFFFFFFL), 0.05)
    }

    @Test
    fun `muted ink on white is 6_8`() {
        assertEquals(6.8, contrastRatio(0xFF5A5873L, 0xFFFFFFFFL), 0.05)
    }

    @Test
    fun `black on white is 21`() {
        assertEquals(21.0, contrastRatio(0xFF000000L, 0xFFFFFFFFL), 0.001)
    }

    @Test
    fun `the order of the two colours does not matter`() {
        assertEquals(contrastRatio(0xFF5A5873L, 0xFFFFFFFFL), contrastRatio(0xFFFFFFFFL, 0xFF5A5873L), 0.0)
    }

    @Test
    fun `grey on a slightly lighter grey is below 3`() {
        assertTrue(contrastRatio(0xFF777777L, 0xFF888888L) < 3.0)
    }
}
