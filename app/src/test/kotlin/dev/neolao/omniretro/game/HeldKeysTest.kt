package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldKeysTest {
    @Test
    fun `releases the keys that went down and are still down`() {
        val held = HeldKeys()
        held.down(96)
        held.down(97)
        held.down(102)
        held.up(97)

        assertEquals(setOf(96, 102), held.releaseAll().toSet())
    }

    @Test
    fun `holds nothing once everything was released`() {
        val held = HeldKeys()
        held.down(96)
        held.releaseAll()

        assertTrue(held.releaseAll().isEmpty())
    }

    @Test
    fun `holds nothing at the start`() {
        assertTrue(HeldKeys().releaseAll().isEmpty())
    }

    @Test
    fun `a key pressed twice is released once`() {
        val held = HeldKeys()
        held.down(96)
        held.down(96)

        assertEquals(listOf(96), held.releaseAll())
    }
}
