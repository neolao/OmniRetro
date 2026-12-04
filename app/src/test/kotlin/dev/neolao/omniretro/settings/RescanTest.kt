package dev.neolao.omniretro.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RescanTest {
    @Test
    fun `rescan is offered when no scan is running`() {
        assertTrue(canRescan(scanning = false))
    }

    @Test
    fun `rescan is disabled while scanning`() {
        assertFalse(canRescan(scanning = true))
    }
}
