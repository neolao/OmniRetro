package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class ArcadeListTest {
    private val tsv =
        "# source: somewhere\n" +
            "00021629\tMetal Slug 3 (NGH-2560)\tmslug3h\tmslug3\tneogeo\t304\t224\th\n" +
            "00034A77\tGardia\tgardia\t\t\t224\t256\tv\n" +
            "too\tshort\n" +
            "ZZZZ1234\tNot Hex\tx\t\t\t1\t1\th\n" +
            "0000ABCD\tBad Size\tbad\t\t\twide\t1\th\n"

    private fun load() = ArcadeList.parse(tsv.byteInputStream())

    @Test
    fun `reads the title parent bios and size of a clone that needs a bios`() {
        val game = load().game(0x00021629L)

        assertEquals(ArcadeGame("Metal Slug 3 (NGH-2560)", "mslug3h", "mslug3", "neogeo", 304, 224, false), game)
    }

    @Test
    fun `reads a vertical game with no parent and no bios`() {
        val game = load().game(0x00034A77L)

        assertEquals(ArcadeGame("Gardia", "gardia", "", "", 224, 256, true), game)
    }

    @Test
    fun `skips comments and malformed lines`() {
        assertNull(load().game(0xABCDL))
        assertNull(load().game(0x12345678L))
    }

    @Test
    fun `the key of a zip name is the crc of its lowercase name, whatever the case of the name and extension`() {
        // CRC32 of "gridlee" computed independently with python zlib.crc32.
        assertEquals(0xD16E4CC6L, arcadeKey("gridlee.zip"))
        assertEquals(0xD16E4CC6L, arcadeKey("Gridlee.ZIP"))
    }

    @Test
    fun `the shipped list finds a game by its name key and keeps every data line`() {
        val file = File("src/main/assets/gamedb/arcade.tsv")
        val list = file.inputStream().use { ArcadeList.parse(it) }
        val dataLines = file.readLines().filter { !it.startsWith("#") && it.isNotBlank() }

        assertEquals("Gridlee", list.game(arcadeKey("gridlee.zip"))?.title)
        assertEquals("neogeo", list.game(arcadeKey("mslug3h.zip"))?.bios)
        assertEquals(true, list.game(arcadeKey("gardia.zip"))?.vertical)
        assertEquals(true, dataLines.all { list.game(it.substringBefore('\t').toLong(16)) != null })
    }

    @Test
    fun `the shipped list also serves the title lookup of the game database`() {
        val db = File("src/main/assets/gamedb/arcade.tsv").inputStream().use { GameDatabase.parse(it) }

        assertEquals("Gridlee", db.title(0xD16E4CC6L))
    }

    @Test
    fun `the key ignores the case of the zip extension`() {
        // CRC32 of "gridlee" computed independently with python zlib.crc32.
        assertEquals(0xD16E4CC6L, arcadeKey("gridlee.zip"))
        assertEquals(0xD16E4CC6L, arcadeKey("Gridlee.Zip"))
    }
}
