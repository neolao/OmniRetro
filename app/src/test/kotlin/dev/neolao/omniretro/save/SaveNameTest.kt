package dev.neolao.omniretro.save

import org.junit.Assert.assertEquals
import org.junit.Test

class SaveNameTest {
    @Test
    fun `gba and zip of the same game share one save file name`() {
        assertEquals("Kurukuru Kururin (Europe).srm", saveFileName(gameName("Kurukuru Kururin (Europe).gba")))
        assertEquals("Kurukuru Kururin (Europe).srm", saveFileName(gameName("Kurukuru Kururin (Europe).zip")))
    }

    @Test
    fun `only the last extension is replaced`() {
        assertEquals("Mr. Game v1.2", gameName("Mr. Game v1.2.gba"))
    }

    @Test
    fun `a name without extension is kept whole`() {
        assertEquals("game.srm", saveFileName(gameName("game")))
    }

    @Test
    fun `path separators are dropped so the name cannot escape the folder`() {
        assertEquals("evil", gameName("../../evil.gba"))
        assertEquals("evil", gameName("..\\..\\evil.gba"))
        assertEquals("evil.srm", saveFileName(gameName("a/b\\evil.zip")))
    }
}
