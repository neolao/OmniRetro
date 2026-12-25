package dev.neolao.omniretro.cover

/**
 * When the app may ask ScreenScraper for covers: [allowsSearch] for a search the player starts, [asksByItself] for the
 * covers of the games that show without a cover.
 */
enum class ScreenScraperMode(
    val id: String,
    val allowsSearch: Boolean,
    val asksByItself: Boolean,
) {
    OFF("off", allowsSearch = false, asksByItself = false),
    ON_DEMAND("on_demand", allowsSearch = true, asksByItself = false),
    AUTOMATIC("automatic", allowsSearch = true, asksByItself = true),
}

/**
 * The mode stored as [id]. Without a known one, [legacyEnabled] decides: the old on/off switch, true giving
 * automatic and anything else off.
 */
fun screenScraperModeOf(
    id: String?,
    legacyEnabled: Boolean?,
): ScreenScraperMode {
    val stored = ScreenScraperMode.entries.firstOrNull { it.id == id }
    if (stored != null) {
        return stored
    }
    if (legacyEnabled == true) {
        return ScreenScraperMode.AUTOMATIC
    }
    return ScreenScraperMode.OFF
}

/** The access for a search the player starts: wanted when the mode allows it. */
fun searchAccess(
    downloadCovers: Boolean,
    mode: ScreenScraperMode,
    developer: ScreenScraperDeveloper?,
    account: ScreenScraperAccount,
): ScreenScraperAccess? {
    if (!downloadCovers || !mode.allowsSearch || developer == null) {
        return null
    }
    return ScreenScraperAccess(developer, account)
}

/** The access for the covers asked without the player's request: wanted when the mode asks by itself. */
fun automaticAccess(
    downloadCovers: Boolean,
    mode: ScreenScraperMode,
    developer: ScreenScraperDeveloper?,
    account: ScreenScraperAccount,
): ScreenScraperAccess? {
    if (!mode.asksByItself) {
        return null
    }
    return searchAccess(downloadCovers, mode, developer, account)
}
