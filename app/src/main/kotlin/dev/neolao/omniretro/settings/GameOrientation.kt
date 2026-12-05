package dev.neolao.omniretro.settings

import android.content.pm.ActivityInfo

/** How the game screen turns: [requested] is the value handed to the activity. */
enum class GameOrientation(
    val id: String,
    val requested: Int,
) {
    AUTO("auto", ActivityInfo.SCREEN_ORIENTATION_FULL_USER),
    LANDSCAPE("landscape", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
    PORTRAIT("portrait", ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT),
}

/** The orientation stored as [id]; auto for a missing or unknown one. */
fun gameOrientationOf(id: String?): GameOrientation =
    GameOrientation.entries.firstOrNull { it.id == id } ?: GameOrientation.AUTO
