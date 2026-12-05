package dev.neolao.omniretro.game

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
}
