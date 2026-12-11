package dev.neolao.omniretro.gamepad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PadInputNamesTest {
    @Test
    fun `names the face buttons and shoulders as a pad prints them`() {
        assertEquals("A", knownInputName(96))
        assertEquals("B", knownInputName(97))
        assertEquals("C", knownInputName(98))
        assertEquals("X", knownInputName(99))
        assertEquals("Y", knownInputName(100))
        assertEquals("Z", knownInputName(101))
        assertEquals("L1", knownInputName(102))
        assertEquals("R1", knownInputName(103))
        assertEquals("L2", knownInputName(104))
        assertEquals("R2", knownInputName(105))
    }

    @Test
    fun `names the thumb clicks, start, select, mode and back`() {
        assertEquals("L3", knownInputName(106))
        assertEquals("R3", knownInputName(107))
        assertEquals("Start", knownInputName(108))
        assertEquals("Select", knownInputName(109))
        assertEquals("Mode", knownInputName(110))
        assertEquals("Back", knownInputName(4))
    }

    @Test
    fun `knows no name for a key outside the table`() {
        assertNull(knownInputName(188))
        assertNull(knownInputName(1234))
    }

    @Test
    fun `cleans a symbolic key name into words`() {
        assertEquals("Button 1", cleanKeyName("KEYCODE_BUTTON_1"))
        assertEquals("Media play", cleanKeyName("KEYCODE_MEDIA_PLAY"))
    }

    @Test
    fun `gives an unnamed key code a readable fallback`() {
        assertEquals("Button 1234", cleanKeyName("1234"))
    }
}
