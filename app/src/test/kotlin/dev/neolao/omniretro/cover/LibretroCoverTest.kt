package dev.neolao.omniretro.cover

import org.junit.Assert.assertEquals
import org.junit.Test

class LibretroCoverTest {
    @Test
    fun `a found image means the cover exists`() {
        assertEquals(LibretroCover.Present, libretroCoverOf(200))
    }

    @Test
    fun `a not found status means the cover does not exist`() {
        assertEquals(LibretroCover.Absent, libretroCoverOf(404))
    }

    @Test
    fun `any other status says nothing`() {
        for (status in listOf(301, 403, 429, 500, 503)) {
            assertEquals("status $status", LibretroCover.Unknown, libretroCoverOf(status))
        }
    }
}
