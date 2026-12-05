package dev.neolao.omniretro.game

import dev.neolao.omniretro.settings.GameId
import dev.neolao.omniretro.settings.gameKey
import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchKeyTest {
    @Test
    fun `the library key is kept when the launch carries one`() {
        assertEquals("gba:0badf00d", launchKey("gba:0badf00d", "/cache/rom/Zelda.gba"))
    }

    @Test
    fun `a launch without a key uses the ROM file name`() {
        assertEquals("Zelda.gba", launchKey(null, "/cache/rom/Zelda.gba"))
    }

    @Test
    fun `a zipped game keeps the library file name for the config folder, not the entry name`() {
        val library = GameId("gba", "gba:1", "Zelda.zip", "Zelda", "mgba")
        val screen = GameId("gba", "gba:1", configRomName("Zelda.zip", "/cache/rom/Zelda (EU).gba"), "Zelda", "mgba")
        assertEquals(gameKey(library), gameKey(screen))
    }

    @Test
    fun `a launch without a library file name uses the ROM file name for the config folder`() {
        assertEquals("Zelda.gba", configRomName(null, "/cache/rom/Zelda.gba"))
    }
}
