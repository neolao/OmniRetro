package dev.neolao.omniretro.settings

import android.content.Context

private const val SAVE_FOLDER_KEY = "save_folder_uri"

/** The user's settings, kept in the app's preferences. */
class Settings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** The picked save folder as a tree URI, or null for app storage. */
    var saveFolderUri: String?
        get() = preferences.getString(SAVE_FOLDER_KEY, null)
        set(value) = preferences.edit().putString(SAVE_FOLDER_KEY, value).apply()
}
