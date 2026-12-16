package dev.neolao.omniretro.game

import android.view.KeyEvent
import dev.neolao.omniretro.touch.DpadAxes
import dev.neolao.omniretro.touch.PadButton
import dev.neolao.omniretro.touch.PadEvent
import dev.neolao.omniretro.touch.StickAxes
import dev.neolao.omniretro.touch.StickSide
import org.junit.Assert.assertEquals
import org.junit.Test

class PadSinkTest {
    private val keys = mutableListOf<Pair<Int, Int>>()
    private val motions = mutableListOf<Pair<Float, Float>>()
    private val rightMotions = mutableListOf<Pair<Float, Float>>()
    private val stickMotions = mutableListOf<Triple<Stick, Float, Float>>()
    private val sink =
        padSink(
            { action, code -> keys += action to code },
            { x, y -> motions += x to y },
            { x, y -> rightMotions += x to y },
            { stick, x, y -> stickMotions += Triple(stick, x, y) },
        )

    @Test
    fun `each button goes down and up as its libretro key`() {
        val expected =
            mapOf(
                PadButton.A to KeyEvent.KEYCODE_BUTTON_A,
                PadButton.B to KeyEvent.KEYCODE_BUTTON_B,
                PadButton.X to KeyEvent.KEYCODE_BUTTON_X,
                PadButton.Y to KeyEvent.KEYCODE_BUTTON_Y,
                PadButton.L to KeyEvent.KEYCODE_BUTTON_L1,
                PadButton.R to KeyEvent.KEYCODE_BUTTON_R1,
                PadButton.L2 to KeyEvent.KEYCODE_BUTTON_L2,
                PadButton.Start to KeyEvent.KEYCODE_BUTTON_START,
                PadButton.Select to KeyEvent.KEYCODE_BUTTON_SELECT,
            )
        for ((button, code) in expected) {
            sink(PadEvent.ButtonDown(button))
            sink(PadEvent.ButtonUp(button))
        }

        val wanted = expected.values.flatMap { listOf(KeyEvent.ACTION_DOWN to it, KeyEvent.ACTION_UP to it) }
        assertEquals(wanted, keys)
    }

    @Test
    fun `a D-pad move becomes one motion with the axes as floats`() {
        sink(PadEvent.DpadMoved(DpadAxes(-1, 1)))

        assertEquals(listOf(-1f to 1f), motions)
        assertEquals(emptyList<Pair<Int, Int>>(), keys)
    }

    @Test
    fun `a direction button sends no key`() {
        sink(PadEvent.ButtonDown(PadButton.Up))

        assertEquals(emptyList<Pair<Int, Int>>(), keys)
    }

    @Test
    fun `a right stick move becomes one right stick motion and no D-pad motion`() {
        sink(PadEvent.RightStickMoved(DpadAxes(1, -1)))

        assertEquals(listOf(1f to -1f), rightMotions)
        assertEquals(emptyList<Pair<Float, Float>>(), motions)
        assertEquals(emptyList<Pair<Int, Int>>(), keys)
    }

    @Test
    fun `a stick move becomes one motion of that stick with its analog axes`() {
        sink(PadEvent.StickMoved(StickSide.Left, StickAxes(0.25f, -0.5f)))
        sink(PadEvent.StickMoved(StickSide.Right, StickAxes(-1f, 0f)))

        assertEquals(
            listOf(Triple(Stick.Left, 0.25f, -0.5f), Triple(Stick.Right, -1f, 0f)),
            stickMotions,
        )
        assertEquals(emptyList<Pair<Float, Float>>(), rightMotions)
        assertEquals(emptyList<Pair<Float, Float>>(), motions)
        assertEquals(emptyList<Pair<Int, Int>>(), keys)
    }
}
