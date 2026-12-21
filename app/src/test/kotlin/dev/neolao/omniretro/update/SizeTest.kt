package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SizeTest {
    private fun size(
        bytes: Long,
        locale: Locale = Locale.US,
    ) = formatSize(bytes, locale) { unit, number ->
        val name =
            when (unit) {
                SizeUnit.BYTES -> "bytes"
                SizeUnit.KILOBYTES -> "KB"
                SizeUnit.MEGABYTES -> "MB"
            }
        "$number $name"
    }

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
    fun `shows a size under 1 MB in kilobytes`() {
        assertEquals("512 KB", size(524_288))
    }

    @Test
    fun `shows zero bytes`() {
        assertEquals("0 bytes", size(0))
    }

    @Test
    fun `shows a size under 1 KB in bytes`() {
        assertEquals("512 bytes", size(512))
        assertEquals("1023 bytes", size(1023))
    }

    @Test
    fun `shows 1024 bytes as 1 point 0 KB`() {
        assertEquals("1.0 KB", size(1024))
    }

    @Test
    fun `shows one decimal below 10 KB`() {
        assertEquals("1.5 KB", size(1536))
        assertEquals("8.0 KB", size(8192))
    }

    @Test
    fun `shows whole kilobytes from 10 KB`() {
        assertEquals("10 KB", size(10_240))
        assertEquals("64 KB", size(65_536))
    }

    @Test
    fun `never shows 10 point 0 KB`() {
        assertEquals("10 KB", size(10_239))
    }

    @Test
    fun `switches to megabytes at 1 MB without showing 1024 KB`() {
        assertEquals("1.0 MB", size(1_048_576))
        assertEquals("1.0 MB", size(1_048_575))
        assertEquals("1023 KB", size(1_047_552))
    }

    @Test
    fun `follows the decimal separator of the locale`() {
        assertEquals("4,2 MB", size(4_404_019, Locale.FRENCH))
        assertEquals("1,5 KB", size(1536, Locale.FRENCH))
    }

    @Test
    fun `puts the number in the unit text given`() {
        assertEquals("4.2 Mo", formatSize(4_404_019, Locale.US) { _, number -> "$number Mo" })
    }

    private fun pair(
        file: Long,
        core: Long,
        locale: Locale = Locale.US,
    ) = formatSizePair(file, core, locale) { unit, number ->
        val name =
            when (unit) {
                SizeUnit.BYTES -> "bytes"
                SizeUnit.KILOBYTES -> "KB"
                SizeUnit.MEGABYTES -> "MB"
            }
        "$number $name"
    }

    @Test
    fun `pair shows both sizes in bytes when they round to the same kilobytes`() {
        assertEquals("32816 bytes" to "32768 bytes", pair(32_816, 32_768))
    }

    @Test
    fun `pair shows both sizes in bytes when they round to the same megabytes`() {
        assertEquals("2097152 bytes" to "2097200 bytes", pair(2_097_152, 2_097_200))
    }

    @Test
    fun `pair keeps kilobytes when the texts differ`() {
        assertEquals("64 KB" to "32 KB", pair(65_536, 32_768))
    }

    @Test
    fun `pair writes bytes without grouping in French`() {
        assertEquals("32816 bytes" to "32768 bytes", pair(32_816, 32_768, Locale.FRENCH))
    }
}
