package dev.neolao.omniretro.game

import dev.neolao.omniretro.save.SaveRead
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DsvOfferTest {
    @Test
    fun `a DS game without a save looks for a DeSmuME save`() {
        assertTrue(looksForDsv("nds", SaveRead.Missing))
    }

    @Test
    fun `a DS game with a save does not look for a DeSmuME save`() {
        assertFalse(looksForDsv("nds", SaveRead.Loaded(byteArrayOf(1))))
    }

    @Test
    fun `a DS game whose save cannot be read does not look for a DeSmuME save`() {
        assertFalse(looksForDsv("nds", SaveRead.Unreadable(IOException("broken"))))
    }

    @Test
    fun `a game of another system never looks for a DeSmuME save`() {
        assertFalse(looksForDsv("gba", SaveRead.Missing))
    }
}
