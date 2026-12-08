package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private val text = 4.5

    private class Pair(
        val name: String,
        val ratio: Double,
        val minimum: Double,
    )

    private fun pairs(palette: Palette): List<Pair> =
        listOf(
            Pair("text on surface", contrastRatio(palette.text, palette.surface), text),
            Pair("text on background", contrastRatio(palette.text, palette.background), text),
            Pair("text on surface-high", contrastRatio(palette.text, palette.surfaceHigh), text),
            Pair("muted on surface", contrastRatio(palette.textMuted, palette.surface), text),
            Pair("muted on background", contrastRatio(palette.textMuted, palette.background), text),
            Pair("muted on surface-high", contrastRatio(palette.textMuted, palette.surfaceHigh), text),
            Pair("on-primary on primary", contrastRatio(palette.onPrimary, palette.primary), text),
            Pair(
                "on-primary-container on primary-container",
                contrastRatio(palette.onPrimaryContainer, palette.primaryContainer),
                text,
            ),
            Pair("primary on background", contrastRatio(palette.primary, palette.background), text),
            Pair("primary on surface", contrastRatio(palette.primary, palette.surface), text),
            Pair("focus on surface", contrastRatio(palette.focus, palette.surface), text),
            Pair("focus on background", contrastRatio(palette.focus, palette.background), text),
            Pair("focus on surface-high", contrastRatio(palette.focus, palette.surfaceHigh), text),
            Pair("focus on focus-halo", contrastRatio(palette.focus, palette.focusHalo), 3.0),
            Pair("error on surface", contrastRatio(palette.error, palette.surface), text),
            Pair("error on background", contrastRatio(palette.error, palette.background), text),
            Pair("error on surface-high", contrastRatio(palette.error, palette.surfaceHigh), text),
            Pair("on-error on error", contrastRatio(palette.onError, palette.error), text),
            Pair("success on surface", contrastRatio(palette.success, palette.surface), text),
            Pair("warning on surface", contrastRatio(palette.warning, palette.surface), text),
            Pair("info on surface", contrastRatio(palette.info, palette.surface), text),
            Pair("success on background", contrastRatio(palette.success, palette.background), text),
            Pair("warning on background", contrastRatio(palette.warning, palette.background), text),
            Pair("info on background", contrastRatio(palette.info, palette.background), text),
            Pair("success on surface-high", contrastRatio(palette.success, palette.surfaceHigh), text),
            Pair("warning on surface-high", contrastRatio(palette.warning, palette.surfaceHigh), text),
            Pair("info on surface-high", contrastRatio(palette.info, palette.surfaceHigh), text),
            Pair("outline on surface", contrastRatio(palette.outline, palette.surface), 3.0),
            Pair("outline on background", contrastRatio(palette.outline, palette.background), 3.0),
            Pair("outline on surface-high", contrastRatio(palette.outline, palette.surfaceHigh), 3.0),
        )

    private fun assertReadable(
        name: String,
        palette: Palette,
    ) {
        for (pair in pairs(palette)) {
            assertTrue("$name ${pair.name} is ${pair.ratio}", pair.ratio >= pair.minimum)
        }
    }

    @Test
    fun `every light pair reaches its minimum`() = assertReadable("light", LightPalette)

    @Test
    fun `every dark pair reaches its minimum`() = assertReadable("dark", DarkPalette)

    @Test
    fun `a faded palette is rejected`() {
        val faded = LightPalette.copy(textMuted = 0xFFAAAAAAL)
        val failure = assertThrows(AssertionError::class.java) { assertReadable("faded", faded) }
        assertTrue(failure.message, failure.message!!.contains("muted on surface"))
    }

    @Test
    fun `the scrim is the dark background at 90 percent`() {
        assertEquals(0xE6L, SCRIM_COLOR shr 24)
        assertEquals(DarkPalette.background and 0xFFFFFFL, SCRIM_COLOR and 0xFFFFFFL)
    }
}
