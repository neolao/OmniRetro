package dev.neolao.omniretro.ui

import kotlin.math.pow

/** The WCAG 2 contrast ratio, from 1 to 21, between two opaque `0xAARRGGBB` colours, whichever is lighter. */
fun contrastRatio(
    first: Long,
    second: Long,
): Double {
    val firstLuminance = luminance(first)
    val secondLuminance = luminance(second)
    val lighter = maxOf(firstLuminance, secondLuminance)
    val darker = minOf(firstLuminance, secondLuminance)
    return (lighter + 0.05) / (darker + 0.05)
}

private fun luminance(color: Long): Double {
    val red = channel(color shr 16)
    val green = channel(color shr 8)
    val blue = channel(color)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

private fun channel(shifted: Long): Double {
    val value = (shifted and 0xFF) / 255.0
    if (value <= 0.03928) {
        return value / 12.92
    }
    return ((value + 0.055) / 1.055).pow(2.4)
}
