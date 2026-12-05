package dev.neolao.omniretro.game

import java.io.File
import java.io.IOException
import java.util.Properties

/** What the game screen was started with: enough to start the same game again. */
data class CrashMarker(
    val system: String,
    val core: String,
    val romPath: String,
    val gameName: String,
)

private const val MARKER_NAME = "game-running.properties"
private const val SYSTEM = "system"
private const val CORE = "core"
private const val ROM_PATH = "rom_path"
private const val GAME_NAME = "game_name"

fun crashMarkerFile(dir: File): File = File(dir, MARKER_NAME)

fun writeCrashMarker(
    dir: File,
    marker: CrashMarker,
) {
    val properties = Properties()
    properties.setProperty(SYSTEM, marker.system)
    properties.setProperty(CORE, marker.core)
    properties.setProperty(ROM_PATH, marker.romPath)
    properties.setProperty(GAME_NAME, marker.gameName)
    crashMarkerFile(dir).outputStream().use { properties.store(it, null) }
}

/** The leftover marker, or null when there is none or it cannot be read. */
fun readCrashMarker(dir: File): CrashMarker? {
    val file = crashMarkerFile(dir)
    if (!file.exists()) {
        return null
    }
    val properties = Properties()
    try {
        file.inputStream().use { properties.load(it) }
    } catch (e: IOException) {
        return null
    } catch (e: IllegalArgumentException) {
        return null
    }
    val system = properties.getProperty(SYSTEM)
    val core = properties.getProperty(CORE)
    val romPath = properties.getProperty(ROM_PATH)
    val gameName = properties.getProperty(GAME_NAME)
    if (system == null || core == null || romPath == null || gameName == null) {
        return null
    }
    return CrashMarker(system, core, romPath, gameName)
}

fun clearCrashMarker(dir: File) {
    crashMarkerFile(dir).delete()
}

/** A marker with no game process left means the game screen died without closing. */
fun showCrashScreen(
    marker: CrashMarker?,
    gameProcessRunning: Boolean,
): Boolean = marker != null && !gameProcessRunning
