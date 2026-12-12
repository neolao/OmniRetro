package dev.neolao.omniretro.touch

import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.wonderSwanView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DELTA = 0.01f
private val NO_INSETS = Insets(0f, 0f, 0f, 0f)

private fun assertRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    actual: Rect,
) {
    assertEquals(left, actual.left, DELTA)
    assertEquals(top, actual.top, DELTA)
    assertEquals(right, actual.right, DELTA)
    assertEquals(bottom, actual.bottom, DELTA)
}

private fun assertCircle(
    x: Float,
    y: Float,
    radius: Float,
    actual: Circle,
) {
    assertEquals(x, actual.center.x, DELTA)
    assertEquals(y, actual.center.y, DELTA)
    assertEquals(radius, actual.radius, DELTA)
}

private fun TouchPlacement.circle(control: TouchControl): Circle = controls.getValue(control) as Circle

private fun TouchPlacement.rect(control: TouchControl): Rect = controls.getValue(control) as Rect

private val TouchPlacement.dpad get() = circle(TouchControl.Dpad)
private val TouchPlacement.a get() = circle(TouchControl.A)
private val TouchPlacement.b get() = circle(TouchControl.B)
private val TouchPlacement.l get() = rect(TouchControl.L)
private val TouchPlacement.r get() = rect(TouchControl.R)
private val TouchPlacement.start get() = rect(TouchControl.Start)
private val TouchPlacement.select get() = rect(TouchControl.Select)

class ScreenSplitTest {
    @Test
    fun `roomy portrait puts a full width 3 to 2 picture on top and full size controls below`() {
        val placement = splitScreen(ContentSize(360f, 800f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(0f, 0f, 360f, 240f, placement.picture)
        assertEquals(1f, placement.scale, DELTA)
        assertFalse(placement.overlapsPicture)
    }

    @Test
    fun `roomy portrait places each control in its corner of the region below the picture`() {
        val placement = splitScreen(ContentSize(360f, 800f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(16f, 240f, 104f, 284f, placement.l)
        assertRect(256f, 240f, 344f, 284f, placement.r)
        assertRect(104f, 752f, 176f, 784f, placement.select)
        assertRect(184f, 752f, 256f, 784f, placement.start)
        assertCircle(88f, 672f, 72f, placement.dpad)
        assertCircle(312f, 658.26f, 32f, placement.a)
        assertCircle(258.26f, 712f, 32f, placement.b)
    }

    @Test
    fun `portrait that is a little short shrinks the controls to fit without overlapping`() {
        val placement = splitScreen(ContentSize(360f, 440f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertEquals(0.7797f, placement.scale, 0.001f)
        assertFalse(placement.overlapsPicture)
    }

    @Test
    fun `cramped portrait stops shrinking at 0 75 and overlaps the picture`() {
        val placement = splitScreen(ContentSize(360f, 400f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertEquals(0.75f, placement.scale, DELTA)
        assertTrue(placement.overlapsPicture)
        assertRect(0f, 0f, 360f, 240f, placement.picture)
        assertEquals(54f, placement.dpad.radius, DELTA)
        assertEquals(207f, placement.l.top, DELTA)
    }

    @Test
    fun `gesture insets push the controls away from the screen edges`() {
        val insets = Insets(left = 20f, top = 0f, right = 10f, bottom = 12f)
        val placement = splitScreen(ContentSize(360f, 800f), insets, TouchLayout.GBA, GBA_PAD)

        assertEquals(36f, placement.l.left, DELTA)
        assertEquals(334f, placement.r.right, DELTA)
        assertEquals(772f, placement.select.bottom, DELTA)
    }

    @Test
    fun `roomy landscape centers a full height picture and puts a column of controls on each side`() {
        val placement = splitScreen(ContentSize(1000f, 400f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(200f, 0f, 800f, 400f, placement.picture)
        assertEquals(1f, placement.scale, DELTA)
        assertFalse(placement.overlapsPicture)
        assertRect(44f, 16f, 132f, 60f, placement.l)
        assertRect(868f, 16f, 956f, 60f, placement.r)
        assertRect(52f, 352f, 124f, 384f, placement.select)
        assertRect(876f, 352f, 948f, 384f, placement.start)
        assertCircle(88f, 272f, 72f, placement.dpad)
        assertCircle(938.87f, 258.26f, 32f, placement.a)
        assertCircle(885.13f, 312f, 32f, placement.b)
    }

    @Test
    fun `landscape with asymmetric insets scales from the narrower side and keeps each column at its own edge`() {
        val insets = Insets(left = 50f, top = 10f, right = 0f, bottom = 20f)
        val placement = splitScreen(ContentSize(1000f, 400f), insets, TouchLayout.GBA, GBA_PAD)

        assertRect(200f, 0f, 800f, 400f, placement.picture)
        assertEquals(0.875f, placement.scale, DELTA)
        assertFalse(placement.overlapsPicture)
        assertRect(90.5f, 26f, 167.5f, 64.5f, placement.l)
        assertRect(882.5f, 26f, 959.5f, 64.5f, placement.r)
        assertRect(97.5f, 336f, 160.5f, 364f, placement.select)
        assertRect(889.5f, 336f, 952.5f, 364f, placement.start)
        assertEquals(63f, placement.dpad.radius, DELTA)
    }

    @Test
    fun `landscape that is short scales the controls down by height without overlapping`() {
        val placement = splitScreen(ContentSize(1000f, 240f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(320f, 0f, 680f, 240f, placement.picture)
        assertEquals(0.8814f, placement.scale, 0.001f)
        assertFalse(placement.overlapsPicture)
        assertRect(40.68f, 16f, 118.24f, 54.78f, placement.l)
        assertRect(47.73f, 195.8f, 111.19f, 224f, placement.select)
        assertCircle(79.46f, 125.29f, 63.46f, placement.dpad)
    }

    @Test
    fun `landscape with narrow side columns floors the scale at 0 75 and overlaps the picture`() {
        val placement = splitScreen(ContentSize(800f, 360f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(130f, 0f, 670f, 360f, placement.picture)
        assertEquals(0.75f, placement.scale, DELTA)
        assertTrue(placement.overlapsPicture)
    }

    @Test
    fun `landscape screen not wide enough for 3 to 2 keeps the picture width and overlaps`() {
        val placement = splitScreen(ContentSize(500f, 400f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(0f, 33.33f, 500f, 366.67f, placement.picture)
        assertEquals(0.75f, placement.scale, DELTA)
        assertTrue(placement.overlapsPicture)
    }

    @Test
    fun `a square screen is split as a portrait one`() {
        val placement = splitScreen(ContentSize(400f, 400f), NO_INSETS, TouchLayout.GBA, GBA_PAD)

        assertRect(0f, 0f, 400f, 266.67f, placement.picture)
    }

    @Test
    fun `4 to 3 portrait picture is three quarters as tall as wide`() {
        val placement = splitScreen(ContentSize(360f, 800f), NO_INSETS, TouchLayout(4f / 3f), GBA_PAD)

        assertRect(0f, 0f, 360f, 270f, placement.picture)
        assertEquals(1f, placement.scale, DELTA)
    }

    @Test
    fun `16 to 9 landscape picture is wider than a 3 to 2 one`() {
        val placement = splitScreen(ContentSize(1000f, 400f), NO_INSETS, TouchLayout(16f / 9f), GBA_PAD)

        assertRect(144.44f, 0f, 855.56f, 400f, placement.picture)
    }

    @Test
    fun `fill portrait picture takes the full width and the room left above controls at 0 75`() {
        val placement = splitScreen(ContentSize(360f, 800f), NO_INSETS, TouchLayout.FILL, GBA_PAD)

        assertRect(0f, 0f, 360f, 607f, placement.picture)
        assertEquals(0.75f, placement.scale, DELTA)
        assertFalse(placement.overlapsPicture)
    }

    @Test
    fun `fill landscape picture takes the full height between the two columns at 0 75`() {
        val placement = splitScreen(ContentSize(1000f, 400f), NO_INSETS, TouchLayout.FILL, GBA_PAD)

        assertRect(132f, 0f, 868f, 400f, placement.picture)
        assertEquals(0.75f, placement.scale, DELTA)
        assertFalse(placement.overlapsPicture)
    }

    @Test
    fun `fill landscape that is too short for the controls overlaps the picture`() {
        val placement = splitScreen(ContentSize(1000f, 200f), NO_INSETS, TouchLayout.FILL, GBA_PAD)

        assertEquals(0.75f, placement.scale, DELTA)
        assertTrue(placement.overlapsPicture)
    }

    @Test
    fun `placement is landscape only when the content is wider than tall`() {
        assertTrue(splitScreen(ContentSize(800f, 360f), NO_INSETS, TouchLayout.GBA, GBA_PAD).landscape)
        assertFalse(splitScreen(ContentSize(360f, 800f), NO_INSETS, TouchLayout.GBA, GBA_PAD).landscape)
        assertFalse(splitScreen(ContentSize(500f, 500f), NO_INSETS, TouchLayout.GBA, GBA_PAD).landscape)
    }

    @Test
    fun `landscape Mega Drive controls stay outside the picture`() {
        val pad = padOf("md")!!
        val fourThree = TouchLayout(pictureAspect = 4f / 3f)
        for (content in listOf(ContentSize(873f, 393f), ContentSize(700f, 360f))) {
            val placement = splitScreen(content, NO_INSETS, fourThree, pad)

            for ((control, shape) in placement.controls) {
                val apart = shape.bounds.right <= placement.picture.left || shape.bounds.left >= placement.picture.right
                assertTrue("$control in $content", apart)
            }
            assertFalse(placement.overlapsPicture)
            assertEquals(4f / 3f, placement.picture.width / placement.picture.height, 0.001f)
        }
    }

    @Test
    fun `landscape Mega Drive in a narrow window keeps a visible picture and every control on screen`() {
        val pad = padOf("md")!!
        val fourThree = TouchLayout(pictureAspect = 4f / 3f)
        for (content in listOf(ContentSize(380f, 340f), ContentSize(360f, 300f))) {
            val placement = splitScreen(content, NO_INSETS, fourThree, pad)

            assertTrue("width in $content", placement.picture.width > 0f)
            assertTrue("height in $content", placement.picture.height > 0f)
            for ((control, shape) in placement.controls) {
                val bounds = shape.bounds
                assertTrue("$control left in $content", bounds.left >= 0f && bounds.top >= 0f)
                assertTrue("$control right in $content", bounds.right <= content.width)
                assertTrue("$control bottom in $content", bounds.bottom <= content.height)
            }
        }
    }

    private val dsPad = padOf("nds")!!
    private val stacked = 2f / 3f
    private val sideBySide = 512f / 192f

    private fun TouchPlacement.touchesPicture() =
        controls.values.any { shape ->
            val box = shape.bounds
            box.left < picture.right && box.right > picture.left && box.top < picture.bottom && box.bottom > picture.top
        }

    @Test
    fun `a Nintendo DS picture kept clear shrinks above the controls in a small portrait window`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(stacked, keepClear = true), dsPad)

        // 640 - 16 margin - 0.75 * 263.48 stack height = 426.4 high, 2 to 3 so 284.3 wide, centred.
        assertRect(37.87f, 0f, 322.13f, 426.39f, placement.picture)
        assertFalse(placement.overlapsPicture)
        assertFalse(placement.touchesPicture())
    }

    @Test
    fun `without keep clear the same Nintendo DS picture is overlapped by the controls`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(stacked, keepClear = false), dsPad)

        assertTrue(placement.overlapsPicture)
        assertTrue(placement.touchesPicture())
    }

    @Test
    fun `a roomy portrait window keeps a Nintendo DS picture at full width`() {
        val placement = splitScreen(ContentSize(360f, 1000f), NO_INSETS, TouchLayout(stacked, keepClear = true), dsPad)

        assertRect(0f, 0f, 360f, 540f, placement.picture)
        assertFalse(placement.touchesPicture())
    }

    @Test
    fun `a side by side Nintendo DS picture in landscape keeps its shape and the controls cover it`() {
        val placement =
            splitScreen(ContentSize(640f, 360f), NO_INSETS, TouchLayout(sideBySide, keepClear = true), dsPad)

        assertEquals(sideBySide, placement.picture.width / placement.picture.height, DELTA)
        assertEquals(640f, placement.picture.width, DELTA)
        assertTrue(placement.touchesPicture())
    }

    @Test
    fun `a kept clear landscape picture is as tall as its shape allows with the controls over it`() {
        val layout = TouchLayout(pictureAspect = 8f / 3f, keepClear = true)
        val placement = splitScreen(ContentSize(1200f, 360f), NO_INSETS, layout, padOf("nds")!!)

        assertRect(120f, 0f, 1080f, 360f, placement.picture)
    }

    @Test
    fun `a kept clear landscape picture too wide for the height fills the width`() {
        val layout = TouchLayout(pictureAspect = 8f / 3f, keepClear = true)
        val placement = splitScreen(ContentSize(1000f, 400f), NO_INSETS, layout, padOf("nds")!!)

        assertRect(0f, 12.5f, 1000f, 387.5f, placement.picture)
    }

    @Test
    fun `a kept clear portrait picture still stops above the controls`() {
        val layout = TouchLayout(pictureAspect = 2f / 3f, keepClear = true)
        val placement = splitScreen(ContentSize(360f, 800f), NO_INSETS, layout, padOf("nds")!!)

        val highest = placement.controls.values.minOf { it.bounds.top }
        assertTrue(placement.picture.bottom <= highest)
        assertFalse(placement.overlapsPicture)
    }

    @Test
    fun `a vertical WonderSwan picture kept clear stops above every control in a short portrait window`() {
        val view = wonderSwanView("ws", ConsoleHeld.VERTICALLY)!!
        val layout = TouchLayout(view.gameSize.aspect, keepClear = view.keepClear)
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, layout, padOf(view.padId)!!)

        val highest = placement.controls.values.minOf { it.bounds.top }
        assertTrue(placement.picture.bottom <= highest)
        assertTrue(placement.picture.height < 360f / view.gameSize.aspect)
    }
}
