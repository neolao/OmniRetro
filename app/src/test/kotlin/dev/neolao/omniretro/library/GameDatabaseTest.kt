package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
}
