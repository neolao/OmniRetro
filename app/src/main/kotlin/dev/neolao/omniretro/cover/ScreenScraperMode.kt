package dev.neolao.omniretro.cover

/** When the app may ask ScreenScraper for covers. */
enum class ScreenScraperMode(
    val id: String,
) {
    OFF("off"),
    ON_DEMAND("on_demand"),
    AUTOMATIC("automatic"),
}

/**
 * The mode stored as [id]. Without a known one, [legacyEnabled] decides: the text of the old on/off switch, "true"
 * giving automatic and anything else off.
 */
fun screenScraperModeOf(
    id: String?,
    legacyEnabled: String?,
): ScreenScraperMode {
    val stored = ScreenScraperMode.entries.firstOrNull { it.id == id }
    if (stored != null) {
        return stored
    }
    if (legacyEnabled == "true") {
        return ScreenScraperMode.AUTOMATIC
    }
    return ScreenScraperMode.OFF
}

/** The access for a search the player starts: wanted in on demand and automatic modes. */
fun wantedAccess(
    downloadCovers: Boolean,
    mode: ScreenScraperMode,
    developer: ScreenScraperDeveloper?,
    account: ScreenScraperAccount,
): ScreenScraperAccess? {
    if (!downloadCovers || mode == ScreenScraperMode.OFF || developer == null) {
        return null
    }
    return ScreenScraperAccess(developer, account)
}

/** The access for the covers asked without the player's request: wanted in automatic mode only. */
fun automaticAccess(
    downloadCovers: Boolean,
    mode: ScreenScraperMode,
    developer: ScreenScraperDeveloper?,
    account: ScreenScraperAccount,
): ScreenScraperAccess? {
    if (mode != ScreenScraperMode.AUTOMATIC) {
        return null
    }
    return wantedAccess(downloadCovers, mode, developer, account)
}
