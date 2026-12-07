package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class GameDatabaseTest {
    private val tsv =
        "# source: somewhere\n" +
            "0000ABCD\tLow Crc (Japan)\n" +
            "1E2E8937\tAstro Boy\n" +
            "bad line without tab\n" +
            "XYZ12345\tNot Hex\n" +
            "123\tToo Short\n" +
            "FFFFFFFF\tHighest\n" +
            "\n"

    private fun load() = GameDatabase.parse(tsv.byteInputStream())

    @Test
    fun `finds a title by crc including crc with leading zeros`() {
        assertEquals("Low Crc (Japan)", load().title(0xABCDL))
        assertEquals("Astro Boy", load().title(0x1E2E8937L))
        assertEquals("Highest", load().title(0xFFFFFFFFL))
    }

    @Test
    fun `gives null for an unknown crc`() {
        assertNull(load().title(0x12345678L))
    }

    @Test
    fun `ignores malformed lines and comments`() {
        assertNull(load().title(0x123L))
        assertEquals(3, load().size)
    }

    // The tests run in the app module directory.
    private val shipped = File("src/main/assets/gamedb/gba.tsv")

    @Test
    fun `the shipped gba database resolves a known title and keeps every data line`() {
        val dataLines = shipped.readLines().count { !it.startsWith("#") && it.isNotBlank() }
        val db = shipped.inputStream().use { GameDatabase.parse(it) }

        assertEquals("Astro Boy - Omega Factor (Europe) (En,Ja,Fr,De,Es,It)", db.title(0x1E2E8937L))
        assertEquals(dataLines, db.size)
    }

    @Test
    fun `the shipped gba database resolves a crc with leading zeros`() {
        val db = shipped.inputStream().use { GameDatabase.parse(it) }

        assertEquals("Ice Age 2 - The Meltdown (USA)", db.title(0x000206C0L))
    }

    @Test
    fun `every shipped console database resolves a known title and keeps every data line`() {
        val known =
            mapOf(
                "nes" to (0x00046B71L to "Jane Austen's 8-bit Adventure (World) (Demo 3)"),
                "snes" to (0x05FBB855L to "'96 Zenkoku Koukou Soccer Senshuken (Japan)"),
            )
        for ((system, expected) in known) {
            val file = File("src/main/assets/gamedb/$system.tsv")
            val dataLines = file.readLines().count { !it.startsWith("#") && it.isNotBlank() }
            val db = file.inputStream().use { GameDatabase.parse(it) }

            assertEquals(system, expected.second, db.title(expected.first))
            assertEquals(system, dataLines, db.size)
        }
    }

    @Test
    fun `the shipped game boy databases keep every data line`() {
        for (system in listOf("gb", "gbc")) {
            val file = File("src/main/assets/gamedb/$system.tsv")
            val dataLines = file.readLines().count { !it.startsWith("#") && it.isNotBlank() }
            val db = file.inputStream().use { GameDatabase.parse(it) }

            assertEquals(system, dataLines, db.size)
            assertEquals(true, dataLines > 1000)
        }
    }
}
