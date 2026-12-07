package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val AREA = touchArea(ContentSize(360f, 800f), Insets(0f, 0f, 0f, 0f))
private val PLACEMENT = splitScreen(ContentSize(360f, 800f), Insets(0f, 0f, 0f, 0f), TouchLayout.GBA, GBA_PAD)
private val BASE = customLayoutOf(PLACEMENT, AREA)
private val AB = TouchControl.Combo(1, setOf(PadButton.A, PadButton.B))
private val SAVE = TouchControl.Action(2, TouchAction.QuickSave)
private val CENTER = Point(180f, 400f)

private fun played(layout: CustomLayout): TouchPlacement = layout.applyTo(PLACEMENT, AREA)

class TouchButtonsTest {
    @Test
    fun `a v1 text still decodes, with nothing hidden or added`() {
        val v1 = "v1;" + GBA_PAD.joinToString(";") { "${it.name}:0.5:0.25:1" }

        val decoded = decodeCustomLayout(v1, GBA_PAD)

        assertEquals(GBA_PAD.toSet(), decoded?.spots?.keys)
        assertEquals(emptySet<TouchControl>(), decoded?.hidden)
    }

    @Test
    fun `a v2 layout with a hidden control, a combo and an action is read back unchanged`() {
        val layout = BASE.hiding(TouchControl.L).adding(AB, AREA).adding(SAVE, AREA)

        val text = layout.encode()

        assertTrue(text.startsWith("v2;"))
        assertEquals(layout, decodeCustomLayout(text, GBA_PAD))
    }

    @Test
    fun `a v2 text that is corrupt decodes to no layout`() {
        val text = BASE.hiding(TouchControl.L).adding(AB, AREA).encode()

        assertNull(decodeCustomLayout(text.replace("hide:L", "hide:Turbo"), GBA_PAD))
        assertNull(decodeCustomLayout(text + ";hide:A", GBA_PAD))
        assertNull(decodeCustomLayout(text.replace("hide:L", "hide:A"), GBA_PAD))
        assertNull(decodeCustomLayout(text.replace(":A,B:", ":A:"), GBA_PAD))
        assertNull(decodeCustomLayout(text.replace(":A,B:", ":Up,A:"), GBA_PAD))
        assertNull(decodeCustomLayout(text.replace("combo:1", "combo:x"), GBA_PAD))
        assertNull(decodeCustomLayout(text + ";action:1:Menu:0.5:0.5:1", GBA_PAD))
        assertNull(decodeCustomLayout(text + ";action:3:Jump:0.5:0.5:1", GBA_PAD))
        assertNull(decodeCustomLayout(text.substringBeforeLast(":"), GBA_PAD))
    }

    @Test
    fun `a v2 text with more than eight added buttons decodes to no layout`() {
        val nine =
            (1..9).fold(BASE) { layout, id ->
                layout.copy(
                    spots =
                        layout.spots + (TouchControl.Action(id, TouchAction.Menu) to ControlSpot(0.5f, 0.5f, 1f)),
                )
            }

        assertNull(decodeCustomLayout(nine.encode(), GBA_PAD))
    }

    @Test
    fun `a hidden control is neither drawn nor hit, and takes the A and B spot with it when it is A`() {
        val hidden = played(BASE.hiding(TouchControl.A))
        val a = PLACEMENT.controls.getValue(TouchControl.A).center

        assertFalse(TouchControl.A in hidden.controls)
        assertNull(hidden.abSpot)
        assertEquals(emptySet<PadButton>(), pressedButtons(hidden, listOf(a)))
        assertNull(controlAt(hidden, a))
    }

    @Test
    fun `showing a hidden control again puts it back at the given spot`() {
        val shown = BASE.hiding(TouchControl.A).showing(TouchControl.A, BASE.spots.getValue(TouchControl.A))

        assertEquals(BASE, shown)
    }

    @Test
    fun `a combo under a finger presses all its buttons`() {
        val placement = played(BASE.adding(AB, AREA))

        assertEquals(setOf(PadButton.A, PadButton.B), pressedButtons(placement, listOf(CENTER)))
        assertEquals(AB, controlAt(placement, CENTER))
    }

    @Test
    fun `an action under a finger presses no pad button and is reported as touched`() {
        val placement = played(BASE.adding(SAVE, AREA))

        assertEquals(emptySet<PadButton>(), pressedButtons(placement, listOf(CENTER)))
        assertEquals(setOf(TouchAction.QuickSave), touchedActions(placement, listOf(CENTER)))
        assertEquals(emptySet<TouchAction>(), touchedActions(placement, listOf(Point(1f, 1f))))
        assertEquals(emptySet<TouchAction>(), touchedActions(placement, emptyList()))
    }

    @Test
    fun `action changes list what went down and what went up`() {
        val change =
            actionChange(setOf(TouchAction.Rewind, TouchAction.Menu), setOf(TouchAction.Menu, TouchAction.QuickSave))

        assertEquals(setOf(TouchAction.QuickSave), change.pressed)
        assertEquals(setOf(TouchAction.Rewind), change.released)
    }

    @Test
    fun `an added button is placed at the centre of the area at nominal size`() {
        val added = BASE.adding(AB, AREA)

        val spot = added.spots.getValue(AB)
        assertEquals(0.5f, spot.x, 0.001f)
        assertEquals(0.5f, spot.y, 0.001f)
        assertEquals(1f, spot.size, 0.001f)
        assertEquals(listOf<TouchControl>(AB), added.added)
    }

    @Test
    fun `an added button is kept inside a small area`() {
        val tiny = Rect(0f, 0f, 40f, 40f)

        val spot = BASE.adding(AB, tiny).spots.getValue(AB)

        assertEquals(0.5f, spot.x, 0.001f)
        assertEquals(0.5f, spot.y, 0.001f)
    }

    @Test
    fun `at most eight buttons can be added`() {
        val full = (1..8).fold(BASE) { layout, id -> layout.adding(TouchControl.Action(id, TouchAction.Menu), AREA) }

        assertEquals(8, full.added.size)
        assertEquals(full, full.adding(TouchControl.Action(9, TouchAction.Menu), AREA))
    }

    @Test
    fun `ids of added buttons are unique inside the layout`() {
        val layout =
            BASE
                .adding(
                    TouchControl.Action(1, TouchAction.Menu),
                    AREA,
                ).adding(TouchControl.Action(5, TouchAction.Menu), AREA)

        assertEquals(6, layout.nextId())
        assertEquals(1, BASE.nextId())
    }

    @Test
    fun `removing an added button takes it out of the layout`() {
        val layout = BASE.adding(AB, AREA).removing(AB)

        assertEquals(BASE, layout)
    }

    @Test
    fun `a combo needs two or more buttons of the pad that are not directions`() {
        val one = runCatching { TouchControl.Combo(1, setOf(PadButton.A)) }
        val dpad = runCatching { TouchControl.Combo(1, setOf(PadButton.A, PadButton.Up)) }

        assertTrue(one.isFailure)
        assertTrue(dpad.isFailure)
    }
}
