package dev.neolao.omniretro.settings

import android.content.Context
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.ScreenScraperAccess
import dev.neolao.omniretro.cover.ScreenScraperAccount
import dev.neolao.omniretro.cover.ScreenScraperDeveloper
import dev.neolao.omniretro.cover.ScreenScraperMode
import dev.neolao.omniretro.cover.automaticAccess
import dev.neolao.omniretro.cover.developerOfBuild
import dev.neolao.omniretro.cover.screenScraperModeOf
import dev.neolao.omniretro.cover.searchAccess
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsScreensSetting
import dev.neolao.omniretro.display.DsStoredIds
import dev.neolao.omniretro.display.defaultDisplayOf
import dev.neolao.omniretro.display.displaySettingsOf
import dev.neolao.omniretro.display.dsScreensOf
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.chosenCoreOf
import dev.neolao.omniretro.rom.storedCoreOf
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import java.io.File

private const val SAVE_FOLDER_KEY = "save_folder_uri"
private const val CONFIG_FOLDER_KEY = "config_folder_uri"
private const val BIOS_FOLDER_KEY = "bios_folder_uri"
private const val ROM_FOLDERS_KEY = "rom_folder_uris"
private const val VIBRATE_ON_TOUCH_KEY = "vibrate_on_touch"
private const val GAME_VIBRATION_KEY = "game_vibration"
private const val DOWNLOAD_COVERS_KEY = "download_covers"
private const val SCREEN_SCRAPER_MODE_KEY = "screenscraper_mode"

// The switch this key replaced: only read, to carry its choice over.
private const val SCREEN_SCRAPER_LEGACY_ENABLED_KEY = "screenscraper_enabled"
private const val SCREEN_SCRAPER_LOGIN_KEY = "screenscraper_user_id"
private const val SCREEN_SCRAPER_PASSWORD_KEY = "screenscraper_user_password"
private const val CHECK_FOR_UPDATES_KEY = "check_for_updates"
private const val LAST_UPDATE_CHECK_KEY = "last_update_check_at"
private const val REMEMBERED_UPDATE_KEY = "remembered_update"
private const val RESUME_WHERE_LEFT_KEY = "resume_where_left"
private const val GAME_ORIENTATION_KEY = "game_orientation"
private const val THEME_KEY = "theme"
private const val SAVE_WRITE_KEY = "save_write"
private const val SAVE_INTERVAL_KEY = "save_interval_minutes"
private const val FAST_FORWARD_SPEED_KEY = "fast_forward_speed"
private const val FAST_FORWARD_BUTTON_KEY = "fast_forward_button"
private const val DS_SCREEN_BUTTON_KEY = "ds_screen_button"
private const val REWIND_ENABLED_KEY = "rewind_enabled"
private const val REWIND_WINDOW_KEY = "rewind_window"
private const val REWIND_BUTTON_KEY = "rewind_button"
private const val REWIND_SNAPSHOT_BYTES_KEY = "rewind_snapshot_bytes"
private const val EXTERNAL_EMULATOR_KEY = "external_emulator_"
private const val CORE_KEY = "core_"
private const val SLOW_WARNING_SILENCED_KEY = "slow_warning_silenced_"
private const val DISPLAY_FILTER_KEY = "display_filter_"
private const val DISPLAY_HD_KEY = "display_hd_"
private const val DISPLAY_HD_QUALITY_KEY = "display_hd_quality_"
private const val DISPLAY_ASPECT_KEY = "display_aspect_"
private const val DISPLAY_INTEGER_KEY = "display_integer_"
private const val DISPLAY_DS_LAYOUT_PORTRAIT_KEY = "display_ds_layout_portrait_"
private const val DISPLAY_DS_LAYOUT_LANDSCAPE_KEY = "display_ds_layout_landscape_"
private const val DISPLAY_DS_SWAP_PORTRAIT_KEY = "display_ds_swap_portrait_"
private const val DISPLAY_DS_SWAP_LANDSCAPE_KEY = "display_ds_swap_landscape_"
private const val DISPLAY_DS_HYBRID_KEY = "display_ds_hybrid_"
private const val DISPLAY_DS_GAP_KEY = "display_ds_gap_"
private const val DISPLAY_POSITION_KEY = "display_position_"
private const val DISPLAY_BANDS_KEY = "display_bands_"
private const val DISPLAY_BANDS_WIDTH_KEY = "display_bands_width_"

// Written before the layout had an orientation: read, never written again.
private const val LEGACY_DS_LAYOUT_KEY = "display_ds_layout_"
private const val LEGACY_DS_SWAP_KEY = "display_ds_swap_"
private const val TOUCH_OPACITY_KEY = "touch_opacity"
private const val ROM_FOLDERS_SEPARATOR = '\n'

/** The user's settings, kept in a file every process of the app reads fresh. */
class Settings(
    context: Context,
) {
    private val store = settingsFile(context.applicationContext)
    private val resources = context.applicationContext.resources

    private fun string(key: String): String? = store.get(key)

    private fun boolean(
        key: String,
        default: Boolean,
    ): Boolean = store.get(key)?.toBooleanStrictOrNull() ?: default

    private fun float(
        key: String,
        default: Float,
    ): Float = store.get(key)?.toFloatOrNull() ?: default

    /** The picked save folder as a tree URI, or null for app storage. */
    var saveFolderUri: String?
        get() = string(SAVE_FOLDER_KEY)
        set(value) = store.set(SAVE_FOLDER_KEY, value)

    /** The picked config folder as a tree URI, or null when the settings stay in app storage. */
    var configFolderUri: String?
        get() = string(CONFIG_FOLDER_KEY)
        set(value) = store.set(CONFIG_FOLDER_KEY, value)

    /** The picked BIOS folder as a tree URI, or null when none is set. */
    var biosFolderUri: String?
        get() = string(BIOS_FOLDER_KEY)
        set(value) = store.set(BIOS_FOLDER_KEY, value)

    /** The picked ROM folders as tree URIs, in the order they were added. */
    var romFolderUris: List<String>
        get() {
            val stored = string(ROM_FOLDERS_KEY).orEmpty()
            return stored.split(ROM_FOLDERS_SEPARATOR).filter { it.isNotEmpty() }
        }
        set(value) {
            val stored = value.joinToString(ROM_FOLDERS_SEPARATOR.toString())
            store.set(ROM_FOLDERS_KEY, stored)
        }

    /** Whether a press on the touch controls vibrates the device. */
    var vibrateOnTouch: Boolean
        get() = boolean(VIBRATE_ON_TOUCH_KEY, true)
        set(value) = store.set(VIBRATE_ON_TOUCH_KEY, value.toString())

    /** Whether a game vibrates the gamepad, or the phone with the touch controls, when it asks for it. */
    var gameVibration: Boolean
        get() = boolean(GAME_VIBRATION_KEY, true)
        set(value) = store.set(GAME_VIBRATION_KEY, value.toString())

    /** Whether the box art of the games is downloaded; off shows the placeholders only. */
    var downloadCovers: Boolean
        get() = boolean(DOWNLOAD_COVERS_KEY, true)
        set(value) = store.set(DOWNLOAD_COVERS_KEY, value.toString())

    /** When covers are asked from ScreenScraper; needs [downloadCovers] too. Off when never chosen. */
    var screenScraperMode: ScreenScraperMode
        get() =
            screenScraperModeOf(
                string(SCREEN_SCRAPER_MODE_KEY),
                string(SCREEN_SCRAPER_LEGACY_ENABLED_KEY)?.toBooleanStrictOrNull(),
            )
        set(value) = store.set(SCREEN_SCRAPER_MODE_KEY, value.id)

    /** The player's ScreenScraper account; empty texts when never typed. */
    fun screenScraperAccount(): ScreenScraperAccount =
        ScreenScraperAccount(
            login = string(SCREEN_SCRAPER_LOGIN_KEY).orEmpty(),
            password = string(SCREEN_SCRAPER_PASSWORD_KEY).orEmpty(),
        )

    /** Stores both texts of [account] in one write. */
    fun saveScreenScraperAccount(account: ScreenScraperAccount) {
        store.setAll(
            mapOf(
                SCREEN_SCRAPER_LOGIN_KEY to account.login,
                SCREEN_SCRAPER_PASSWORD_KEY to account.password,
            ),
        )
    }

    /** The developer access of ScreenScraper built into the app; null in a build without one, which does not offer it. */
    fun screenScraperDeveloper(): ScreenScraperDeveloper? =
        developerOfBuild(
            resources.getString(R.string.screenscraper_dev_id),
            resources.getString(R.string.screenscraper_dev_password),
        )

    /** The access for a search the player starts; null when covers are off, ScreenScraper is off or this build has no developer access. */
    fun searchScreenScraperAccess(): ScreenScraperAccess? =
        searchAccess(downloadCovers, screenScraperMode, screenScraperDeveloper(), screenScraperAccount())

    /** The access for the covers asked on their own, when a game without a cover shows; null unless the mode is automatic. */
    fun automaticScreenScraperAccess(): ScreenScraperAccess? =
        automaticAccess(downloadCovers, screenScraperMode, screenScraperDeveloper(), screenScraperAccount())

    /** Whether the app looks for a newer release when it starts. */
    var checkForUpdates: Boolean
        get() = boolean(CHECK_FOR_UPDATES_KEY, true)
        set(value) = store.set(CHECK_FOR_UPDATES_KEY, value.toString())

    /** When the last check (at launch or from the Settings button) reached GitHub, in epoch milliseconds. */
    var lastUpdateCheckAt: Long?
        get() = string(LAST_UPDATE_CHECK_KEY)?.toLongOrNull()
        set(value) = store.set(LAST_UPDATE_CHECK_KEY, value?.toString())

    /** The newer release found by the last check, as written by `encode`, until it is installed. */
    var rememberedUpdate: String?
        get() = string(REMEMBERED_UPDATE_KEY)
        set(value) = store.set(REMEMBERED_UPDATE_KEY, value)

    /** Whether a game is written on leaving and picked up again where it was left. */
    var resumeWhereLeft: Boolean
        get() = boolean(RESUME_WHERE_LEFT_KEY, true)
        set(value) = store.set(RESUME_WHERE_LEFT_KEY, value.toString())

    /** When the in-game save is written; on leaving the game screen when never chosen or unreadable. */
    var saveWrite: SaveWrite
        get() = saveWriteOf(string(SAVE_WRITE_KEY))
        set(value) = store.set(SAVE_WRITE_KEY, value.id)

    /** Minutes between two periodic writes; five when never chosen or unreadable. */
    var saveInterval: SaveInterval
        get() = saveIntervalOf(string(SAVE_INTERVAL_KEY))
        set(value) = store.set(SAVE_INTERVAL_KEY, value.id)

    /** How the game screen turns; auto when never chosen or unreadable. */
    var gameOrientation: GameOrientation
        get() = gameOrientationOf(string(GAME_ORIENTATION_KEY))
        set(value) = store.set(GAME_ORIENTATION_KEY, value.id)

    /** Which palette the menus use; automatic when never chosen or unreadable. */
    var theme: ThemeChoice
        get() = themeChoiceOf(string(THEME_KEY))
        set(value) = store.set(THEME_KEY, value.id)

    /** How fast the game runs while fast forward is on; times two when never chosen or unreadable. */
    var fastForwardSpeed: FastForwardSpeed
        get() = fastForwardSpeedOf(string(FAST_FORWARD_SPEED_KEY))
        set(value) = store.set(FAST_FORWARD_SPEED_KEY, value.id)

    /** The gamepad button that toggles fast forward; the right trigger when never chosen or unreadable. */
    val fastForwardButton: FastForwardButton
        get() = fastForwardButtonOf(string(FAST_FORWARD_BUTTON_KEY))

    /** The gamepad button that switches the screen of a one screen Nintendo DS layout; none when never chosen or unreadable. */
    val dsScreenButton: FastForwardButton
        get() = dsScreenButtonOf(string(DS_SCREEN_BUTTON_KEY))

    /** Whether a game keeps its last seconds so they can be rewound; off when never chosen. */
    var rewindEnabled: Boolean
        get() = boolean(REWIND_ENABLED_KEY, false)
        set(value) = store.set(REWIND_ENABLED_KEY, value.toString())

    /** How far back a rewind can go; ten seconds when never chosen or unreadable. */
    var rewindWindow: RewindWindow
        get() = rewindWindowOf(string(REWIND_WINDOW_KEY))
        set(value) = store.set(REWIND_WINDOW_KEY, value.id)

    /** The gamepad button held to rewind; the left trigger when never chosen or unreadable. */
    val rewindButton: FastForwardButton
        get() = rewindButtonOf(string(REWIND_BUTTON_KEY))

    /** The size in bytes of the last snapshot a game took for rewind, or 0 when none was measured. */
    var rewindSnapshotBytes: Int
        get() = string(REWIND_SNAPSHOT_BYTES_KEY)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        set(value) = store.set(REWIND_SNAPSHOT_BYTES_KEY, value.toString())

    /** The opacity saved before touch profiles had their own: read-only, used by a profile with none. */
    val touchOpacity: Float
        get() =
            float(TOUCH_OPACITY_KEY, MAX_TOUCH_OPACITY).coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)

    /** The id of the external emulator [system]'s games open in, or null for the built-in core. */
    fun externalEmulator(system: String): String? = string(EXTERNAL_EMULATOR_KEY + system)

    fun setExternalEmulator(
        system: String,
        id: String?,
    ) = store.set(EXTERNAL_EMULATOR_KEY + system, id)

    /** The core running [system]'s games: the one stored when the system offers it, else its default. */
    fun chosenCore(system: String): Core? = chosenCoreOf(system, string(CORE_KEY + system))

    fun setCore(
        system: String,
        core: Core,
    ) = store.set(CORE_KEY + system, storedCoreOf(system, core))

    fun slowWarningSilenced(system: String): Boolean = boolean(SLOW_WARNING_SILENCED_KEY + system, false)

    fun silenceSlowWarning(system: String) = store.set(SLOW_WARNING_SILENCED_KEY + system, true.toString())

    /** How the picture of [system] is drawn; the default for whatever was never chosen or cannot be read. */
    fun display(system: String): DisplaySettings =
        displaySettingsOf(
            system = system,
            filterId = string(DISPLAY_FILTER_KEY + system),
            hdMode = boolean(DISPLAY_HD_KEY + system, defaultDisplayOf(system).hdMode),
            qualityId = string(DISPLAY_HD_QUALITY_KEY + system),
            aspectId = string(DISPLAY_ASPECT_KEY + system),
            integerScaling =
                boolean(DISPLAY_INTEGER_KEY + system, defaultDisplayOf(system).integerScaling),
            dsScreens = dsScreens(system),
            sideBands = boolean(DISPLAY_BANDS_KEY + system, defaultDisplayOf(system).sideBands),
            sideBandWidth = string(DISPLAY_BANDS_WIDTH_KEY + system)?.toIntOrNull(),
            positionId = string(DISPLAY_POSITION_KEY + system),
        )

    private fun dsScreens(system: String): DsScreensSetting =
        dsScreensOf(
            DsStoredIds(
                portraitLayout = string(DISPLAY_DS_LAYOUT_PORTRAIT_KEY + system),
                landscapeLayout = string(DISPLAY_DS_LAYOUT_LANDSCAPE_KEY + system),
                portraitSwap = string(DISPLAY_DS_SWAP_PORTRAIT_KEY + system),
                landscapeSwap = string(DISPLAY_DS_SWAP_LANDSCAPE_KEY + system),
                hybridRatio = string(DISPLAY_DS_HYBRID_KEY + system),
                gap = string(DISPLAY_DS_GAP_KEY + system),
                legacyLayout = string(LEGACY_DS_LAYOUT_KEY + system),
                legacySwap = string(LEGACY_DS_SWAP_KEY + system),
            ),
        )

    fun setDisplay(
        system: String,
        value: DisplaySettings,
    ) {
        store.setAll(
            mapOf(
                DISPLAY_FILTER_KEY + system to value.filter.id,
                DISPLAY_HD_KEY + system to value.hdMode.toString(),
                DISPLAY_HD_QUALITY_KEY + system to value.hdQuality.id,
                DISPLAY_ASPECT_KEY + system to value.aspect.id,
                DISPLAY_INTEGER_KEY + system to value.integerScaling.toString(),
                DISPLAY_DS_LAYOUT_PORTRAIT_KEY + system to value.dsScreens.portrait.layout.id,
                DISPLAY_DS_LAYOUT_LANDSCAPE_KEY + system to value.dsScreens.landscape.layout.id,
                DISPLAY_DS_SWAP_PORTRAIT_KEY + system to
                    value.dsScreens.portrait.swap
                        .toString(),
                DISPLAY_DS_SWAP_LANDSCAPE_KEY + system to
                    value.dsScreens.landscape.swap
                        .toString(),
                DISPLAY_DS_HYBRID_KEY + system to value.dsScreens.hybridRatio.id,
                DISPLAY_DS_GAP_KEY + system to value.dsScreens.gap.id,
                DISPLAY_BANDS_KEY + system to value.sideBands.toString(),
                DISPLAY_BANDS_WIDTH_KEY + system to value.sideBandWidth.toString(),
                DISPLAY_POSITION_KEY + system to value.picturePosition.id,
            ),
        )
    }
}

private const val SETTINGS_FILE = "settings.properties"

internal fun settingsFile(context: Context): SettingsFile =
    SettingsFile(File(context.filesDir, SETTINGS_FILE)) { legacyPreferences(context) }

/** Every value of the former "settings" preferences as text; they are left in place. */
private fun legacyPreferences(context: Context): Map<String, String> {
    val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val values = mutableMapOf<String, String>()
    for ((key, value) in preferences.all) {
        if (value != null) {
            values[key] = value.toString()
        }
    }
    return values
}
