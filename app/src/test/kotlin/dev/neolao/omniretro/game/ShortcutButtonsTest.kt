package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.settings.FastForwardButton
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutButtonsTest {
    @Test
    fun `the left trigger is no shortcut on the atari 2600 whatever the shortcut`() {
        val shortcut = shortcutButtonOn("atari2600", FastForwardButton.L2)

        assertEquals(FastForwardButton.NONE, shortcut)
        assertEquals(emptyList<Int>(), shortcut.axes)
        assertEquals(false, shortcut.matches(android.view.KeyEvent.KEYCODE_BUTTON_L2))
    }

    @Test
    fun `the left trigger stays a shortcut on every other console`() {
        for (system in KNOWN_SYSTEMS.filter { it != "atari2600" }) {
            assertEquals(system, FastForwardButton.L2, shortcutButtonOn(system, FastForwardButton.L2))
        }
    }

    @Test
    fun `a button the pad does not use is unchanged on the atari 2600`() {
        assertEquals(FastForwardButton.R2, shortcutButtonOn("atari2600", FastForwardButton.R2))
        assertEquals(FastForwardButton.NONE, shortcutButtonOn("atari2600", FastForwardButton.NONE))
    }

    @Test
    fun `a system with no known pad keeps every shortcut`() {
        assertEquals(FastForwardButton.L2, shortcutButtonOn("unknown", FastForwardButton.L2))
    }

    @Test
    fun `no console pad uses a button the shortcuts could take except the 2600 left trigger`() {
        val reserved =
            KNOWN_SYSTEMS.flatMap { system ->
                FastForwardButton.entries
                    .filter { it != FastForwardButton.NONE && shortcutButtonOn(system, it) == FastForwardButton.NONE }
                    .map { system to it }
            }

        assertEquals(listOf("atari2600" to FastForwardButton.L2), reserved)
    }
}
