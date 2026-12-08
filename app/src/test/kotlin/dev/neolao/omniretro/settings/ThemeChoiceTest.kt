package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeChoiceTest {
    @Test
    fun `reads a missing value as automatic`() {
        assertEquals(ThemeChoice.AUTOMATIC, themeChoiceOf(null))
    }

    @Test
    fun `reads an unknown value as automatic`() {
        assertEquals(ThemeChoice.AUTOMATIC, themeChoiceOf("sepia"))
    }

    @Test
    fun `reads back each stored id`() {
        for (choice in ThemeChoice.entries) {
            assertEquals(choice, themeChoiceOf(choice.id))
        }
    }

    @Test
    fun `stores each choice under its name`() {
        assertEquals("light", ThemeChoice.LIGHT.id)
        assertEquals("dark", ThemeChoice.DARK.id)
        assertEquals("automatic", ThemeChoice.AUTOMATIC.id)
    }

    @Test
    fun `light stays light when the phone is dark`() {
        assertFalse(isDarkTheme(ThemeChoice.LIGHT, systemIsDark = true))
    }

    @Test
    fun `dark stays dark when the phone is light`() {
        assertTrue(isDarkTheme(ThemeChoice.DARK, systemIsDark = false))
    }

    @Test
    fun `automatic follows the phone`() {
        assertTrue(isDarkTheme(ThemeChoice.AUTOMATIC, systemIsDark = true))
        assertFalse(isDarkTheme(ThemeChoice.AUTOMATIC, systemIsDark = false))
    }
}
