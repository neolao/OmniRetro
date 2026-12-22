package dev.neolao.omniretro.touch

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Android values: SOURCE_GAMEPAD 0x401, SOURCE_JOYSTICK 0x01000010, SOURCE_KEYBOARD 0x101, SOURCE_TOUCHSCREEN 0x1002.
class GamepadsTest {
    @Test
    fun `gamepad and joystick sources are gamepads`() {
        assertTrue(isGamepad(0x401))
        assertTrue(isGamepad(0x01000010))
        assertTrue(isGamepad(0x01000411))
    }

    @Test
    fun `keyboard, touchscreen and no source are not gamepads`() {
        assertFalse(isGamepad(0x101))
        assertFalse(isGamepad(0x1002))
        assertFalse(isGamepad(0))
    }

    @Test
    fun `a physical gamepad among other devices means a gamepad is present`() {
        val devices = listOf(InputDeviceInfo(0x101, false), InputDeviceInfo(0x401, false))

        assertTrue(hasGamepad(devices))
    }

    @Test
    fun `a virtual gamepad is ignored`() {
        assertFalse(hasGamepad(listOf(InputDeviceInfo(0x401, true))))
    }

    @Test
    fun `keyboard only or no device means no gamepad`() {
        assertFalse(hasGamepad(listOf(InputDeviceInfo(0x101, false), InputDeviceInfo(0x1002, false))))
        assertFalse(hasGamepad(emptyList()))
    }

    @Test
    fun `touch controls are in use only with no gamepad on a device that is not a television`() {
        assertTrue(touchInUse(gamepadPresent = false, television = false))
        assertFalse(touchInUse(gamepadPresent = true, television = false))
        assertFalse(touchInUse(gamepadPresent = false, television = true))
        assertFalse(touchInUse(gamepadPresent = true, television = true))
    }
}
