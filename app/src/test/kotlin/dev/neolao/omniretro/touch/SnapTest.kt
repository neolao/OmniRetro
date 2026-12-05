package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DELTA = 0.001f
private val AREA = Rect(0f, 0f, 360f, 800f)
private val DRAGGED = Rect(100f, 100f, 140f, 140f)

class SnapTest {
    @Test
    fun `a left edge within the snap distance of another left edge lines up with it`() {
        val other = Rect(95f, 300f, 165f, 340f)

        val centre = snapCentre(DRAGGED, listOf(other))

        assertEquals(Point(115f, 120f), centre)
    }

    @Test
    fun `a centre within the snap distance of another centre lines up with it`() {
        val other = Rect(90f, 300f, 160f, 340f)

        val centre = snapCentre(DRAGGED, listOf(other))

        assertEquals(Point(125f, 120f), centre)
    }

    @Test
    fun `the top and the bottom line up with the same lines of another control`() {
        val above = snapCentre(DRAGGED, listOf(Rect(300f, 96f, 340f, 200f)))
        val below = snapCentre(DRAGGED, listOf(Rect(300f, 0f, 340f, 146f)))

        assertEquals(Point(120f, 116f), above)
        assertEquals(Point(120f, 126f), below)
    }

    @Test
    fun `only the axis within reach snaps and the other follows the finger`() {
        val other = Rect(95f, 300f, 165f, 340f)

        val centre = snapCentre(DRAGGED, listOf(other))

        assertEquals(120f, centre.y, DELTA)
    }

    @Test
    fun `an edge farther than the snap distance leaves the position as it is`() {
        val other = Rect(109f, 300f, 300f, 340f)

        val centre = snapCentre(DRAGGED, listOf(other))

        assertEquals(Point(120f, 120f), centre)
    }

    @Test
    fun `the nearest of two candidate lines wins`() {
        val far = Rect(95f, 300f, 300f, 340f)
        val near = Rect(102f, 400f, 300f, 440f)

        val centre = snapCentre(DRAGGED, listOf(far, near))

        assertEquals(122f, centre.x, DELTA)
    }

    @Test
    fun `at equal distance another control wins over the area`() {
        val other = Rect(95f, 300f, 165f, 340f)
        val area = Rect(105f, 0f, 400f, 800f)

        val centre = snapCentre(DRAGGED, listOf(other, area))

        assertEquals(115f, centre.x, DELTA)
    }

    @Test
    fun `a control near the area edge lines its edge up with it`() {
        val centre = snapCentre(Rect(4f, 100f, 44f, 140f), listOf(AREA))

        assertEquals(Point(20f, 120f), centre)
    }

    @Test
    fun `a control near the middle of the area lines its centre up with the centre line`() {
        val centre = snapCentre(Rect(160f, 100f, 196f, 140f), listOf(AREA))

        assertEquals(Point(180f, 120f), centre)
    }

    @Test
    fun `no candidate leaves the position as it is`() {
        assertEquals(Point(120f, 120f), snapCentre(DRAGGED, emptyList()))
    }

    @Test
    fun `a shape holds the guide of the line it is lined up with`() {
        val guides = heldGuides(Rect(95f, 100f, 135f, 140f), listOf(Rect(95f, 300f, 165f, 340f)))

        assertEquals(Guides(x = 95f, y = null), guides)
    }

    @Test
    fun `a shape holds a guide on each axis it is lined up on`() {
        val guides =
            heldGuides(Rect(95f, 296f, 135f, 336f), listOf(Rect(95f, 300f, 165f, 340f), Rect(300f, 296f, 340f, 400f)))

        assertEquals(Guides(x = 95f, y = 296f), guides)
    }

    @Test
    fun `a shape one dp off a line holds no guide`() {
        val guides = heldGuides(Rect(96f, 100f, 136f, 140f), listOf(Rect(95f, 300f, 165f, 340f)))

        assertEquals(Guides(), guides)
    }

    @Test
    fun `a guide is new when the previous move did not hold it`() {
        assertTrue(Guides(x = 95f).isNewSince(Guides()))
        assertTrue(Guides(x = 95f, y = 10f).isNewSince(Guides(x = 95f)))
        assertTrue(Guides(x = 96f).isNewSince(Guides(x = 95f)))
    }

    @Test
    fun `a guide held since the previous move is not new`() {
        assertFalse(Guides(x = 95f, y = 10f).isNewSince(Guides(x = 95f, y = 10f)))
        assertFalse(Guides(x = 95f).isNewSince(Guides(x = 95f, y = 10f)))
        assertFalse(Guides().isNewSince(Guides(x = 95f)))
    }

    @Test
    fun `a size near 100 percent snaps to it`() {
        assertEquals(1f, snapSize(0.98f, listOf(1f)), DELTA)
        assertEquals(1f, snapSize(1.02f, listOf(1f)), DELTA)
    }

    @Test
    fun `a size near another control's size snaps to it`() {
        assertEquals(1.5f, snapSize(1.48f, listOf(1f, 1.5f)), DELTA)
    }

    @Test
    fun `the nearest of two candidate sizes wins`() {
        assertEquals(1.54f, snapSize(1.55f, listOf(1.52f, 1.54f)), DELTA)
    }

    @Test
    fun `a size farther than the threshold stays as it is`() {
        assertEquals(1.1f, snapSize(1.1f, listOf(1f, 1.5f)), DELTA)
    }
}
