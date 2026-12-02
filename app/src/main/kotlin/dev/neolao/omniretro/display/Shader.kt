package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.ScreenKind

enum class Shader { Sharp, Smooth, Lcd, Crt, HdLow, HdMedium, HdHigh }

/** The quality really used: a device that cannot do better plays Low, whatever is stored. */
fun effectiveQuality(
    settings: DisplaySettings,
    hdCapable: Boolean,
): HdQuality {
    if (hdCapable) {
        return settings.hdQuality
    }
    return HdQuality.Low
}

/** The shader to draw with: HD mode replaces the filter, and Auto picks what suits the [screen]. */
fun shaderFor(
    settings: DisplaySettings,
    screen: ScreenKind,
    hdCapable: Boolean,
): Shader {
    if (settings.hdMode) {
        return when (effectiveQuality(settings, hdCapable)) {
            HdQuality.Low -> Shader.HdLow
            HdQuality.Medium -> Shader.HdMedium
            HdQuality.High -> Shader.HdHigh
        }
    }
    return shaderOf(settings.filter, screen)
}

/** What Auto picks: LCD for a handheld, CRT for a television. */
fun autoFilter(screen: ScreenKind): Filter {
    if (screen == ScreenKind.Handheld) {
        return Filter.Lcd
    }
    return Filter.Crt
}

private fun shaderOf(
    filter: Filter,
    screen: ScreenKind,
): Shader =
    when (filter) {
        Filter.Auto -> shaderOf(autoFilter(screen), screen)
        Filter.Sharp -> Shader.Sharp
        Filter.Smooth -> Shader.Smooth
        Filter.Lcd -> Shader.Lcd
        Filter.Crt -> Shader.Crt
    }
