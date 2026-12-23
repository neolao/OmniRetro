package dev.neolao.omniretro.options

/** The adapter that plugs players 3 and 4 into a console; [id] is what is stored, so it must never change (ADR 050). */
enum class Multitap(
    val id: String,
) {
    NONE("none"),
    MULTITAP("multitap"),
    TEAM_PLAYER("teamPlayer"),
    FOUR_WAY_PLAY("fourWayPlay"),
    ;

    companion object {
        /** The adapter stored as [id]; none for a missing or unknown id. */
        fun fromId(id: String?): Multitap = entries.firstOrNull { it.id == id } ?: NONE
    }
}

private val MEGA_DRIVE_ADAPTERS = listOf(Multitap.NONE, Multitap.TEAM_PLAYER, Multitap.FOUR_WAY_PLAY)

/** The adapters a game can choose among, none first: one row per console that has some. */
val MULTITAPS: Map<String, List<Multitap>> =
    mapOf(
        "snes" to listOf(Multitap.NONE, Multitap.MULTITAP),
        "psx" to listOf(Multitap.NONE, Multitap.MULTITAP),
        "md" to MEGA_DRIVE_ADAPTERS,
        "segacd" to MEGA_DRIVE_ADAPTERS,
    )

/** The adapter a game of [system] really uses: [chosen], or none when the console does not offer it. */
fun effectiveMultitap(
    system: String,
    chosen: Multitap,
): Multitap {
    if (chosen in MULTITAPS[system].orEmpty()) {
        return chosen
    }
    return Multitap.NONE
}

/** The option of the PlayStation core the app owns, so the core options never list it. */
internal const val PSX_MULTITAP_OPTION = "pcsx_rearmed_multitap"

/** The core option values the app owns for the adapter of [system]: the PlayStation core plugs it through an option. */
fun multitapCoreOptions(
    system: String,
    multitap: Multitap,
): Map<String, String> {
    if (system != "psx") {
        return emptyMap()
    }
    if (multitap == Multitap.NONE) {
        return mapOf(PSX_MULTITAP_OPTION to "disabled")
    }
    return mapOf(PSX_MULTITAP_OPTION to "port 1")
}
