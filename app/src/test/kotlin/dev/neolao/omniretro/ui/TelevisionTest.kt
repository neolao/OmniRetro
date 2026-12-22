package dev.neolao.omniretro.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelevisionTest {
    @Test
    fun `leanback feature makes a television even in a normal UI mode`() {
        assertTrue(isTelevisionDevice(hasLeanback = true, uiMode = 0x01))
    }

    @Test
    fun `television UI mode makes a television without the leanback feature`() {
        assertTrue(isTelevisionDevice(hasLeanback = false, uiMode = 0x04))
    }

    @Test
    fun `television UI mode is read through the night bits`() {
        assertTrue(isTelevisionDevice(hasLeanback = false, uiMode = 0x24))
    }

    @Test
    fun `a phone or a tablet is not a television, even in night mode`() {
        assertFalse(isTelevisionDevice(hasLeanback = false, uiMode = 0x01))
        assertFalse(isTelevisionDevice(hasLeanback = false, uiMode = 0x21))
        assertFalse(isTelevisionDevice(hasLeanback = false, uiMode = 0x00))
    }
}
