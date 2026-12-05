package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashMarkerTest {
    @get:Rule val temp = TemporaryFolder()

    private val marker =
        CrashMarker("gba", "MGBA", "/cache/rom/Pokémon = Ruby\n[é].gba", "Pokémon: Ruby\\Sapphire=\n#1")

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
    fun `shows the crash screen only for a marker with no game process`() {
        assertTrue(showCrashScreen(marker, gameProcessRunning = false))
        assertFalse(showCrashScreen(marker, gameProcessRunning = true))
        assertFalse(showCrashScreen(null, gameProcessRunning = false))
    }
}
