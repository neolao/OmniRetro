package dev.neolao.omniretro.touch

import dev.neolao.omniretro.display.DsLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DsPadIdTest {
    @Test
    fun `each Nintendo DS screen layout has its own pad id with the SNES pad`() {
        val ids = DsLayout.entries.map { dsPadId(it) }
        assertEquals(listOf("nds_stacked", "nds_side", "nds_hybrid", "nds_one"), ids)
        for (id in ids) {
            assertEquals(padOf("snes")!!.map { it.name }, padOf(id)!!.map { it.name })
        }
    }

    @Test
    fun `a Nintendo DS pad id gives back its screen layout and another id gives none`() {
        assertEquals(DsLayout.HYBRID, dsLayoutOfPadId("nds_hybrid"))
        assertNull(dsLayoutOfPadId("nds"))
        assertNull(dsLayoutOfPadId("snes"))
    }
}
