package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class CrashMarkerTest {
    @get:Rule val temp = TemporaryFolder()

    private val marker =
        CrashMarker("gba", "MGBA", "/cache/rom/Pokémon = Ruby\n[é].gba", "Pokémon: Ruby\\Sapphire=\n#1", "launch-1")

    @Test
    fun `reads back what was written, special characters included`() {
        writeCrashMarker(temp.root, marker)

        assertEquals(marker, readCrashMarker(temp.root))
    }

    @Test
    fun `reads none when no marker was written`() {
        assertNull(readCrashMarker(temp.root))
    }

    @Test
    fun `reads none from a corrupt marker`() {
        crashMarkerFile(temp.root).writeBytes(byteArrayOf(0x5c, 0x75, 0x7a, 0x00, 0x7f, -1))

        assertNull(readCrashMarker(temp.root))
    }

    @Test
    fun `reads none from a marker missing a field`() {
        crashMarkerFile(temp.root).writeText("system=gba\n")

        assertNull(readCrashMarker(temp.root))
    }

    @Test
    fun `clear removes the marker and is harmless without one`() {
        writeCrashMarker(temp.root, marker)

        clearCrashMarker(temp.root)
        clearCrashMarker(temp.root)

        assertNull(readCrashMarker(temp.root))
    }

    @Test
    fun `clears only the marker of its own launch`() {
        writeCrashMarker(temp.root, marker)

        clearOwnCrashMarker(temp.root, "launch-2")
        assertEquals(marker, readCrashMarker(temp.root))

        clearOwnCrashMarker(temp.root, "launch-1")
        assertNull(readCrashMarker(temp.root))
    }

    @Test
    fun `kills the game process only when no screen is left and the last one finishes`() {
        assertTrue(shouldKillGameProcess(liveScreens = 0, finishing = true))
        assertFalse(shouldKillGameProcess(liveScreens = 1, finishing = true))
        assertFalse(shouldKillGameProcess(liveScreens = 0, finishing = false))
    }

    @Test
    fun `a failed write leaves the previous marker whole and no temp file`() {
        writeCrashMarker(temp.root, marker)
        val tempPath = temp.root.resolve("game-running.properties.tmp")
        tempPath.mkdir()

        assertThrows(IOException::class.java) { writeCrashMarker(temp.root, marker.copy(gameName = "Other")) }

        assertEquals(marker, readCrashMarker(temp.root))
        assertEquals(listOf("game-running.properties"), temp.root.list()!!.toList())
    }

    @Test
    fun `shows the crash screen only for a marker with no game process`() {
        assertTrue(showCrashScreen(marker, gameProcessRunning = false, lastGameExit = null))
        assertFalse(showCrashScreen(marker, gameProcessRunning = true, lastGameExit = null))
        assertFalse(showCrashScreen(null, gameProcessRunning = false, lastGameExit = null))
    }

    private fun screenAfterExit(
        reason: Int,
        timestamp: Long = 2_000,
    ) = showCrashScreen(marker.copy(writtenAt = 1_000), false, GameExit(reason, timestamp))

    @Test
    fun `pins the Android exit reason codes`() {
        assertEquals(4, REASON_CRASH)
        assertEquals(5, REASON_CRASH_NATIVE)
        assertEquals(6, REASON_ANR)
    }

    @Test
    fun `shows the crash screen after a java crash, a native crash or an ANR`() {
        assertTrue(screenAfterExit(4))
        assertTrue(screenAfterExit(5))
        assertTrue(screenAfterExit(6))
    }

    @Test
    fun `shows no crash screen after a force stop`() {
        assertFalse(screenAfterExit(10))
    }

    @Test
    fun `shows no crash screen after a normal kill of the game process`() {
        assertFalse(screenAfterExit(2))
    }

    @Test
    fun `shows no crash screen when the crash is older than the marker`() {
        assertFalse(screenAfterExit(5, timestamp = 500))
    }

    @Test
    fun `reads the written time back`() {
        val written = marker.copy(writtenAt = 123_456_789_012L)
        writeCrashMarker(temp.root, written)

        assertEquals(written, readCrashMarker(temp.root))
    }

    @Test
    fun `reads a marker without a written time as older than any exit`() {
        writeCrashMarker(temp.root, marker)
        val file = crashMarkerFile(temp.root)
        file.writeText(file.readLines().filterNot { it.startsWith("written_at") }.joinToString("\n"))

        assertEquals(0L, readCrashMarker(temp.root)?.writtenAt)
        assertTrue(showCrashScreen(readCrashMarker(temp.root), false, GameExit(5, 2_000)))
    }
}
