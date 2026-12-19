package dev.neolao.omniretro.home

import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.LibraryState
import dev.neolao.omniretro.library.crcText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameShortcutTest {
    @Test
    fun `shortcutKeyOf reads the system and the eight digit crc`() {
        assertEquals(GameKey("gba", 0x00ABCDEFL), shortcutKeyOf("gba", "00abcdef"))
    }

    @Test
    fun `shortcutKeyOf reads upper case hex digits`() {
        assertEquals(GameKey("nes", 0xDEADBEEFL), shortcutKeyOf("nes", "DEADBEEF"))
    }

    @Test
    fun `shortcutKeyOf refuses a system the app does not know`() {
        assertNull(shortcutKeyOf("dreamcast", "00abcdef"))
    }

    @Test
    fun `shortcutKeyOf refuses a malformed crc`() {
        assertNull(shortcutKeyOf("gba", "xyz"))
        assertNull(shortcutKeyOf("gba", "abcdef"))
        assertNull(shortcutKeyOf("gba", "-0000001"))
        assertNull(shortcutKeyOf("gba", "000abcdef"))
    }

    @Test
    fun `shortcutKeyOf refuses missing extras`() {
        assertNull(shortcutKeyOf(null, "00abcdef"))
        assertNull(shortcutKeyOf("gba", null))
        assertNull(shortcutKeyOf(null, null))
    }

    @Test
    fun `shortcutKeyOf reads back the crc text of a game`() {
        assertEquals(GameKey("gba", 0x0000ABCDL), shortcutKeyOf("gba", crcText(0x0000ABCDL)))
    }

    private val wanted = GameKey("gba", 0x1234L)
    private val game = Game("Title", "A", "t.gba", "t.gba", "gba", 0x1234L)

    @Test
    fun `lookupShortcutGame finds the game before any scan finished`() {
        val state = LibraryState(games = listOf(game), loaded = true, completedScans = 3)
        assertEquals(ShortcutLookup.Found(game), lookupShortcutGame(wanted, state, scansBefore = 3))
    }

    @Test
    fun `lookupShortcutGame waits for the stored index`() {
        assertEquals(ShortcutLookup.Wait, lookupShortcutGame(wanted, LibraryState(), scansBefore = 0))
    }

    @Test
    fun `lookupShortcutGame waits for a scan after the shortcut opened even when an earlier one finished`() {
        val state = LibraryState(loaded = true, scanned = true, completedScans = 2)
        assertEquals(ShortcutLookup.Wait, lookupShortcutGame(wanted, state, scansBefore = 2))
    }

    @Test
    fun `lookupShortcutGame gives up once a later scan finished without the game`() {
        val state = LibraryState(loaded = true, scanned = true, completedScans = 3)
        assertEquals(ShortcutLookup.Gone, lookupShortcutGame(wanted, state, scansBefore = 2))
    }
}
