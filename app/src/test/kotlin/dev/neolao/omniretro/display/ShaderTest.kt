package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.ScreenKind
import org.junit.Assert.assertEquals
import org.junit.Test

class ShaderTest {
    private fun shader(
        filter: Filter = Filter.Auto,
        hd: Boolean = false,
        quality: HdQuality = HdQuality.Medium,
        screen: ScreenKind = ScreenKind.Handheld,
        capable: Boolean = true,
    ) = shaderFor(
        DisplaySettings(filter, hd, quality, AspectRatio.Original, false, DsScreensSetting.DEFAULT, false, 15),
        screen,
        capable,
    )

    @Test
    fun `auto is LCD on a handheld and CRT on a television`() {
        assertEquals(Shader.Lcd, shader(screen = ScreenKind.Handheld))
        assertEquals(Shader.Crt, shader(screen = ScreenKind.Television))
    }

    @Test
    fun `an explicit filter is used whatever the screen`() {
        assertEquals(Shader.Sharp, shader(Filter.Sharp, screen = ScreenKind.Television))
        assertEquals(Shader.Smooth, shader(Filter.Smooth))
        assertEquals(Shader.Lcd, shader(Filter.Lcd, screen = ScreenKind.Television))
        assertEquals(Shader.Crt, shader(Filter.Crt, screen = ScreenKind.Handheld))
    }

    @Test
    fun `HD replaces the filter with the shader of its quality`() {
        assertEquals(Shader.HdLow, shader(Filter.Crt, hd = true, quality = HdQuality.Low))
        assertEquals(Shader.HdMedium, shader(Filter.Sharp, hd = true, quality = HdQuality.Medium))
        assertEquals(Shader.HdHigh, shader(Filter.Auto, hd = true, quality = HdQuality.High))
    }

    @Test
    fun `HD off ignores the quality`() {
        assertEquals(Shader.Lcd, shader(hd = false, quality = HdQuality.High))
    }

    @Test
    fun `a device without GLES 3 plays HD at low quality and keeps the stored choice`() {
        val stored =
            DisplaySettings(
                Filter.Auto,
                true,
                HdQuality.High,
                AspectRatio.Original,
                false,
                DsScreensSetting.DEFAULT,
                false,
                15,
            )

        assertEquals(Shader.HdLow, shaderFor(stored, ScreenKind.Handheld, hdCapable = false))
        assertEquals(HdQuality.Low, effectiveQuality(stored, hdCapable = false))
        assertEquals(HdQuality.High, stored.hdQuality)
    }

    @Test
    fun `a capable device keeps the chosen quality`() {
        assertEquals(
            HdQuality.High,
            effectiveQuality(
                DisplaySettings(
                    Filter.Auto,
                    true,
                    HdQuality.High,
                    AspectRatio.Original,
                    false,
                    DsScreensSetting.DEFAULT,
                    false,
                    15,
                ),
                hdCapable = true,
            ),
        )
    }
}
