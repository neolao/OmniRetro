package dev.neolao.omniretro.home

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.update.DeviceAbi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowConsoleWarningTest {
    @Test
    fun `warns for Nintendo 64, PSP and Nintendo DS on a 32-bit device`() {
        for (system in listOf("n64", "psp", "nds")) {
            assertTrue(system, warnsAboutSpeed(system, DeviceAbi.Only32Bit, silenced = false))
        }
    }

    @Test
    fun `every console it warns for is a known system`() {
        assertEquals(emptySet<String>(), SLOW_ON_32_BIT - KNOWN_SYSTEMS.toSet())
    }

    @Test
    fun `does not warn for lighter consoles on a 32-bit device`() {
        assertFalse(warnsAboutSpeed("gba", DeviceAbi.Only32Bit, silenced = false))
        assertFalse(warnsAboutSpeed("psx", DeviceAbi.Only32Bit, silenced = false))
    }

    @Test
    fun `does not warn on a device with a 64-bit ABI`() {
        for (system in listOf("n64", "psp", "nds")) {
            assertFalse(system, warnsAboutSpeed(system, DeviceAbi.With64Bit, silenced = false))
        }
    }

    @Test
    fun `does not warn for a console the player silenced while another console still warns`() {
        assertFalse(warnsAboutSpeed("n64", DeviceAbi.Only32Bit, silenced = true))
        assertTrue(warnsAboutSpeed("psp", DeviceAbi.Only32Bit, silenced = false))
    }

    @Test
    fun `does not warn for an unknown system`() {
        assertFalse(warnsAboutSpeed("unknown", DeviceAbi.Only32Bit, silenced = false))
    }
}
