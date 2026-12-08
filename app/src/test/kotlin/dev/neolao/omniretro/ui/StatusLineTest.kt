package dev.neolao.omniretro.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusLineTest {
    @Test
    fun `each status kind has its own icon`() {
        val icons = StatusKind.entries.map { it.icon() }
        assertEquals(StatusKind.entries.size, icons.toSet().size)
    }
}
