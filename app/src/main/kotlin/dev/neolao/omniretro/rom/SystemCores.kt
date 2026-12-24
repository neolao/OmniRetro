package dev.neolao.omniretro.rom

/** The cores a system offers besides the one its platform runs by default (ADR 051). */
private val EXTRA_CORES: Map<String, List<Core>> =
    mapOf(
        "gb" to listOf(Core.MGBA),
        "gbc" to listOf(Core.MGBA),
    )

/** The name shown for a core a player can pick; the other cores are never named. Not translated: they are brand names. */
private val CORE_NAMES: Map<Core, String> =
    mapOf(
        Core.GAMBATTE to "Gambatte",
        Core.MGBA to "mGBA",
    )

/** The cores that can play [system], the default first; empty when the system is not playable. */
fun coresOf(system: String): List<Core> {
    val default = defaultCoreOf(system)
    if (default == null) {
        return emptyList()
    }
    return listOf(default) + EXTRA_CORES[system].orEmpty()
}

/** The core playing [system]: the one whose id is [storedId] when the system offers it, else the default. */
fun chosenCoreOf(
    system: String,
    storedId: String?,
): Core? {
    val offered = coresOf(system)
    return offered.firstOrNull { it.id == storedId } ?: offered.firstOrNull()
}

/** What to store for [core] as the choice for [system]: nothing for the default, so that it is the default again. */
fun storedCoreOf(
    system: String,
    core: Core,
): String? {
    if (core == defaultCoreOf(system)) {
        return null
    }
    return core.id
}

fun coreNameOf(core: Core): String? = CORE_NAMES[core]

/** [this] played by [core] instead of its platform's default core; a failure has no core and is unchanged. */
fun RomResolution.withCore(core: Core): RomResolution =
    when (this) {
        is RomResolution.Prepared -> copy(core = core)
        is RomResolution.Disc -> copy(core = core)
        is RomResolution.Failure -> this
    }
