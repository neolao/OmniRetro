package dev.neolao.omniretro.gamepad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PadInputNamesTest {
    private val texts = InputTexts(mode = "Menu", back = "Retour", button = { "Touche $it" })

    @Test
    fun `names the face buttons and shoulders as a pad prints them`() {
        assertEquals("A", knownInputName(96, texts))
        assertEquals("B", knownInputName(97, texts))
        assertEquals("C", knownInputName(98, texts))
        assertEquals("X", knownInputName(99, texts))
        assertEquals("Y", knownInputName(100, texts))
        assertEquals("Z", knownInputName(101, texts))
        assertEquals("L1", knownInputName(102, texts))
        assertEquals("R1", knownInputName(103, texts))
        assertEquals("L2", knownInputName(104, texts))
        assertEquals("R2", knownInputName(105, texts))
    }

    @Test
    fun `names the thumb clicks, start, select, mode and back`() {
        assertEquals("L3", knownInputName(106, texts))
        assertEquals("R3", knownInputName(107, texts))
        assertEquals("Start", knownInputName(108, texts))
        assertEquals("Select", knownInputName(109, texts))
        assertEquals("Menu", knownInputName(110, texts))
        assertEquals("Retour", knownInputName(4, texts))
    }

    @Test
    fun `knows no name for a key outside the table`() {
        assertNull(knownInputName(188, texts))
        assertNull(knownInputName(1234, texts))
    }

    @Test
    fun `cleans a symbolic key name into words`() {
        assertEquals("Touche 1", cleanKeyName("KEYCODE_BUTTON_1", texts))
        assertEquals("Touche 16", cleanKeyName("KEYCODE_BUTTON_16", texts))
        assertEquals("Media play", cleanKeyName("KEYCODE_MEDIA_PLAY", texts))
    }

    @Test
    fun `gives an unnamed key code a readable fallback`() {
        assertEquals("Touche 1234", cleanKeyName("1234", texts))
    }
}
