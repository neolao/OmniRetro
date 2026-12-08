package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun finger(
    id: Long,
    x: Float,
    y: Float,
    pressed: Boolean = true,
) = Finger(id, Point(x, y), pressed, false, false)

class FingerOfTest {
    @Test
    fun `converts px to dp`() {
        val finger = fingerOf(7, 300f, 600f, 3f, true, true) { false }

        assertEquals(7L, finger.id)
        assertEquals(Point(100f, 200f), finger.point)
    }

    @Test
    fun `just pressed only on the press edge`() {
        assertTrue(fingerOf(1, 0f, 0f, 1f, true, false) { false }.justPressed)
        assertFalse(fingerOf(1, 0f, 0f, 1f, true, true) { false }.justPressed)
        assertFalse(fingerOf(1, 0f, 0f, 1f, false, true) { false }.justPressed)
    }

    @Test
    fun `asks the control only on a press and passes the dp point`() {
        val asked = mutableListOf<Point>()
        val ask = { point: Point ->
            asked += point
            true
        }
        val down = fingerOf(1, 200f, 100f, 2f, true, false, ask)
        val held = fingerOf(1, 200f, 100f, 2f, true, true, ask)

        assertEquals(listOf(Point(100f, 50f)), asked)
        assertTrue(down.onControl)
        assertFalse(held.onControl)
    }
}

class ControlPointsTest {
    @Test
    fun `every pressed finger counts`() {
        val fingers = listOf(finger(1, 10f, 10f), finger(2, 20f, 20f))

        assertEquals(listOf(Point(10f, 10f), Point(20f, 20f)), controlPoints(fingers))
    }

    @Test
    fun `released fingers are dropped`() {
        val fingers = listOf(finger(1, 10f, 10f, pressed = false), finger(2, 20f, 20f))

        assertEquals(listOf(Point(20f, 20f)), controlPoints(fingers))
    }
}

class NextActionsTest {
    private val save = TouchControl.Action(2, TouchAction.QuickSave)
    private val placement =
        TouchPlacement(Rect(0f, 0f, 360f, 300f), 1f, false, false, mapOf(save to Rect(100f, 400f, 200f, 460f)))
    private val on = Point(150f, 430f)

    @Test
    fun `a finger that just went down fires the action`() {
        val fingers = listOf(Finger(1, on, true, true, true))

        assertEquals(setOf(TouchAction.QuickSave), nextActions(placement, fingers, emptySet()))
    }

    @Test
    fun `a finger already down never fires an action not held`() {
        val fingers = listOf(Finger(1, on, true, false, false))

        assertEquals(emptySet<TouchAction>(), nextActions(placement, fingers, emptySet()))
    }

    @Test
    fun `a held action stays while its finger stays on it`() {
        val fingers = listOf(Finger(1, on, true, false, false))

        assertEquals(setOf(TouchAction.QuickSave), nextActions(placement, fingers, setOf(TouchAction.QuickSave)))
    }

    @Test
    fun `a held action is released when its finger leaves`() {
        val fingers = listOf(Finger(1, Point(150f, 100f), true, false, false))

        assertEquals(emptySet<TouchAction>(), nextActions(placement, fingers, setOf(TouchAction.QuickSave)))
    }

    @Test
    fun `a lifted finger holds nothing`() {
        val fingers = listOf(Finger(1, on, false, false, false))

        assertEquals(emptySet<TouchAction>(), nextActions(placement, fingers, setOf(TouchAction.QuickSave)))
    }
}
