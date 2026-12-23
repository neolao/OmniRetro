package dev.neolao.omniretro.game

import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.rom.screenOf

/**
 * The libretro controller description each system plays with (ADR 021), on the ports of [DESCRIBED_PORTS]. FCEUmm reads
 * pads 3 and 4 only once their ports are set to "Auto", and the Super Nintendo joypad is what port 2 goes back to
 * without its multitap.
 */
val CONTROLLER_DESCRIPTIONS: Map<String, String> =
    mapOf(
        "nes" to "Auto",
        "snes" to "SNES Joypad",
        "md" to "MD Joypad 6 Button",
        "segacd" to "MD Joypad 6 Button",
        "psx" to "dualshock",
    )

/** The ports (from 0) that get the controller, when not all do: "Auto" on NES ports 0 and 1 could plug a light gun. */
private val DESCRIBED_PORTS: Map<String, IntRange> = mapOf("nes" to 2..3, "snes" to 1..1)

private const val TEAM_PLAYER_DESCRIPTION = "MD Joypad 6 Button + Teamplayer"
private const val FOUR_WAY_PLAY_DESCRIPTION = "MD Joypad 6 Button + 4-WayPlay"

/** The 4-Way Play takes both ports, which must carry the same description. */
private val MEGA_DRIVE_ADAPTER_DESCRIPTIONS: Map<Multitap, Map<Int, String>> =
    mapOf(
        Multitap.TEAM_PLAYER to mapOf(0 to TEAM_PLAYER_DESCRIPTION),
        Multitap.FOUR_WAY_PLAY to mapOf(0 to FOUR_WAY_PLAY_DESCRIPTION, 1 to FOUR_WAY_PLAY_DESCRIPTION),
    )

/** The description that plugs each adapter, by port, for the cores that plug it as a controller. */
private val ADAPTER_DESCRIPTIONS: Map<String, Map<Multitap, Map<Int, String>>> =
    mapOf(
        "snes" to mapOf(Multitap.MULTITAP to mapOf(1 to "Multitap")),
        "md" to MEGA_DRIVE_ADAPTER_DESCRIPTIONS,
        "segacd" to MEGA_DRIVE_ADAPTER_DESCRIPTIONS,
    )

/** Always four players: the core reads four pads whatever the adapter (Mega Drive: a J-Cart cartridge adds two by itself). */
private val FOUR_PLAYER_SYSTEMS = setOf("nes", "pce", "pcecd", "n64", "arcade", "md", "segacd")

/** The description port [port] of [system] plays with, given its [multitap]; null when the port keeps the core's own controller. */
private fun descriptionOf(
    system: String,
    port: Int,
    multitap: Multitap,
): String? {
    val ports = DESCRIBED_PORTS[system]
    if (ports != null && port !in ports) {
        return null
    }
    val adapter = ADAPTER_DESCRIPTIONS[system]?.get(multitap)?.get(port)
    if (adapter != null) {
        return adapter
    }
    return CONTROLLER_DESCRIPTIONS[system]
}

/**
 * The id, among the controllers [offered] by the core as (id, description), of the one port [port] of [system] plays
 * with given its [multitap], or null.
 */
fun controllerIdOf(
    system: String,
    port: Int,
    multitap: Multitap,
    offered: List<Pair<Int, String>>,
): Int? {
    val description = descriptionOf(system, port, multitap)
    if (description == null) {
        return null
    }
    return offered.firstOrNull { it.second == description }?.first
}

/**
 * How many pads [system] plays with (ADR 038, 050): one for a handheld; four for the consoles whose core reads four
 * ports and for a console with an adapter, [multitap] being one it offers; two otherwise, an unknown system included.
 */
fun playersOf(
    system: String,
    multitap: Multitap,
): Int {
    if (screenOf(system) == ScreenKind.Handheld) {
        return 1
    }
    if (system in FOUR_PLAYER_SYSTEMS || multitap != Multitap.NONE) {
        return 4
    }
    return 2
}
