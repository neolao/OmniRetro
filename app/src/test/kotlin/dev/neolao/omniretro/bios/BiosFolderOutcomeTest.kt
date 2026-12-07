package dev.neolao.omniretro.bios

import org.junit.Assert.assertEquals
import org.junit.Test

class BiosFolderOutcomeTest {
    private val listed = BiosFolderPass.Listed(emptyList())

    private fun read(
        uri: String?,
        permitted: Boolean,
        pass: BiosFolderPass,
    ): BiosFolderOutcome = readBiosFolderOutcome(uri, permitted, { pass }, { "Bios" })

    @Test
    fun `no folder set gives no pass and no state`() {
        assertEquals(BiosFolderOutcome(null, BiosFolderState.None), read(null, true, listed))
    }

    @Test
    fun `a folder without grant is unreachable and is not scanned`() {
        val outcome = readBiosFolderOutcome("content://x", false, { error("scanned") }, { "Bios" })

        assertEquals(BiosFolderOutcome(BiosFolderPass.Unreachable, BiosFolderState.Unreachable), outcome)
    }

    @Test
    fun `a folder that cannot be listed is unreachable`() {
        val outcome = read("content://x", true, BiosFolderPass.Unreachable)

        assertEquals(BiosFolderOutcome(BiosFolderPass.Unreachable, BiosFolderState.Unreachable), outcome)
    }

    @Test
    fun `a listed folder is chosen with its name`() {
        assertEquals(BiosFolderOutcome(listed, BiosFolderState.Chosen("Bios")), read("content://x", true, listed))
    }
}
