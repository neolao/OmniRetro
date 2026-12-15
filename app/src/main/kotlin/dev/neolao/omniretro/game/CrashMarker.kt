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
    /** Pid of the game process that wrote the marker; 0 for a marker written before this field existed. */
    val pid: Int = 0,
    /** The library key of the game, null for a game opened outside the library or a marker written before it. */
    val gameKey: String? = null,
    /** The library file name of the game (the zip for a zipped game), null for a game opened outside the library. */
    val romName: String? = null,
    /** Name shown to the player: library title, else the extension-less file name; null for a marker written before it. */
    val gameTitle: String? = null,
    /** The document a disc game is read from in place, null for a game copied to [romPath]. */
    val romUri: String? = null,
) {
    /** [gameTitle], or [gameName] for a marker written before it. */
    val shownName: String
        get() = gameTitle ?: gameName
}

private const val MARKER_NAME = "game-running.properties"
private const val SYSTEM = "system"
private const val CORE = "core"
private const val ROM_PATH = "rom_path"
private const val GAME_NAME = "game_name"
private const val LAUNCH_ID = "launch_id"
private const val PID = "pid"
private const val GAME_KEY = "game_key"
private const val ROM_NAME = "rom_name"
private const val GAME_TITLE = "game_title"
private const val ROM_URI = "rom_uri"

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
    properties.setProperty(PID, marker.pid.toString())
    if (marker.gameKey != null) {
        properties.setProperty(GAME_KEY, marker.gameKey)
    }
    if (marker.romName != null) {
        properties.setProperty(ROM_NAME, marker.romName)
    }
    if (marker.gameTitle != null) {
        properties.setProperty(GAME_TITLE, marker.gameTitle)
    }
    if (marker.romUri != null) {
        properties.setProperty(ROM_URI, marker.romUri)
    }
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
    val pid = properties.getProperty(PID)?.toIntOrNull() ?: 0
    return CrashMarker(
        system,
        core,
        romPath,
        gameName,
        launchId,
        pid,
        properties.getProperty(GAME_KEY),
        properties.getProperty(ROM_NAME),
        properties.getProperty(GAME_TITLE),
        properties.getProperty(ROM_URI),
    )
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

// ApplicationExitInfo reason codes, kept as plain Ints so the decision stays JVM-testable.
const val REASON_CRASH = 4
const val REASON_CRASH_NATIVE = 5
const val REASON_ANR = 6

/** How a game process ended, from the system exit records (Android 11 and later). */
data class GameExit(
    val pid: Int,
    val reason: Int,
)

/**
 * A marker with no game process left means the game screen died without closing.
 * [gameExits] are the exit records of game processes, null when the system keeps none (before Android 11).
 * When the record of the marker's own process is there, only a crash or an ANR counts:
 * a force stop or a normal kill leaves the marker behind without any crash.
 * No record yet for that process: show the screen rather than lose a crash.
 */
fun showCrashScreen(
    marker: CrashMarker?,
    gameProcessRunning: Boolean,
    gameExits: List<GameExit>?,
): Boolean {
    if (marker == null || gameProcessRunning) {
        return false
    }
    if (gameExits == null) {
        return true
    }
    val exit = gameExits.firstOrNull { it.pid == marker.pid }
    if (exit == null) {
        return true
    }
    return exit.reason in listOf(REASON_CRASH, REASON_CRASH_NATIVE, REASON_ANR)
}
