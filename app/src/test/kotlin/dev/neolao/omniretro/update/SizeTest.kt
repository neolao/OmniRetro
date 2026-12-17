package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SizeTest {
    private fun size(
        bytes: Long,
        locale: Locale = Locale.US,
    ) = formatSize(bytes, locale) { "$it MB" }

    @Test
    fun `shows one decimal below 10 MB`() {
        assertEquals("4.2 MB", size(4_404_019))
    }

    @Test
    fun `shows whole megabytes from 10 MB`() {
        assertEquals("38 MB", size(39_845_888))
        assertEquals("10 MB", size(10_485_760))
    }

    @Test
    fun `never shows 10 point 0`() {
        assertEquals("10 MB", size(10_485_759))
    }

    @Test
    fun `shows a size under 1 MB with one decimal`() {
        assertEquals("0.5 MB", size(524_288))
    }

    @Test
    fun `follows the decimal separator of the locale`() {
        assertEquals("4,2 MB", size(4_404_019, Locale.FRENCH))
    }

    @Test
    fun `puts the number in the unit template given`() {
        assertEquals("4.2 Mo", formatSize(4_404_019, Locale.US) { "$it Mo" })
    }
}
