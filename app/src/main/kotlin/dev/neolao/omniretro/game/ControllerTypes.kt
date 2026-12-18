package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.rom.screenOf

/** The libretro controller description each system plays with, when it is not the core's default (ADR 021). */
val CONTROLLER_DESCRIPTIONS: Map<String, String> =
    mapOf("md" to "MD Joypad 6 Button", "segacd" to "MD Joypad 6 Button", "psx" to "dualshock")

/** The id, among the controllers [offered] by the core as (id, description), of the one [system] plays with, or null. */
fun controllerIdOf(
    system: String,
    offered: List<Pair<Int, String>>,
): Int? {
    val description = CONTROLLER_DESCRIPTIONS[system]
    if (description == null) {
        return null
    }
    return offered.firstOrNull { it.second == description }?.first
}

/** How many pads [system] plays with: one for a handheld, two otherwise, an unknown system included (ADR 038). */
fun playersOf(system: String): Int {
    if (screenOf(system) == ScreenKind.Handheld) {
        return 1
    }
    return 2
}
