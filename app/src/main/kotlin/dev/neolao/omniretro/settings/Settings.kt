package dev.neolao.omniretro.settings

import android.content.Context
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.displaySettingsOf
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.MAX_TOUCH_OPACITY
import dev.neolao.omniretro.touch.MIN_TOUCH_OPACITY
import dev.neolao.omniretro.touch.decodeCustomLayout
import dev.neolao.omniretro.touch.encode

private const val SAVE_FOLDER_KEY = "save_folder_uri"
private const val ROM_FOLDERS_KEY = "rom_folder_uris"
private const val VIBRATE_ON_TOUCH_KEY = "vibrate_on_touch"
private const val DOWNLOAD_COVERS_KEY = "download_covers"
private const val RESUME_WHERE_LEFT_KEY = "resume_where_left"
private const val DISPLAY_FILTER_KEY = "display_filter_"
private const val DISPLAY_HD_KEY = "display_hd_"
private const val DISPLAY_HD_QUALITY_KEY = "display_hd_quality_"
private const val DISPLAY_ASPECT_KEY = "display_aspect_"
private const val DISPLAY_INTEGER_KEY = "display_integer_"
private const val TOUCH_LAYOUT_KEY = "touch_layout_v1_"
private const val TOUCH_OPACITY_KEY = "touch_opacity"
private const val ROM_FOLDERS_SEPARATOR = '\n'

/** The user's settings, kept in the app's preferences. */
class Settings(
    context: Context,
) {
    private val preferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** The picked save folder as a tree URI, or null for app storage. */
    var saveFolderUri: String?
        get() = preferences.getString(SAVE_FOLDER_KEY, null)
        set(value) = preferences.edit().putString(SAVE_FOLDER_KEY, value).apply()

    /** The picked ROM folders as tree URIs, in the order they were added. */
    var romFolderUris: List<String>
        get() {
            val stored = preferences.getString(ROM_FOLDERS_KEY, "").orEmpty()
            return stored.split(ROM_FOLDERS_SEPARATOR).filter { it.isNotEmpty() }
        }
        set(value) {
            val stored = value.joinToString(ROM_FOLDERS_SEPARATOR.toString())
            preferences.edit().putString(ROM_FOLDERS_KEY, stored).apply()
        }

    /** Whether a press on the touch controls vibrates the device. */
    var vibrateOnTouch: Boolean
        get() = preferences.getBoolean(VIBRATE_ON_TOUCH_KEY, true)
        set(value) = preferences.edit().putBoolean(VIBRATE_ON_TOUCH_KEY, value).apply()

    /** Whether the box art of the games is downloaded; off shows the placeholders only. */
    var downloadCovers: Boolean
        get() = preferences.getBoolean(DOWNLOAD_COVERS_KEY, true)
        set(value) = preferences.edit().putBoolean(DOWNLOAD_COVERS_KEY, value).apply()

    /** Whether a game is written on leaving and picked up again where it was left. */
    var resumeWhereLeft: Boolean
        get() = preferences.getBoolean(RESUME_WHERE_LEFT_KEY, true)
        set(value) = preferences.edit().putBoolean(RESUME_WHERE_LEFT_KEY, value).apply()

    /** How opaque the touch controls are while playing, from [MIN_TOUCH_OPACITY] to [MAX_TOUCH_OPACITY]. */
    var touchOpacity: Float
        get() =
            preferences
                .getFloat(
                    TOUCH_OPACITY_KEY,
                    MAX_TOUCH_OPACITY,
                ).coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)
        set(value) =
            preferences.edit().putFloat(TOUCH_OPACITY_KEY, value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)).apply()

    /** The touch layout the player made for [system] in an orientation, or null for the default or an unreadable one. */
    fun touchLayout(
        system: String,
        landscape: Boolean,
    ): CustomLayout? = decodeCustomLayout(preferences.getString(touchLayoutKey(system, landscape), null))

    fun setTouchLayout(
        system: String,
        landscape: Boolean,
        value: CustomLayout,
    ) {
        preferences.edit().putString(touchLayoutKey(system, landscape), value.encode()).apply()
    }

    fun clearTouchLayout(
        system: String,
        landscape: Boolean,
    ) {
        preferences.edit().remove(touchLayoutKey(system, landscape)).apply()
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
            filterId = preferences.getString(DISPLAY_FILTER_KEY + system, null),
            hdMode = preferences.getBoolean(DISPLAY_HD_KEY + system, DisplaySettings.DEFAULT.hdMode),
            qualityId = preferences.getString(DISPLAY_HD_QUALITY_KEY + system, null),
            aspectId = preferences.getString(DISPLAY_ASPECT_KEY + system, null),
            integerScaling =
                preferences.getBoolean(DISPLAY_INTEGER_KEY + system, DisplaySettings.DEFAULT.integerScaling),
        )

    fun setDisplay(
        system: String,
        value: DisplaySettings,
    ) {
        preferences
            .edit()
            .putString(DISPLAY_FILTER_KEY + system, value.filter.id)
            .putBoolean(DISPLAY_HD_KEY + system, value.hdMode)
            .putString(DISPLAY_HD_QUALITY_KEY + system, value.hdQuality.id)
            .putString(DISPLAY_ASPECT_KEY + system, value.aspect.id)
            .putBoolean(DISPLAY_INTEGER_KEY + system, value.integerScaling)
            .apply()
    }
}
