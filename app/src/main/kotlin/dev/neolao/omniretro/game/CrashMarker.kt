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
    /** Tells the launches of the game screen apart: a screen clears only its own marker. */
    val launchId: String,
)

private const val MARKER_NAME = "game-running.properties"
private const val SYSTEM = "system"
private const val CORE = "core"
private const val ROM_PATH = "rom_path"
private const val GAME_NAME = "game_name"
private const val LAUNCH_ID = "launch_id"

fun crashMarkerFile(dir: File): File = File(dir, MARKER_NAME)

/** Replaces the marker whole through a rename, so a crash while writing never leaves a truncated one. */
fun writeCrashMarker(
    dir: File,
    marker: CrashMarker,
) {
    val properties = Properties()
    properties.setProperty(SYSTEM, marker.system)
    properties.setProperty(CORE, marker.core)
    properties.setProperty(ROM_PATH, marker.romPath)
    properties.setProperty(GAME_NAME, marker.gameName)
    properties.setProperty(LAUNCH_ID, marker.launchId)
    val temp = File(dir, "$MARKER_NAME.tmp")
    try {
        temp.outputStream().use { properties.store(it, null) }
        if (!temp.renameTo(crashMarkerFile(dir))) {
            throw IOException("Cannot replace the crash marker")
        }
    } catch (failure: IOException) {
        temp.delete()
        throw failure
    }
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
    val launchId = properties.getProperty(LAUNCH_ID)
    if (system == null || core == null || romPath == null || gameName == null || launchId == null) {
        return null
    }
    return CrashMarker(system, core, romPath, gameName, launchId)
}

fun clearCrashMarker(dir: File) {
    crashMarkerFile(dir).delete()
}

/** Clears the marker only when it belongs to the launch [launchId]: a newer game screen keeps its own. */
fun clearOwnCrashMarker(
    dir: File,
    launchId: String,
) {
    if (readCrashMarker(dir)?.launchId == launchId) {
        clearCrashMarker(dir)
    }
}

/** The game process is killed with its last game screen, so the next game starts in a fresh one. */
fun shouldKillGameProcess(
    liveScreens: Int,
    finishing: Boolean,
): Boolean = liveScreens == 0 && finishing

/** A marker with no game process left means the game screen died without closing. */
fun showCrashScreen(
    marker: CrashMarker?,
    gameProcessRunning: Boolean,
): Boolean = marker != null && !gameProcessRunning
