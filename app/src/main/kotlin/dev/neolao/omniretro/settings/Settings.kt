package dev.neolao.omniretro.settings

import android.content.Context
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.displaySettingsOf
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.decodeCustomLayout
import dev.neolao.omniretro.touch.encode
import java.io.File

private const val SAVE_FOLDER_KEY = "save_folder_uri"
private const val ROM_FOLDERS_KEY = "rom_folder_uris"
private const val VIBRATE_ON_TOUCH_KEY = "vibrate_on_touch"
private const val DOWNLOAD_COVERS_KEY = "download_covers"
private const val RESUME_WHERE_LEFT_KEY = "resume_where_left"
private const val GAME_ORIENTATION_KEY = "game_orientation"
private const val FAST_FORWARD_SPEED_KEY = "fast_forward_speed"
private const val FAST_FORWARD_BUTTON_KEY = "fast_forward_button"
private const val DISPLAY_FILTER_KEY = "display_filter_"
private const val DISPLAY_HD_KEY = "display_hd_"
private const val DISPLAY_HD_QUALITY_KEY = "display_hd_quality_"
private const val DISPLAY_ASPECT_KEY = "display_aspect_"
private const val DISPLAY_INTEGER_KEY = "display_integer_"
private const val TOUCH_LAYOUT_KEY = "touch_layout_v1_"
private const val TOUCH_OPACITY_KEY = "touch_opacity"
private const val ROM_FOLDERS_SEPARATOR = '\n'

/** The user's settings, kept in a file every process of the app reads fresh. */
class Settings(
    context: Context,
) {
    private val store = settingsFile(context.applicationContext)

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

    /** Whether the box art of the games is downloaded; off shows the placeholders only. */
    var downloadCovers: Boolean
        get() = boolean(DOWNLOAD_COVERS_KEY, true)
        set(value) = store.set(DOWNLOAD_COVERS_KEY, value.toString())

    /** Whether a game is written on leaving and picked up again where it was left. */
    var resumeWhereLeft: Boolean
        get() = boolean(RESUME_WHERE_LEFT_KEY, true)
        set(value) = store.set(RESUME_WHERE_LEFT_KEY, value.toString())

    /** How the game screen turns; auto when never chosen or unreadable. */
    var gameOrientation: GameOrientation
        get() = gameOrientationOf(string(GAME_ORIENTATION_KEY))
        set(value) = store.set(GAME_ORIENTATION_KEY, value.id)

    /** How fast the game runs while fast forward is on; times two when never chosen or unreadable. */
    var fastForwardSpeed: FastForwardSpeed
        get() = fastForwardSpeedOf(string(FAST_FORWARD_SPEED_KEY))
        set(value) = store.set(FAST_FORWARD_SPEED_KEY, value.id)

    /** The gamepad button that toggles fast forward; the right trigger when never chosen or unreadable. */
    var fastForwardButton: FastForwardButton
        get() = fastForwardButtonOf(string(FAST_FORWARD_BUTTON_KEY))
        set(value) = store.set(FAST_FORWARD_BUTTON_KEY, value.id)

    /** How opaque the touch controls are while playing, from [MIN_TOUCH_OPACITY] to [MAX_TOUCH_OPACITY]. */
    var touchOpacity: Float
        get() =
            float(TOUCH_OPACITY_KEY, MAX_TOUCH_OPACITY).coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)
        set(value) =
            store.set(TOUCH_OPACITY_KEY, value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY).toString())

    /** The touch layout the player made for [system] in an orientation, or null for the default or an unreadable one. */
    fun touchLayout(
        system: String,
        landscape: Boolean,
    ): CustomLayout? = decodeCustomLayout(string(touchLayoutKey(system, landscape)))

    fun setTouchLayout(
        system: String,
        landscape: Boolean,
        value: CustomLayout,
    ) {
        store.set(touchLayoutKey(system, landscape), value.encode())
    }

    fun clearTouchLayout(
        system: String,
        landscape: Boolean,
    ) {
        store.set(touchLayoutKey(system, landscape), null)
    }

    private fun touchLayoutKey(
        system: String,
        landscape: Boolean,
    ): String {
        var orientation = "portrait"
        if (landscape) {
            orientation = "landscape"
        }
        return "$TOUCH_LAYOUT_KEY${system}_$orientation"
    }

    /** How the picture of [system] is drawn; the default for whatever was never chosen or cannot be read. */
    fun display(system: String): DisplaySettings =
        displaySettingsOf(
            filterId = string(DISPLAY_FILTER_KEY + system),
            hdMode = boolean(DISPLAY_HD_KEY + system, DisplaySettings.DEFAULT.hdMode),
            qualityId = string(DISPLAY_HD_QUALITY_KEY + system),
            aspectId = string(DISPLAY_ASPECT_KEY + system),
            integerScaling =
                boolean(DISPLAY_INTEGER_KEY + system, DisplaySettings.DEFAULT.integerScaling),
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
            ),
        )
    }
}

private const val SETTINGS_FILE = "settings.properties"

private fun settingsFile(context: Context): SettingsFile =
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
