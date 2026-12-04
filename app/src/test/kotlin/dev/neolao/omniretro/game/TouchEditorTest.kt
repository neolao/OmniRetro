package dev.neolao.omniretro.game

import dev.neolao.omniretro.touch.ContentSize
import dev.neolao.omniretro.touch.ControlSpot
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.Insets
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.TouchLayout
import dev.neolao.omniretro.touch.customLayoutOf
import dev.neolao.omniretro.touch.decodeCustomLayout
import dev.neolao.omniretro.touch.encode
import dev.neolao.omniretro.touch.splitScreen
import dev.neolao.omniretro.touch.touchArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DELTA = 0.001f
private val AREA = touchArea(ContentSize(360f, 800f), Insets(0f, 0f, 0f, 0f))
private val PLACEMENT = splitScreen(ContentSize(360f, 800f), Insets(0f, 0f, 0f, 0f), TouchLayout.GBA)
private val DEFAULT = customLayoutOf(PLACEMENT, AREA)

private fun CustomLayout.at(
    control: TouchControl,
    x: Float,
    y: Float,
    size: Float = 1f,
): CustomLayout = CustomLayout(spots + (control to ControlSpot(x, y, size)))

// The saved layout has the D-pad in the middle of the area, away from every edge.
private val SAVED = DEFAULT.at(TouchControl.Dpad, 0.5f, 0.5f)

private fun editor(opacity: Float = 0.8f) = TouchEditor(PLACEMENT, AREA, SAVED, opacity)

class TouchEditorTest {
    @Test
    fun `a fresh editor has nothing selected and no change`() {
        val fresh = editor()

        assertNull(fresh.selected)
        assertEquals(SAVED, fresh.layout)
        assertEquals(0.8f, fresh.opacity, DELTA)
        assertFalse(fresh.dirty)
    }

    @Test
    fun `dragging the D-pad moves it by the delta and makes the editor dirty`() {
        val dragged = editor().drag(TouchControl.Dpad, 36f, -80f)

        val spot = dragged.layout.spots.getValue(TouchControl.Dpad)
        assertEquals(0.6f, spot.x, DELTA)
        assertEquals(0.4f, spot.y, DELTA)
        assertEquals(1f, spot.size, DELTA)
        assertTrue(dragged.dirty)
    }

    @Test
    fun `dragging an unselected control selects it`() {
        val dragged = editor().select(TouchControl.A).drag(TouchControl.Dpad, 10f, 0f)

        assertEquals(TouchControl.Dpad, dragged.selected)
    }

    @Test
    fun `dragging past the edge keeps the control inside the area`() {
        val dragged = editor().drag(TouchControl.Dpad, 1000f, 0f)

        assertEquals(0.8f, dragged.layout.spots.getValue(TouchControl.Dpad).x, DELTA)
    }

    @Test
    fun `selecting nothing deselects`() {
        assertNull(editor().select(TouchControl.B).select(null).selected)
    }

    @Test
    fun `selecting alone is not a change`() {
        assertFalse(editor().select(TouchControl.B).dirty)
    }

    @Test
    fun `resizing sizes the selected control only`() {
        val resized = editor().select(TouchControl.A).resize(1.5f)

        assertEquals(1.5f, resized.layout.spots.getValue(TouchControl.A).size, DELTA)
        assertEquals(1f, resized.layout.spots.getValue(TouchControl.B).size, DELTA)
        assertTrue(resized.dirty)
    }

    @Test
    fun `resizing is limited to 0 375 and twice the nominal size`() {
        val selected = editor().select(TouchControl.A)

        assertEquals(2f, selected.resize(3f).layout.spots.getValue(TouchControl.A).size, DELTA)
        assertEquals(0.375f, selected.resize(0.1f).layout.spots.getValue(TouchControl.A).size, DELTA)
    }

    @Test
    fun `resizing without a selection changes nothing`() {
        val resized = editor().resize(1.5f)

        assertEquals(SAVED, resized.layout)
        assertFalse(resized.dirty)
    }

    @Test
    fun `reset puts the default layout back and keeps the opacity`() {
        val reset = editor(opacity = 0.8f).drag(TouchControl.Dpad, 10f, 0f).withOpacity(0.4f).reset()

        assertEquals(DEFAULT, reset.layout)
        assertEquals(0.4f, reset.opacity, DELTA)
        assertTrue(reset.dirty)
    }

    @Test
    fun `reset on the default layout is not a change`() {
        val reset = TouchEditor(PLACEMENT, AREA, DEFAULT, 1f).reset()

        assertFalse(reset.dirty)
    }

    @Test
    fun `changing the opacity makes the editor dirty`() {
        val faded = editor().withOpacity(0.3f)

        assertEquals(0.3f, faded.opacity, DELTA)
        assertTrue(faded.dirty)
    }

    @Test
    fun `opacity is limited between a tenth and opaque`() {
        assertEquals(0.1f, editor().withOpacity(0f).opacity, DELTA)
        assertEquals(1f, editor().withOpacity(5f).opacity, DELTA)
    }

    @Test
    fun `a layout with a control at the smallest and the largest size survives opening and Done`() {
        val extremes = DEFAULT.at(TouchControl.A, 1f, 0.5f, 2f).at(TouchControl.Start, 0.5f, 0.5f, 0.375f)

        val opened = TouchEditor(PLACEMENT, AREA, extremes, 1f).withOpacity(0.5f)

        assertEquals(extremes, decodeCustomLayout(opened.layoutToStore!!.encode()))
    }

    @Test
    fun `Done stores nothing after a reset to the default`() {
        assertNull(editor().reset().layoutToStore)
    }

    @Test
    fun `the editor keeps the orientation and default it was opened with`() {
        val sideways = splitScreen(ContentSize(800f, 360f), Insets(0f, 0f, 0f, 0f), TouchLayout.GBA)

        val portraitEditor = editor()
        val landscapeEditor = TouchEditor(sideways, AREA, SAVED, 1f)

        assertFalse(portraitEditor.landscape)
        assertTrue(landscapeEditor.landscape)
        assertEquals(DEFAULT, portraitEditor.default)
        assertEquals(customLayoutOf(sideways, AREA), landscapeEditor.default)
    }

    @Test
    fun `the orientation to save survives editing`() {
        val edited = editor().drag(TouchControl.A, 5f, 5f).withOpacity(0.4f).reset()

        assertFalse(edited.landscape)
        assertEquals(PLACEMENT, edited.defaultPlacement)
    }
}
