package dev.neolao.omniretro.options

import dev.neolao.omniretro.rom.Core

private const val MGBA_SGB_BORDERS = "mgba_sgb_borders"

/** The options only one core knows: a default for them is sent to that core alone. */
private val CORE_OF_OPTION: Map<String, Core> = mapOf(MGBA_SGB_BORDERS to Core.MGBA)

/**
 * The app's default value of a core option, per system: it replaces the core default where the core's own would leave
 * a feature of the app unused. One row per system that has one (ADR 020).
 * Genesis Plus GX ignores a BIOS it found unless "System Boot ROM" is enabled, and its Sega CD backup cartridge, whose saves
 * would be lost, is unplugged so that every game saves in the console's own memory. mGBA draws a Super Game Boy
 * border around a Game Boy picture, which would change its size.
 */
val SYSTEM_OPTION_DEFAULTS: Map<String, Map<String, String>> =
    mapOf(
        "gb" to mapOf(MGBA_SGB_BORDERS to "OFF"),
        "gbc" to mapOf(MGBA_SGB_BORDERS to "OFF"),
        "md" to mapOf("genesis_plus_gx_bios" to "enabled"),
        "segacd" to mapOf("genesis_plus_gx_bios" to "enabled", "genesis_plus_gx_cart_size" to "disabled"),
        "n64" to mapOf("mupen64plus-43screensize" to "320x240", "mupen64plus-FrameDuping" to "True"),
        "psp" to mapOf("ppsspp_frame_duplication" to "enabled"),
        "sms" to mapOf("genesis_plus_gx_bios" to "enabled"),
        "gg" to mapOf("genesis_plus_gx_bios" to "enabled"),
        "nds" to
            mapOf(
                "melonds_render_mode" to "software",
                "melonds_threaded_renderer" to "enabled",
                "melonds_jit_enable" to "enabled",
                "melonds_sysfile_mode" to "native",
                "melonds_firmware_nds_path" to "firmware.bin",
            ),
    )

private val WONDERSWAN_HIDDEN = listOf("wswan_rotate_")

/**
 * The key prefixes of the options a system does not show: the screen layout of the Nintendo DS is owned by the app (see
 * [dev.neolao.omniretro.display.DsView]), and so is the rotation of the WonderSwan (ADR 031). The System Card choice of the PC Engine CD would name a BIOS the app
 * does not look for (ADR 048). A hidden option is never listed, imported or read from a stored value: at
 * start the core's default stands unless the app owns it.
 */
private val HIDDEN_OPTION_PREFIXES: Map<String, List<String>> =
    mapOf(
        "nds" to
            listOf(
                "melonds_screen_layout",
                "melonds_number_of_screen_layouts",
                "melonds_hybrid_",
                "melonds_screen_gap",
            ),
        "pcecd" to listOf("pce_fast_cdbios"),
        "psx" to listOf(PSX_MULTITAP_OPTION),
        "ws" to WONDERSWAN_HIDDEN,
        "wsc" to WONDERSWAN_HIDDEN,
    )

/** The options of [catalog] the screens list for [system]. */
private fun shownOptions(
    catalog: List<CoreOption>,
    system: String,
): List<CoreOption> = catalog.filter { option -> !isHidden(option.key, system) }

/** The options of [catalog] the screens list for [system]: its defaults in place of the core's, without the hidden ones. */
fun listedOptions(
    catalog: List<CoreOption>,
    system: String,
): List<CoreOption> = shownOptions(withSystemDefaults(catalog, system), system)

private fun isHidden(
    key: String,
    system: String,
): Boolean {
    val prefixes = HIDDEN_OPTION_PREFIXES[system].orEmpty()
    return prefixes.any { key.startsWith(it) }
}

/**
 * The [catalog] with the app's default of [system] in place of the core default, for each option that allows it. The
 * core is still told any value that differs from its own default: compare with the original catalog.
 */
fun withSystemDefaults(
    catalog: List<CoreOption>,
    system: String,
): List<CoreOption> {
    val defaults = SYSTEM_OPTION_DEFAULTS[system]
    if (defaults == null) {
        return catalog
    }
    return catalog.map { option -> withDefault(option, defaults[option.key]) }
}

private fun withDefault(
    option: CoreOption,
    value: String?,
): CoreOption {
    if (value == null || !option.allows(value)) {
        return option
    }
    return option.copy(default = value)
}

/**
 * The values [core] is told at start. A system default is sent even when the core has not declared its option yet
 * (the stored [catalog] is empty until the core ran once); a value of the system or the game replaces it. A hidden
 * option is never sent from them. [appValues] are the values the app owns (the Nintendo DS screen layout, the WonderSwan rotation);
 * they win over everything.
 */
fun startOptionValues(
    catalog: List<CoreOption>,
    system: String,
    core: Core,
    systemValues: Map<String, String>,
    game: GameOverrides,
    appValues: Map<String, String>,
): Map<String, String> {
    val values =
        LinkedHashMap(valuesToApply(catalog, effectiveOptions(listedOptions(catalog, system), systemValues, game)))
    val defaults = SYSTEM_OPTION_DEFAULTS[system].orEmpty()
    for ((key, default) in defaults) {
        if (catalog.none { it.key == key } && isOptionOf(key, core)) {
            values[key] = layeredValue(key, game, systemValues, default)
        }
    }
    values.putAll(appValues)
    return values
}

private fun isOptionOf(
    key: String,
    core: Core,
): Boolean {
    val owner = CORE_OF_OPTION[key]
    return owner == null || owner == core
}

private fun layeredValue(
    key: String,
    game: GameOverrides,
    systemValues: Map<String, String>,
    default: String,
): String {
    val gameValue = game.options[key]
    if (gameValue != null) {
        return gameValue
    }
    val systemValue = systemValues[key]
    if (systemValue != null) {
        return systemValue
    }
    return default
}
