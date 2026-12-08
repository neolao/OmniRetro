package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StylusMotionTest {
    // The picture starts at (10, 20) dp and the screen has 2 pixels per dp.
    private val picture = Rect(10f, 20f, 210f, 320f)
    private val density = 2f

    @Test
    fun `the first touch goes down at its pixel in the picture`() {
        val motion = StylusMotion().map(StylusEvent.Touch(Point(60f, 70f)), picture, density)

        assertEquals(MotionStep(StylusAction.DOWN, 100f, 100f), motion)
    }

    @Test
    fun `the next touches move`() {
        val stylus = StylusMotion()
        stylus.map(StylusEvent.Touch(Point(60f, 70f)), picture, density)

        assertEquals(
            MotionStep(StylusAction.MOVE, 110f, 120f),
            stylus.map(StylusEvent.Touch(Point(65f, 80f)), picture, density),
        )
    }

    @Test
    fun `a release goes up at the last point`() {
        val stylus = StylusMotion()
        stylus.map(StylusEvent.Touch(Point(60f, 70f)), picture, density)
        stylus.map(StylusEvent.Touch(Point(65f, 80f)), picture, density)

        assertEquals(MotionStep(StylusAction.UP, 110f, 120f), stylus.map(StylusEvent.Release, picture, density))
    }

    @Test
    fun `a release without a touch does nothing`() {
        assertNull(StylusMotion().map(StylusEvent.Release, picture, density))
    }

    @Test
    fun `a touch after a release goes down again and a second release does nothing`() {
        val stylus = StylusMotion()
        stylus.map(StylusEvent.Touch(Point(60f, 70f)), picture, density)
        stylus.map(StylusEvent.Release, picture, density)
        assertNull(stylus.map(StylusEvent.Release, picture, density))

        assertEquals(
            StylusAction.DOWN,
            stylus.map(StylusEvent.Touch(Point(30f, 40f)), picture, density)?.action,
        )
    }
}
