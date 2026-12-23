package dev.neolao.omniretro.game

import dev.neolao.omniretro.options.MULTITAPS
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.multitapCoreOptions
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val GENESIS_PORT =
    listOf(1 to "MD Joypad 3 Button", 5 to "MD Joypad 6 Button", 773 to "MD Joypad 2 Button")

private val GENESIS_ADAPTERS =
    GENESIS_PORT +
        listOf(
            6 to "MD Joypad 6 Button + Teamplayer",
            7 to "MD Joypad 6 Button + 4-WayPlay",
        )

private val SNES_PORT = listOf(1 to "SNES Joypad", 2 to "SNES Mouse", 3 to "Multitap")

class ControllerTypesTest {
    @Test
    fun `the nes listens to pads 3 and 4 only on its automatic setting and keeps its own on ports 1 and 2`() {
        val offered = listOf(1 to "Auto", 513 to "Gamepad")

        assertNull(controllerIdOf("nes", 0, Multitap.NONE, offered))
        assertNull(controllerIdOf("nes", 1, Multitap.NONE, offered))
        assertEquals(1, controllerIdOf("nes", 2, Multitap.NONE, offered))
        assertEquals(1, controllerIdOf("nes", 3, Multitap.NONE, offered))
    }

    @Test
    fun `mega drive picks the id of the 6 button joypad`() {
        assertEquals(5, controllerIdOf("md", 0, Multitap.NONE, GENESIS_PORT))
    }

    @Test
    fun `no id when the core does not offer the controller`() {
        assertNull(controllerIdOf("md", 0, Multitap.NONE, listOf(1 to "MD Joypad 3 Button")))
        assertNull(controllerIdOf("md", 0, Multitap.NONE, emptyList()))
    }

    @Test
    fun `no id for a system without a row`() {
        assertNull(controllerIdOf("gba", 0, Multitap.NONE, GENESIS_PORT))
        assertNull(controllerIdOf("sms", 0, Multitap.NONE, GENESIS_PORT))
        assertNull(controllerIdOf("nes", 2, Multitap.NONE, GENESIS_PORT))
    }

    @Test
    fun `every table key is a known system`() {
        assertTrue(CONTROLLER_DESCRIPTIONS.isNotEmpty())
        for (system in CONTROLLER_DESCRIPTIONS.keys) {
            assertTrue("$system is not a known system", system in KNOWN_SYSTEMS)
        }
    }

    @Test
    fun `sega cd picks the id of the 6 button joypad like the mega drive`() {
        assertEquals(5, controllerIdOf("segacd", 0, Multitap.NONE, GENESIS_PORT))
    }

    @Test
    fun `the playstation plays with the dualshock the core offers on every port`() {
        val offered = listOf(1 to "standard", 5 to "dualshock", 7 to "analog")

        for (port in 0..3) {
            assertEquals(5, controllerIdOf("psx", port, Multitap.NONE, offered))
            assertEquals(5, controllerIdOf("psx", port, Multitap.MULTITAP, offered))
        }
    }

    @Test
    fun `the super nintendo plugs the multitap in port 2 only`() {
        assertEquals(3, controllerIdOf("snes", 1, Multitap.MULTITAP, SNES_PORT))
        assertNull(controllerIdOf("snes", 0, Multitap.MULTITAP, SNES_PORT))
        assertNull(controllerIdOf("snes", 2, Multitap.MULTITAP, SNES_PORT))
    }

    @Test
    fun `the super nintendo goes back to the joypad in port 2 without adapter`() {
        assertEquals(1, controllerIdOf("snes", 1, Multitap.NONE, SNES_PORT))
        assertNull(controllerIdOf("snes", 0, Multitap.NONE, SNES_PORT))
    }

    @Test
    fun `the team player replaces the pad of port 1 only`() {
        assertEquals(6, controllerIdOf("md", 0, Multitap.TEAM_PLAYER, GENESIS_ADAPTERS))
        assertEquals(5, controllerIdOf("md", 1, Multitap.TEAM_PLAYER, GENESIS_ADAPTERS))
        assertEquals(6, controllerIdOf("segacd", 0, Multitap.TEAM_PLAYER, GENESIS_ADAPTERS))
        assertEquals(5, controllerIdOf("segacd", 1, Multitap.TEAM_PLAYER, GENESIS_ADAPTERS))
    }

    @Test
    fun `the 4-way play gives both ports the same controller`() {
        assertEquals(7, controllerIdOf("md", 0, Multitap.FOUR_WAY_PLAY, GENESIS_ADAPTERS))
        assertEquals(7, controllerIdOf("md", 1, Multitap.FOUR_WAY_PLAY, GENESIS_ADAPTERS))
        assertEquals(7, controllerIdOf("segacd", 1, Multitap.FOUR_WAY_PLAY, GENESIS_ADAPTERS))
    }

    @Test
    fun `mega drive ports go back to the 6 button joypad without adapter`() {
        assertEquals(5, controllerIdOf("md", 0, Multitap.NONE, GENESIS_ADAPTERS))
        assertEquals(5, controllerIdOf("md", 1, Multitap.NONE, GENESIS_ADAPTERS))
    }

    @Test
    fun `a handheld has one player`() {
        for (system in listOf("gb", "gbc", "gba", "gg", "lynx", "ngp", "ngc", "ws", "wsc", "nds", "psp")) {
            assertEquals(system, 1, playersOf(system, Multitap.NONE))
        }
    }

    @Test
    fun `the consoles whose core reads four ports always have four players`() {
        for (system in listOf("nes", "pce", "pcecd", "n64", "arcade", "md", "segacd")) {
            assertEquals(system, 4, playersOf(system, Multitap.NONE))
        }
    }

    @Test
    fun `the super nintendo and the playstation have four players only with the adapter`() {
        for (system in listOf("snes", "psx")) {
            assertEquals(system, 2, playersOf(system, Multitap.NONE))
            assertEquals(system, 4, playersOf(system, Multitap.MULTITAP))
        }
    }

    @Test
    fun `the other consoles and an unknown system have two players`() {
        for (system in listOf("sms", "atari2600", "atari7800", "unknown")) {
            assertEquals(system, 2, playersOf(system, Multitap.NONE))
        }
    }

    @Test
    fun `every adapter a console offers gives it four players`() {
        for ((system, adapters) in MULTITAPS) {
            for (adapter in adapters - Multitap.NONE) {
                assertEquals("$system $adapter", 4, playersOf(system, adapter))
            }
        }
    }

    @Test
    fun `every adapter a console offers is plugged by a controller or a core option`() {
        val offered = GENESIS_ADAPTERS + SNES_PORT.map { (id, name) -> id + 100 to name }
        for ((system, adapters) in MULTITAPS) {
            for (adapter in adapters - Multitap.NONE) {
                val plugsController =
                    (0..1).any { port ->
                        controllerIdOf(system, port, adapter, offered) !=
                            controllerIdOf(system, port, Multitap.NONE, offered)
                    }
                val plugsOption = multitapCoreOptions(system, adapter) != multitapCoreOptions(system, Multitap.NONE)
                assertTrue("$system $adapter", plugsController || plugsOption)
            }
        }
    }
}
