package dev.neolao.omniretro.save

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Test

class SaveNameTest {
    @Test
    fun `gba and zip of the same game share one save file name`() {
        assertEquals("Kurukuru Kururin (Europe).srm", saveFileName(gameName("Kurukuru Kururin (Europe).gba"), "gba"))
        assertEquals("Kurukuru Kururin (Europe).srm", saveFileName(gameName("Kurukuru Kururin (Europe).zip"), "gba"))
    }

    @Test
    fun `only the last extension is replaced`() {
        assertEquals("Mr. Game v1.2", gameName("Mr. Game v1.2.gba"))
    }

    @Test
    fun `a name without extension is kept whole`() {
        assertEquals("game.srm", saveFileName(gameName("game"), "gba"))
    }

    @Test
    fun `path separators are dropped so the name cannot escape the folder`() {
        assertEquals("evil", gameName("../../evil.gba"))
        assertEquals("evil", gameName("..\\..\\evil.gba"))
        assertEquals("evil.srm", saveFileName(gameName("a/b\\evil.zip"), "gba"))
    }

    @Test
    fun `names a Sega CD save as RetroArch does and keeps it among the saves`() {
        val name = saveFileName("Sonic CD (USA)", "segacd")
        assertEquals("Sonic CD (USA).brm", name)
        assertEquals(true, isSaveName(name))
        assertEquals(false, isSaveName("Sonic CD (USA).sync-conflict-20261222-101010-ABC.brm"))
    }

    @Test
    fun `every system names a file the app lists as a save, but the ones that keep folders`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, !savesInFolders(system), isSaveName(saveFileName("Game", system)))
        }
        assertEquals("Game.zip", saveFileName("Game", "psp"))
    }
}
