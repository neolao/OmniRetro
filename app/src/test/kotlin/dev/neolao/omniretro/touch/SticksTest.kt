package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.hypot

private const val DELTA = 0.001f
private val LEFT_CENTER = Point(100f, 300f)
private val RIGHT_CENTER = Point(300f, 300f)
private val BUTTON_CENTER = Point(200f, 300f)

private val PLACEMENT =
    TouchPlacement(
        picture = Rect(0f, 0f, 400f, 200f),
        scale = 1f,
        landscape = false,
        overlapsPicture = false,
        controls =
            mapOf(
                TouchControl.LeftStick to Circle(LEFT_CENTER, 72f),
                TouchControl.RightStick to Circle(RIGHT_CENTER, 72f),
                TouchControl.A to Circle(BUTTON_CENTER, 32f),
            ),
    )

private fun down(
    id: Long,
    point: Point,
) = Finger(id, point, pressed = true, justPressed = true, onControl = true)

private fun moved(
    id: Long,
    point: Point,
) = Finger(id, point, pressed = true, justPressed = false, onControl = true)

private fun lifted(
    id: Long,
    point: Point,
) = Finger(id, point, pressed = false, justPressed = false, onControl = true)

private fun Point.plus(
    dx: Float,
    dy: Float,
) = Point(x + dx, y + dy)

class SticksTest {
    @Test
    fun `a thumb moved right by half the radius pushes the stick halfway right`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER.plus(10f, 5f))), emptyMap())
        val moved = nextSticks(PLACEMENT, listOf(moved(1, LEFT_CENTER.plus(46f, 5f))), holds)

        val axes = stickAxes(PLACEMENT, moved).getValue(StickSide.Left)
        assertEquals(0.5f, axes.x, DELTA)
        assertEquals(0f, axes.y, DELTA)
    }

    @Test
    fun `a thumb moved up pushes the stick to a negative y`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER)), emptyMap())
        val moved = nextSticks(PLACEMENT, listOf(moved(1, LEFT_CENTER.plus(0f, -36f))), holds)

        assertEquals(-0.5f, stickAxes(PLACEMENT, moved).getValue(StickSide.Left).y, DELTA)
    }

    @Test
    fun `a thumb dragged to twice the radius at 45 degrees gives a full push keeping its direction`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER)), emptyMap())
        val moved = nextSticks(PLACEMENT, listOf(moved(1, LEFT_CENTER.plus(102f, 102f))), holds)

        val axes = stickAxes(PLACEMENT, moved).getValue(StickSide.Left)
        assertEquals(0.7071f, axes.x, DELTA)
        assertEquals(0.7071f, axes.y, DELTA)
        assertEquals(1f, hypot(axes.x, axes.y), DELTA)
    }

    @Test
    fun `the stick is centred where the thumb landed in the circle`() {
        val landing = LEFT_CENTER.plus(40f, 0f)
        val holds = nextSticks(PLACEMENT, listOf(down(1, landing)), emptyMap())

        assertEquals(StickAxes(0f, 0f), stickAxes(PLACEMENT, holds).getValue(StickSide.Left))
        assertEquals(landing, holds.getValue(1L).anchor)
    }

    @Test
    fun `a thumb leaving the circle over a face button keeps the stick and does not press the button`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER.plus(50f, 0f))), emptyMap())
        val fingers = listOf(moved(1, BUTTON_CENTER))
        val next = nextSticks(PLACEMENT, fingers, holds)

        assertEquals(setOf(1L), next.keys)
        assertEquals(50f / 72f, stickAxes(PLACEMENT, next).getValue(StickSide.Left).x, DELTA)
        val free = fingers.filter { it.id !in next.keys }
        assertEquals(emptySet<PadButton>(), pressedButtons(PLACEMENT, controlPoints(free)))
        assertEquals(setOf(PadButton.A), pressedButtons(PLACEMENT, controlPoints(fingers)))
    }

    @Test
    fun `a finger already down that slides into the stick does not claim it`() {
        val next = nextSticks(PLACEMENT, listOf(moved(1, LEFT_CENTER)), emptyMap())

        assertEquals(emptyMap<Long, StickHold>(), next)
        assertEquals(emptyMap<StickSide, StickAxes>(), stickAxes(PLACEMENT, next))
    }

    @Test
    fun `a finger that goes down outside every stick claims nothing`() {
        val next = nextSticks(PLACEMENT, listOf(down(1, BUTTON_CENTER)), emptyMap())

        assertEquals(emptyMap<Long, StickHold>(), next)
    }

    @Test
    fun `lifting the thumb releases the stick`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER)), emptyMap())
        val next = nextSticks(PLACEMENT, listOf(lifted(1, LEFT_CENTER.plus(30f, 0f))), holds)

        assertEquals(emptyMap<Long, StickHold>(), next)
        assertEquals(emptyMap<StickSide, StickAxes>(), stickAxes(PLACEMENT, next))
    }

    @Test
    fun `a second finger on a stick already held does not take it`() {
        val holds = nextSticks(PLACEMENT, listOf(down(1, LEFT_CENTER)), emptyMap())
        val next = nextSticks(PLACEMENT, listOf(moved(1, LEFT_CENTER), down(2, LEFT_CENTER.plus(20f, 0f))), holds)

        assertEquals(setOf(1L), next.keys)
    }

    @Test
    fun `two sticks and a button are held at once by three fingers`() {
        val fingers =
            listOf(
                down(1, LEFT_CENTER),
                down(2, RIGHT_CENTER),
                down(3, BUTTON_CENTER),
            )
        val holds = nextSticks(PLACEMENT, fingers, emptyMap())
        val dragged =
            listOf(
                moved(1, LEFT_CENTER.plus(-72f, 0f)),
                moved(2, RIGHT_CENTER.plus(0f, 36f)),
                moved(3, BUTTON_CENTER),
            )
        val next = nextSticks(PLACEMENT, dragged, holds)

        val axes = stickAxes(PLACEMENT, next)
        assertEquals(StickAxes(-1f, 0f), axes.getValue(StickSide.Left))
        assertEquals(StickAxes(0f, 0.5f), axes.getValue(StickSide.Right))
        val free = dragged.filter { it.id !in next.keys }
        assertEquals(setOf(PadButton.A), pressedButtons(PLACEMENT, controlPoints(free)))
    }

    @Test
    fun `a stick missing from the placement is never claimed`() {
        val withoutRight = PLACEMENT.copy(controls = PLACEMENT.controls - TouchControl.RightStick)

        assertEquals(emptyMap<Long, StickHold>(), nextSticks(withoutRight, listOf(down(1, RIGHT_CENTER)), emptyMap()))
    }
}

class StickEventsTest {
    private val left = mapOf(StickSide.Left to StickAxes(0.5f, 0f))

    @Test
    fun `a stick that moved is sent with its new axes`() {
        assertEquals(
            listOf(PadEvent.StickMoved(StickSide.Left, StickAxes(0.5f, 0f))),
            stickEvents(emptyMap(), left),
        )
    }

    @Test
    fun `a stick that did not change sends nothing`() {
        assertEquals(emptyList<PadEvent>(), stickEvents(left, left))
        assertEquals(emptyList<PadEvent>(), stickEvents(emptyMap(), emptyMap()))
    }

    @Test
    fun `a released stick is sent back to neutral`() {
        assertEquals(
            listOf(PadEvent.StickMoved(StickSide.Left, StickAxes(0f, 0f))),
            stickEvents(left, emptyMap()),
        )
    }

    @Test
    fun `each stick is sent on its own`() {
        val both = left + (StickSide.Right to StickAxes(0f, -1f))

        assertEquals(
            listOf(PadEvent.StickMoved(StickSide.Right, StickAxes(0f, -1f))),
            stickEvents(left, both),
        )
    }
}
