package dev.neolao.omniretro.touch

import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsScreen
import dev.neolao.omniretro.display.DsView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val LOWER = Rect(0f, 150f, 200f, 300f)

private fun down(
    id: Long,
    x: Float,
    y: Float,
    onControl: Boolean = false,
) = Finger(id, Point(x, y), pressed = true, justPressed = true, onControl = onControl)

private fun held(
    id: Long,
    x: Float,
    y: Float,
) = Finger(id, Point(x, y), pressed = true, justPressed = false, onControl = false)

private fun lifted(
    id: Long,
    x: Float,
    y: Float,
) = Finger(id, Point(x, y), pressed = false, justPressed = false, onControl = false)

class LowerScreenRectTest {
    private val tall = Rect(0f, 0f, 200f, 300f)
    private val wide = Rect(10f, 20f, 410f, 120f)

    @Test
    fun `stacked has the lower screen in the bottom half, swapped in the top half`() {
        assertEquals(Rect(0f, 150f, 200f, 300f), lowerScreenRect(tall, DsView.Stacked(swap = false, gap = DsGap.NONE)))
        assertEquals(Rect(0f, 0f, 200f, 150f), lowerScreenRect(tall, DsView.Stacked(swap = true, gap = DsGap.NONE)))
    }

    @Test
    fun `side by side has the lower screen on the right, swapped on the left`() {
        assertEquals(Rect(210f, 20f, 410f, 120f), lowerScreenRect(wide, DsView.SideBySide(swap = false)))
        assertEquals(Rect(10f, 20f, 210f, 120f), lowerScreenRect(wide, DsView.SideBySide(swap = true)))
    }

    @Test
    fun `one screen is the lower screen only when the bottom one is shown`() {
        assertEquals(tall, lowerScreenRect(tall, DsView.OneScreen(DsScreen.BOTTOM)))
        assertNull(lowerScreenRect(tall, DsView.OneScreen(DsScreen.TOP)))
    }
}

class StylusTrackerTest {
    @Test
    fun `a finger down on the lower screen touches there`() {
        val event = StylusTracker().update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Touch(Point(50f, 200f)), event)
    }

    @Test
    fun `the touch follows the finger while it moves inside`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Touch(Point(60f, 210f)), tracker.update(listOf(held(1, 60f, 210f)), LOWER))
    }

    @Test
    fun `a finger on the top screen is dropped`() {
        assertNull(StylusTracker().update(listOf(down(1, 50f, 100f)), LOWER))
    }

    @Test
    fun `a finger in a margin outside the picture is dropped`() {
        val tracker = StylusTracker()
        assertNull(tracker.update(listOf(down(1, 250f, 200f)), LOWER))
        assertNull(tracker.update(listOf(down(2, 50f, 350f)), LOWER))
    }

    @Test
    fun `nothing is forwarded when no screen is touchable`() {
        assertNull(StylusTracker().update(listOf(down(1, 50f, 200f)), null))
    }

    @Test
    fun `a finger that started on a control is never forwarded, even sliding onto the screen`() {
        val tracker = StylusTracker()
        assertNull(tracker.update(listOf(down(1, 50f, 200f, onControl = true)), LOWER))
        assertNull(tracker.update(listOf(held(1, 60f, 210f)), LOWER))
    }

    @Test
    fun `a second finger is not forwarded while the first holds`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        val event = tracker.update(listOf(held(1, 52f, 202f), down(2, 150f, 280f)), LOWER)

        assertEquals(StylusEvent.Touch(Point(52f, 202f)), event)
    }

    @Test
    fun `a second finger already down is not taken over when the first lifts`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)
        tracker.update(listOf(held(1, 50f, 200f), down(2, 150f, 280f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.update(listOf(lifted(1, 50f, 200f), held(2, 150f, 280f)), LOWER))
        assertNull(tracker.update(listOf(held(2, 151f, 281f)), LOWER))
    }

    @Test
    fun `a lift releases once`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.update(listOf(lifted(1, 50f, 200f)), LOWER))
        assertNull(tracker.update(emptyList(), LOWER))
    }

    @Test
    fun `leaving the lower screen releases and sliding back does not touch again`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.update(listOf(held(1, 50f, 100f)), LOWER))
        assertNull(tracker.update(listOf(held(1, 50f, 100f)), LOWER))
        assertNull(tracker.update(listOf(held(1, 50f, 200f)), LOWER))
    }

    @Test
    fun `a finger that disappears from the event releases`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.update(emptyList(), LOWER))
    }

    @Test
    fun `the touch area vanishing under the finger releases`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.update(listOf(held(1, 50f, 200f)), null))
    }

    @Test
    fun `cancel releases a held stylus and has nothing to do otherwise`() {
        val tracker = StylusTracker()
        assertNull(tracker.cancel())
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Release, tracker.cancel())
        assertNull(tracker.cancel())
    }

    @Test
    fun `a new finger is taken after the stylus was released`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)
        tracker.update(listOf(lifted(1, 50f, 200f)), LOWER)

        assertEquals(StylusEvent.Touch(Point(70f, 250f)), tracker.update(listOf(down(2, 70f, 250f)), LOWER))
    }

    @Test
    fun `the owner finger is exposed while it holds and cleared when it lifts`() {
        val tracker = StylusTracker()
        assertNull(tracker.owner)

        tracker.update(listOf(down(7, 50f, 200f)), LOWER)
        assertEquals(7L, tracker.owner)

        tracker.update(listOf(lifted(7, 50f, 200f)), LOWER)
        assertNull(tracker.owner)
    }

    @Test
    fun `a finger dropped on the top screen is no owner`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 100f)), LOWER)

        assertNull(tracker.owner)
    }

    @Test
    fun `a finger dragged off the lower screen stays excluded until it lifts`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)
        tracker.update(listOf(held(1, 50f, 100f)), LOWER)

        assertEquals(setOf(1L), tracker.excluded)
        tracker.update(listOf(held(1, 50f, 200f)), LOWER)
        assertEquals(setOf(1L), tracker.excluded)
        tracker.update(listOf(lifted(1, 50f, 200f)), LOWER)
        assertEquals(emptySet<Long>(), tracker.excluded)
    }

    @Test
    fun `a new press with the id of a lifted stylus is a normal finger`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 200f)), LOWER)
        tracker.update(listOf(held(1, 50f, 100f)), LOWER)
        tracker.update(listOf(lifted(1, 50f, 100f)), LOWER)

        tracker.update(listOf(down(1, 50f, 100f, onControl = true)), LOWER)

        assertEquals(emptySet<Long>(), tracker.excluded)
    }

    @Test
    fun `a finger that never was the stylus is not excluded`() {
        val tracker = StylusTracker()
        tracker.update(listOf(down(1, 50f, 100f), down(2, 250f, 200f)), LOWER)
        tracker.update(listOf(held(1, 50f, 120f), held(2, 250f, 210f)), LOWER)

        assertEquals(emptySet<Long>(), tracker.excluded)
    }
}

class IsOnControlTest {
    private val gba = splitScreen(ContentSize(360f, 800f), Insets(0f, 0f, 0f, 0f), TouchLayout.GBA, GBA_PAD)
    private val withAction =
        TouchPlacement(
            Rect(0f, 0f, 360f, 300f),
            1f,
            false,
            false,
            mapOf(TouchControl.Action(2, TouchAction.QuickSave) to Rect(100f, 400f, 200f, 460f)),
        )

    @Test
    fun `a point on a pad button is on a control`() {
        assertTrue(isOnControl(gba, Point(138f, 672f)))
    }

    @Test
    fun `a point on an action button is on a control`() {
        assertTrue(isOnControl(withAction, Point(150f, 430f)))
    }

    @Test
    fun `a point on the bare picture is on no control`() {
        assertFalse(isOnControl(gba, Point(180f, 100f)))
        assertFalse(isOnControl(withAction, Point(150f, 100f)))
    }
}
