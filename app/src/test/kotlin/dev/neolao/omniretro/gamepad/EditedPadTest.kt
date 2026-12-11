package dev.neolao.omniretro.gamepad

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditedPadTest {
    @Test
    fun `trims a device name`() {
        assertEquals("Xbox Controller", padNameOf("  Xbox Controller "))
    }

    @Test
    fun `a missing or blank device name is no pad`() {
        assertNull(padNameOf(null))
        assertNull(padNameOf("   "))
    }

    @Test
    fun `the pad that pressed last is edited even when others are connected`() {
        assertEquals("8BitDo", editedPad("8BitDo", listOf("Xbox Controller", "8BitDo")))
    }

    @Test
    fun `before any press the first connected pad is edited`() {
        assertEquals("Xbox Controller", editedPad(null, listOf("Xbox Controller", "8BitDo")))
    }

    @Test
    fun `no press and no connected pad leaves nothing to edit`() {
        assertNull(editedPad(null, emptyList()))
    }

    @Test
    fun `the screen keeps a pad's other buttons so they only pick the pad`() {
        assertTrue(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_X))
        assertTrue(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_Y))
        assertTrue(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_L1))
        assertTrue(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_START))
    }

    @Test
    fun `the D-pad, A and B still move, select and go back`() {
        assertFalse(onlyPicksPad(KeyEvent.KEYCODE_DPAD_DOWN))
        assertFalse(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_A))
        assertFalse(onlyPicksPad(KeyEvent.KEYCODE_BUTTON_B))
        assertFalse(onlyPicksPad(KeyEvent.KEYCODE_BACK))
    }
}
