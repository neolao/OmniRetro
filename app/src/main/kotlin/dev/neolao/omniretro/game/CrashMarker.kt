package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.DiscFile
import java.io.File
import java.io.IOException
import java.util.Properties

/** What the game screen was started with: enough to start the same game again. */
data class CrashMarker(
    val system: String,
    val core: String,
    val romPath: String,
    /** The name the game's saves and states carry: the set's name for a disc set, the file's base name otherwise. */
    val saveBaseName: String,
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
    /** The files a disc game is read from in place, in order; empty for a game copied to [romPath]. */
    val discFiles: List<DiscFile> = emptyList(),
    /** The disc entries of a disc game, one per disc in order; empty for another game or a marker written before it. */
    val discNames: List<String> = emptyList(),
) {
    /** [gameTitle], or [saveBaseName] for a marker written before it. */
    val shownName: String
        get() = gameTitle ?: saveBaseName
}

private const val MARKER_NAME = "game-running.properties"
private const val SYSTEM = "system"
private const val CORE = "core"
private const val ROM_PATH = "rom_path"
private const val SAVE_BASE_NAME = "game_name"
private const val LAUNCH_ID = "launch_id"
private const val PID = "pid"
private const val GAME_KEY = "game_key"
private const val ROM_NAME = "rom_name"
private const val GAME_TITLE = "game_title"
private const val DISC_COUNT = "disc_count"
private const val DISC_PATH = "disc_path_"
private const val DISC_URI = "disc_uri_"
private const val DISC_NAME_COUNT = "disc_name_count"
private const val DISC_NAME = "disc_name_"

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
    properties.setProperty(SAVE_BASE_NAME, marker.saveBaseName)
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
    properties.setProperty(DISC_COUNT, marker.discFiles.size.toString())
    for ((position, file) in marker.discFiles.withIndex()) {
        properties.setProperty(DISC_PATH + position, file.virtualPath)
        properties.setProperty(DISC_URI + position, file.documentUri)
    }
    properties.setProperty(DISC_NAME_COUNT, marker.discNames.size.toString())
    for ((position, name) in marker.discNames.withIndex()) {
        properties.setProperty(DISC_NAME + position, name)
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
    val saveBaseName = properties.getProperty(SAVE_BASE_NAME)
    val launchId = properties.getProperty(LAUNCH_ID)
    if (system == null || core == null || romPath == null || saveBaseName == null || launchId == null) {
        return null
    }
    val pid = properties.getProperty(PID)?.toIntOrNull() ?: 0
    val discFiles = discFilesOf(properties)
    val discNames = discNamesOf(properties)
    if (discFiles == null || discNames == null) {
        return null
    }
    return CrashMarker(
        system,
        core,
        romPath,
        saveBaseName,
        launchId,
        pid,
        properties.getProperty(GAME_KEY),
        properties.getProperty(ROM_NAME),
        properties.getProperty(GAME_TITLE),
        discFiles,
        discNames,
    )
}

/** The disc files the marker holds, empty when it holds none; null when one of them is incomplete. */
private fun discFilesOf(properties: Properties): List<DiscFile>? {
    val count = properties.getProperty(DISC_COUNT)?.toIntOrNull() ?: 0
    val files = ArrayList<DiscFile>()
    for (position in 0 until count) {
        val path = properties.getProperty(DISC_PATH + position)
        val uri = properties.getProperty(DISC_URI + position)
        if (path == null || uri == null) {
            return null
        }
        files += DiscFile(path, uri)
    }
    return files
}

/** The disc names the marker holds, empty when it holds none; null when one of them is missing. */
private fun discNamesOf(properties: Properties): List<String>? {
    val count = properties.getProperty(DISC_NAME_COUNT)?.toIntOrNull() ?: 0
    val names = ArrayList<String>()
    for (position in 0 until count) {
        val name = properties.getProperty(DISC_NAME + position)
        if (name == null) {
            return null
        }
        names += name
    }
    return names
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
