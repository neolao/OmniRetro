package dev.neolao.omniretro.game

import android.view.InputDevice
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldKeysTest {
    @Test
    fun `releases a pressed key as the core received it, swapped and on its port`() {
        val held = HeldKeys()
        held.key(KeyEvent.KEYCODE_BUTTON_A, 1, true)

        assertEquals(listOf(RetroKey(KeyEvent.KEYCODE_BUTTON_B, 1)), held.releaseAll().keys)
    }

    @Test
    fun `releases nothing for a key pressed then lifted`() {
        val held = HeldKeys()
        held.key(KeyEvent.KEYCODE_BUTTON_A, 0, true)
        held.key(KeyEvent.KEYCODE_BUTTON_A, 0, false)

        assertTrue(held.releaseAll().keys.isEmpty())
    }

    @Test
    fun `returns the trigger key on the port of its pad`() {
        val held = HeldKeys()

        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_L2, 1), held.key(KeyEvent.KEYCODE_BUTTON_L2, 1, true))
    }

    @Test
    fun `returns null and holds nothing for a pad with no port`() {
        val held = HeldKeys()

        assertNull(held.key(KeyEvent.KEYCODE_BUTTON_A, null, true))
        assertTrue(held.releaseAll().keys.isEmpty())
    }

    @Test
    fun `returns null and holds nothing for a key that is not a pad key`() {
        val held = HeldKeys()

        assertNull(held.key(KeyEvent.KEYCODE_VOLUME_UP, 0, true))
        assertTrue(held.releaseAll().keys.isEmpty())
    }

    @Test
    fun `the same key on two ports is released on each`() {
        val held = HeldKeys()
        held.key(KeyEvent.KEYCODE_BUTTON_L1, 0, true)
        held.key(KeyEvent.KEYCODE_BUTTON_L1, 1, true)
        held.key(KeyEvent.KEYCODE_BUTTON_L1, 0, false)

        assertEquals(listOf(RetroKey(KeyEvent.KEYCODE_BUTTON_L1, 1)), held.releaseAll().keys)
    }

    @Test
    fun `a key pressed twice is released once`() {
        val held = HeldKeys()
        held.key(KeyEvent.KEYCODE_BUTTON_START, 0, true)
        held.key(KeyEvent.KEYCODE_BUTTON_START, 0, true)

        assertEquals(listOf(RetroKey(KeyEvent.KEYCODE_BUTTON_START, 0)), held.releaseAll().keys)
    }

    @Test
    fun `holds nothing once everything was released`() {
        val held = HeldKeys()
        held.key(KeyEvent.KEYCODE_BUTTON_A, 0, true)
        held.sticks(InputDevice.SOURCE_JOYSTICK, 1) { 0f }
        held.releaseAll()

        val second = held.releaseAll()
        assertTrue(second.keys.isEmpty())
        assertTrue(second.stickPorts.isEmpty())
    }

    @Test
    fun `holds nothing at the start`() {
        val released = HeldKeys().releaseAll()

        assertTrue(released.keys.isEmpty())
        assertTrue(released.stickPorts.isEmpty())
    }

    @Test
    fun `releases the port of a pad whose stick moved`() {
        val held = HeldKeys()
        held.sticks(InputDevice.SOURCE_JOYSTICK, 1) { 0.5f }
        held.sticks(InputDevice.SOURCE_JOYSTICK, 1) { 0f }

        assertEquals(listOf(1), held.releaseAll().stickPorts)
    }

    @Test
    fun `returns the stick moves of a joystick`() {
        val held = HeldKeys()

        assertEquals(3, held.sticks(InputDevice.SOURCE_JOYSTICK, 0) { 0f }.size)
    }

    @Test
    fun `holds no stick port for a source that is not a joystick`() {
        val held = HeldKeys()

        assertTrue(held.sticks(InputDevice.SOURCE_TOUCHSCREEN, 0) { 0f }.isEmpty())
        assertTrue(held.releaseAll().stickPorts.isEmpty())
    }
}
