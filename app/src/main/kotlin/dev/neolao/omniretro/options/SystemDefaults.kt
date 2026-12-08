package dev.neolao.omniretro.options

/**
 * The app's default value of a core option, per system: it replaces the core default where the core's own would leave
 * a feature of the app unused. One row per system that has one (ADR 020).
 * Genesis Plus GX ignores a BIOS it found unless "System Boot ROM" is enabled.
 */
val SYSTEM_OPTION_DEFAULTS: Map<String, Map<String, String>> =
    mapOf(
        "md" to mapOf("genesis_plus_gx_bios" to "enabled"),
        "sms" to mapOf("genesis_plus_gx_bios" to "enabled"),
        "gg" to mapOf("genesis_plus_gx_bios" to "enabled"),
    )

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
 * The values the core is told at start. A system default is sent even when the core has not declared its option yet
 * (the stored [catalog] is empty until the core ran once); a value of the system or the game replaces it.
 */
fun startOptionValues(
    catalog: List<CoreOption>,
    system: String,
    systemValues: Map<String, String>,
    game: GameOverrides,
): Map<String, String> {
    val values =
        LinkedHashMap(valuesToApply(catalog, effectiveOptions(withSystemDefaults(catalog, system), systemValues, game)))
    val defaults = SYSTEM_OPTION_DEFAULTS[system].orEmpty()
    for ((key, default) in defaults) {
        if (catalog.none { it.key == key }) {
            values[key] = layeredValue(key, game, systemValues, default)
        }
    }
    return values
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
