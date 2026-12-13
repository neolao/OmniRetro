package dev.neolao.omniretro.game

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import dev.neolao.omniretro.touch.StylusAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetroInputTest {
    @Test
    fun `swaps A with B for the core`() {
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_B, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_A, 1))
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_A, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_B, 1))
    }

    @Test
    fun `swaps X with Y for the core`() {
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_Y, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_X, 1))
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_X, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_Y, 1))
    }

    @Test
    fun `keeps the other gamepad keys as they are`() {
        assertEquals(RetroKey(KeyEvent.KEYCODE_DPAD_UP, 0), retroKeyOf(KeyEvent.KEYCODE_DPAD_UP, 1))
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_START, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_START, 1))
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_THUMBR, 0), retroKeyOf(KeyEvent.KEYCODE_BUTTON_THUMBR, 1))
    }

    @Test
    fun `plays the port before the controller number`() {
        assertEquals(RetroKey(KeyEvent.KEYCODE_BUTTON_L1, 3), retroKeyOf(KeyEvent.KEYCODE_BUTTON_L1, 4))
    }

    @Test
    fun `drops a key from a device without controller number`() {
        assertNull(retroKeyOf(KeyEvent.KEYCODE_BUTTON_A, 0))
    }

    @Test
    fun `drops a key that is not a gamepad key`() {
        assertNull(retroKeyOf(KeyEvent.KEYCODE_A, 1))
        assertNull(retroKeyOf(KeyEvent.KEYCODE_BACK, 1))
        assertNull(retroKeyOf(KeyEvent.KEYCODE_DPAD_CENTER, 1))
    }

    private val axes =
        mapOf(
            MotionEvent.AXIS_HAT_X to 1f,
            MotionEvent.AXIS_HAT_Y to -1f,
            MotionEvent.AXIS_X to 0.5f,
            MotionEvent.AXIS_Y to -0.25f,
            MotionEvent.AXIS_Z to 0.75f,
            MotionEvent.AXIS_RZ to -0.5f,
        )

    @Test
    fun `sends the hat as D-pad and the two sticks from a joystick`() {
        val moves = stickMovesOf(InputDevice.SOURCE_JOYSTICK, 2) { axes.getValue(it) }
        assertEquals(
            listOf(
                StickMove(Stick.Dpad, 1f, -1f, 1),
                StickMove(Stick.Left, 0.5f, -0.25f, 1),
                StickMove(Stick.Right, 0.75f, -0.5f, 1),
            ),
            moves,
        )
    }

    @Test
    fun `sends the same stick moves whatever the trigger axes hold`() {
        val triggers =
            listOf(MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_GAS)
        val pulled = axes + triggers.associateWith { 1f }
        assertEquals(
            listOf(
                StickMove(Stick.Dpad, 1f, -1f, 1),
                StickMove(Stick.Left, 0.5f, -0.25f, 1),
                StickMove(Stick.Right, 0.75f, -0.5f, 1),
            ),
            stickMovesOf(InputDevice.SOURCE_JOYSTICK, 2) { pulled.getValue(it) },
        )
    }

    @Test
    fun `ignores motion from a source that is not exactly a joystick`() {
        val combined = InputDevice.SOURCE_JOYSTICK or InputDevice.SOURCE_GAMEPAD
        assertEquals(emptyList<StickMove>(), stickMovesOf(combined, 1) { axes.getValue(it) })
        assertEquals(emptyList<StickMove>(), stickMovesOf(InputDevice.SOURCE_TOUCHSCREEN, 1) { axes.getValue(it) })
    }

    @Test
    fun `ignores motion from a device without controller number`() {
        assertEquals(emptyList<StickMove>(), stickMovesOf(InputDevice.SOURCE_JOYSTICK, 0) { axes.getValue(it) })
    }

    @Test
    fun `normalises a touch to minus one and one over the view`() {
        assertEquals(TouchPoint(-0.5f, 0.5f), touchPointOf(StylusAction.DOWN, 50f, 150f, 200, 200))
        assertEquals(TouchPoint(0f, 0f), touchPointOf(StylusAction.MOVE, 100f, 50f, 200, 100))
    }

    @Test
    fun `clamps a touch outside the view`() {
        assertEquals(TouchPoint(-1f, 1f), touchPointOf(StylusAction.MOVE, -30f, 500f, 200, 200))
        assertEquals(TouchPoint(1f, -1f), touchPointOf(StylusAction.DOWN, 900f, -5f, 200, 200))
    }

    @Test
    fun `puts a lifted stylus outside the screen`() {
        assertEquals(TouchPoint(-10f, 10f), touchPointOf(StylusAction.UP, 50f, 50f, 200, 200))
    }

    @Test
    fun `puts a touch on a view without size outside the screen`() {
        assertEquals(TouchPoint(-10f, 10f), touchPointOf(StylusAction.DOWN, 0f, 0f, 0, 100))
        assertEquals(TouchPoint(-10f, 10f), touchPointOf(StylusAction.MOVE, 5f, 5f, 100, 0))
    }
}
