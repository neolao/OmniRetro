package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class GrantSharingTest {
    private fun needs(
        save: String? = null,
        config: String? = null,
        roms: List<String> = emptyList(),
        bios: String? = null,
    ) = grantsStillNeeded("x", save, config, roms, bios)

    @Test
    fun `needs nothing when no other role uses the tree`() {
        assertEquals(
            GrantNeeds(read = false, write = false),
            needs(save = "y", config = "y", roms = listOf("y"), bios = "y"),
        )
    }

    @Test
    fun `a ROM folder on the tree needs read`() {
        assertEquals(GrantNeeds(read = true, write = false), needs(roms = listOf("y", "x")))
    }

    @Test
    fun `a BIOS folder on the tree needs read`() {
        assertEquals(GrantNeeds(read = true, write = false), needs(bios = "x"))
    }

    @Test
    fun `the save folder on the tree needs read and write`() {
        assertEquals(GrantNeeds(read = true, write = true), needs(save = "x"))
    }

    @Test
    fun `the config folder on the tree needs read and write`() {
        assertEquals(GrantNeeds(read = true, write = true), needs(config = "x"))
    }

    @Test
    fun `read and write win over read alone`() {
        assertEquals(GrantNeeds(read = true, write = true), needs(save = "x", roms = listOf("x"), bios = "x"))
    }
}
