package dev.neolao.omniretro.game

import com.swordfish.libretrodroid.ShaderConfig
import dev.neolao.omniretro.display.Shader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ShaderConfigsTest {
    @Test
    fun `maps the fixed shaders to the library ones`() {
        assertSame(ShaderConfig.Sharp, shaderConfigOf(Shader.Sharp))
        assertSame(ShaderConfig.Default, shaderConfigOf(Shader.Smooth))
        assertSame(ShaderConfig.LCD, shaderConfigOf(Shader.Lcd))
        assertSame(ShaderConfig.CRT, shaderConfigOf(Shader.Crt))
    }

    @Test
    fun `maps the HD shaders to the three upscaling levels`() {
        assertEquals(ShaderConfig.CUT::class, shaderConfigOf(Shader.HdLow)::class)
        assertEquals(ShaderConfig.CUT2::class, shaderConfigOf(Shader.HdMedium)::class)
        assertEquals(ShaderConfig.CUT3::class, shaderConfigOf(Shader.HdHigh)::class)
    }
}
