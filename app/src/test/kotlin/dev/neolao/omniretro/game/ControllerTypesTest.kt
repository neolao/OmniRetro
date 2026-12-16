package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val GENESIS_PORT =
    listOf(1 to "MD Joypad 3 Button", 5 to "MD Joypad 6 Button", 773 to "MD Joypad 2 Button")

class ControllerTypesTest {
    @Test
    fun `mega drive picks the id of the 6 button joypad`() {
        assertEquals(5, controllerIdOf("md", GENESIS_PORT))
    }

    @Test
    fun `no id when the core does not offer the controller`() {
        assertNull(controllerIdOf("md", listOf(1 to "MD Joypad 3 Button")))
        assertNull(controllerIdOf("md", emptyList()))
    }

    @Test
    fun `no id for a system without a row`() {
        assertNull(controllerIdOf("gba", GENESIS_PORT))
        assertNull(controllerIdOf("sms", GENESIS_PORT))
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
        assertEquals(5, controllerIdOf("segacd", GENESIS_PORT))
    }

    @Test
    fun `the playstation plays with the dualshock the core offers`() {
        val offered = listOf(1 to "standard", 5 to "dualshock", 7 to "analog")

        assertEquals(5, controllerIdOf("psx", offered))
    }
}
