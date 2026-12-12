package dev.neolao.omniretro.gamepad

import android.view.MotionEvent
import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PadKeysTest {
    @Test
    fun `each console button has its libretro key and a direction has none`() {
        assertEquals(96, keyCodeOf(PadButton.A))
        assertEquals(97, keyCodeOf(PadButton.B))
        assertEquals(99, keyCodeOf(PadButton.X))
        assertEquals(100, keyCodeOf(PadButton.Y))
        assertEquals(102, keyCodeOf(PadButton.L))
        assertEquals(103, keyCodeOf(PadButton.R))
        assertEquals(104, keyCodeOf(PadButton.L2))
        assertEquals(105, keyCodeOf(PadButton.R2))
        assertEquals(108, keyCodeOf(PadButton.Start))
        assertEquals(109, keyCodeOf(PadButton.Select))
        assertNull(keyCodeOf(PadButton.Up))
    }

    @Test
    fun `the larger of the two axes of a trigger is its value`() {
        val axes =
            mapOf(MotionEvent.AXIS_BRAKE to 0.4f, MotionEvent.AXIS_LTRIGGER to 0.1f, MotionEvent.AXIS_GAS to 0.8f)
        val values = readTriggers { axes[it] ?: 0f }
        assertEquals(0.4f, values.left, 0f)
        assertEquals(0.8f, values.right, 0f)
    }

    @Test
    fun `the four trigger axes are listed`() {
        assertEquals(
            setOf(MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_GAS),
            TRIGGER_AXES.toSet(),
        )
    }
}
