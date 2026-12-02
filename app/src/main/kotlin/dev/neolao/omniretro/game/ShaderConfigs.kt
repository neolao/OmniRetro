package dev.neolao.omniretro.game

import com.swordfish.libretrodroid.ShaderConfig
import dev.neolao.omniretro.display.Shader

/** The LibretroDroid shader drawing [shader], with the library's own parameters for the HD ones. */
internal fun shaderConfigOf(shader: Shader): ShaderConfig =
    when (shader) {
        Shader.Sharp -> ShaderConfig.Sharp
        Shader.Smooth -> ShaderConfig.Default
        Shader.Lcd -> ShaderConfig.LCD
        Shader.Crt -> ShaderConfig.CRT
        Shader.HdLow -> ShaderConfig.CUT()
        Shader.HdMedium -> ShaderConfig.CUT2()
        Shader.HdHigh -> ShaderConfig.CUT3()
    }
