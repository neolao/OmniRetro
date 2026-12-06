package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Test

class SizeTest {
    @Test
    fun `shows one decimal below 10 MB`() {
        assertEquals("4.2 MB", formatSize(4_404_019))
    }

    @Test
    fun `shows whole megabytes from 10 MB`() {
        assertEquals("38 MB", formatSize(39_845_888))
        assertEquals("10 MB", formatSize(10_485_760))
    }

    @Test
    fun `never shows 10 point 0`() {
        assertEquals("10 MB", formatSize(10_485_759))
    }

    @Test
    fun `shows a size under 1 MB with one decimal`() {
        assertEquals("0.5 MB", formatSize(524_288))
    }
}
