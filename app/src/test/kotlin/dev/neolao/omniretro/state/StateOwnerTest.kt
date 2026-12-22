package dev.neolao.omniretro.state

import dev.neolao.omniretro.rom.Core
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateOwnerTest {
    @Test
    fun `a 64-bit process keeps the core id of the states already written`() {
        for (core in Core.entries) {
            assertEquals(core.id, stateOwnerOf(core, is64Bit = true))
        }
    }

    @Test
    fun `a Mega Drive state of a 32-bit process is not one a 64-bit process loads`() {
        assertEquals("genesis_plus_gx-32bit", stateOwnerOf(Core.GENESIS_PLUS_GX, is64Bit = false))
    }

    @Test
    fun `only the cores whose states were seen working both ways share them`() {
        val shared = Core.entries.filter { stateOwnerOf(it, is64Bit = false) == it.id }.map { it.id }
        assertEquals(
            setOf(
                "mgba",
                "fceumm",
                "snes9x",
                "gambatte",
                "prosystem",
                "mednafen_pce_fast",
                "mednafen_ngp",
                "mednafen_wswan",
                "mupen64plus_next_gles3",
            ),
            shared.toSet(),
        )
    }

    @Test
    fun `a core never checked across 32 and 64 bits does not share its states`() {
        assertEquals("ppsspp-32bit", stateOwnerOf(Core.PPSSPP, is64Bit = false))
    }

    @Test
    fun `two cores never own each other's states`() {
        val owners = Core.entries.flatMap { listOf(stateOwnerOf(it, true), stateOwnerOf(it, false)).distinct() }
        assertTrue(owners.toString(), owners.size == owners.distinct().size)
    }
}
