package dev.neolao.omniretro.cover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val BASE =
    "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Game_Boy_Advance/master/Named_Boxarts/"

class CoverTest {
    @Test
    fun `builds the box art url with spaces and commas encoded and parentheses kept`() {
        assertEquals(
            BASE + "Pokemon%20-%20Emerald%20Version%20(USA%2C%20Europe).png",
            coverUrl("gba", "Pokemon - Emerald Version (USA, Europe)"),
        )
    }

    @Test
    fun `replaces the characters libretro forbids in a file name with underscores`() {
        assertEquals(BASE + "A_B_C_D_E_F_G_H_I_J_K.png", coverUrl("gba", "A&B*C/D:E`F<G>H?I\\J|K"))
    }

    @Test
    fun `encodes non ascii characters as utf-8 bytes`() {
        assertEquals(BASE + "Pok%C3%A9mon.png", coverUrl("gba", "Pokémon"))
    }

    @Test
    fun `has no url for an unknown system`() {
        assertNull(coverUrl("dreamcast", "Zelda"))
    }

    @Test
    fun `initials keep up to three capitals and digits outside parentheses`() {
        assertEquals("PEV", coverInitials("Pokemon - Emerald Version (USA, Europe)"))
        assertEquals("S&K", coverInitials("Sonic & Knuckles Extra"))
        assertEquals("F1R", coverInitials("F1 Race 2 (Rev A) Plus"))
    }

    @Test
    fun `initials fall back to the first non blank character in capital`() {
        assertEquals("P", coverInitials("  pokemon (USA)"))
    }

    @Test
    fun `initials are empty for a blank title`() {
        assertEquals("", coverInitials("   "))
    }

    @Test
    fun `hue is stable and within the colour wheel`() {
        assertEquals(coverHue("Metroid Fusion"), coverHue("Metroid Fusion"))
        assertTrue(coverHue("Metroid Fusion") in 0..359)
        assertTrue(coverHue("") in 0..359)
        assertEquals(225, coverHue("ab"))
        assertNotEquals(coverHue("ab"), coverHue("ac"))
    }

    @Test
    fun `missing covers remember only the urls added`() {
        val missing = MissingCovers()
        assertTrue("a" !in missing)
        missing.add("a")
        assertTrue("a" in missing)
        assertTrue("b" !in missing)
    }

    @Test
    fun `the player's cover wins over a fetched one and a fetched one needs covers on`() {
        val own = KeptCover(java.io.File("own"), 1)
        val fetched = KeptCover(java.io.File("fetched"), 2)
        assertEquals(own, keptCoverOf(own, fetched, true))
        assertEquals(own, keptCoverOf(own, fetched, false))
        assertEquals(fetched, keptCoverOf(null, fetched, true))
        assertNull(keptCoverOf(null, fetched, false))
    }
}
