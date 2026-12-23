package dev.neolao.omniretro.touch

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

private const val DELTA = 0.01f
private val NO_INSETS = Insets(0f, 0f, 0f, 0f)
private val SMALL_SCREENS = listOf(ContentSize(360f, 640f), ContentSize(640f, 360f))
private val ALL_SCREENS =
    SMALL_SCREENS +
        listOf(
            ContentSize(320f, 480f),
            ContentSize(360f, 520f),
            ContentSize(800f, 1280f),
            ContentSize(1280f, 800f),
        )
private val PICTURES = listOf(TouchLayout.GBA, TouchLayout(4f / 3f), TouchLayout.FILL)
private const val GBA_SPOTS =
    "Dpad:0.2:0.8:1.0;A:0.9:0.7:1.0;B:0.8:0.8:1.0;L:0.1:0.1:1.0;R:0.9:0.1:1.0;Start:0.6:0.9:1.0;Select:0.4:0.9:1.0"
private const val NES_SPOTS = "Dpad:0.2:0.8:1;A:0.9:0.7:1;B:0.8:0.8:1;Start:0.6:0.9:1;Select:0.4:0.9:1"
private val SYSTEMS = KNOWN_PADS.filter { padOf(it) != null }

private fun pad(system: String): List<TouchControl.Default> = padOf(system)!!

private fun names(pad: List<TouchControl.Default>): List<String> = pad.map { it.name }

private fun overlap(
    a: Shape,
    b: Shape,
): Boolean {
    if (a is Circle && b is Circle) {
        return hypot(a.center.x - b.center.x, a.center.y - b.center.y) < a.radius + b.radius
    }
    if (a is Circle && b is Rect) {
        return circleOverlapsRect(a, b)
    }
    if (a is Rect && b is Circle) {
        return circleOverlapsRect(b, a)
    }
    val first = a.bounds
    val second = b.bounds
    return first.left < second.right &&
        second.left < first.right &&
        first.top < second.bottom &&
        second.top < first.bottom
}

private fun circleOverlapsRect(
    circle: Circle,
    rect: Rect,
): Boolean {
    val x = circle.center.x.coerceIn(rect.left, rect.right)
    val y = circle.center.y.coerceIn(rect.top, rect.bottom)
    return hypot(circle.center.x - x, circle.center.y - y) < circle.radius
}

private fun overlappingPairs(placement: TouchPlacement): List<String> {
    val entries = placement.controls.entries.toList()
    val pairs = mutableListOf<String>()
    for (i in entries.indices) {
        for (j in i + 1 until entries.size) {
            if (overlap(entries[i].value, entries[j].value)) {
                pairs += "${entries[i].key.name}/${entries[j].key.name}"
            }
        }
    }
    return pairs
}

private fun assertCircle(
    expected: Triple<Float, Float, Float>,
    actual: Shape?,
) {
    val circle = actual as Circle
    assertEquals(expected.first, circle.center.x, DELTA)
    assertEquals(expected.second, circle.center.y, DELTA)
    assertEquals(expected.third, circle.radius, DELTA)
}

private fun assertRect(
    expected: List<Float>,
    actual: Shape?,
) {
    val rect = actual as Rect
    assertEquals(expected, listOf(rect.left, rect.top, rect.right, rect.bottom))
}

class TouchPadTest {
    @Test
    fun `each console has exactly its gamepad buttons`() {
        assertEquals(listOf("Dpad", "A", "B", "L", "R", "Start", "Select"), names(pad("gba")))
        assertEquals(listOf("Dpad", "A", "B", "Start", "Select"), names(pad("nes")))
        assertEquals(listOf("Dpad", "A", "B", "Start", "Select"), names(pad("gb")))
        assertEquals(listOf("Dpad", "A", "B", "Start", "Select"), names(pad("gbc")))
        assertEquals(listOf("Dpad", "A", "B", "X", "Y", "L", "R", "Start", "Select"), names(pad("snes")))
        assertEquals(listOf("Dpad", "Y", "B", "A", "Start"), names(pad("md")))
        assertEquals(listOf("Dpad", "B", "A", "Start"), names(pad("sms")))
        assertEquals(listOf("Dpad", "B", "A", "Start"), names(pad("gg")))
        assertEquals(listOf("Dpad", "B", "L", "L2", "Start", "Select"), names(pad("atari2600")))
        assertEquals(listOf("Dpad", "B", "A", "Start", "Select"), names(pad("atari7800")))
        assertEquals(listOf("Dpad", "A", "B", "L", "R", "Start"), names(pad("lynx")))
        assertEquals(listOf("Dpad", "A", "B", "Start", "Select"), names(pad("pce")))
        assertEquals(listOf("Dpad", "B", "A", "Start"), names(pad("ngp")))
        assertEquals(listOf("Dpad", "B", "A", "Start"), names(pad("ngc")))
        assertEquals(listOf("Dpad", "Ypad", "A", "B", "Start"), names(pad("ws")))
        assertEquals(listOf("Dpad", "Ypad", "A", "B", "Start"), names(pad("wsc")))
        assertEquals(listOf("Dpad", "Xpad", "RoundL", "RoundR", "Start"), names(pad("ws_vertical")))
        assertEquals(listOf("Dpad", "Xpad", "RoundL", "RoundR", "Start"), names(pad("wsc_vertical")))
    }

    @Test
    fun `only the WonderSwan and arcade consoles have a vertical pad`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, system in setOf("ws", "wsc", "arcade"), padOf("${system}_vertical") != null)
        }
        assertNull(padOf("ws_vertical_vertical"))
        assertEquals(listOf("ws", "ws_vertical"), padIdsOf("ws"))
        assertEquals(listOf("wsc", "wsc_vertical"), padIdsOf("wsc"))
        assertEquals(listOf("arcade", "arcade_vertical"), padIdsOf("arcade"))
        assertEquals(listOf("gba"), padIdsOf("gba"))
    }

    @Test
    fun `only the wonderswan pads have the Y pad`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, system == "ws" || system == "wsc", TouchControl.Ypad in pad(system))
        }
    }

    @Test
    fun `the Y pad presses R2 up, R right, L2 down and L left`() {
        assertEquals(setOf(PadButton.R2, PadButton.R, PadButton.L2, PadButton.L), TouchControl.Ypad.buttons)
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(14f / 9f), pad("ws"))
        val shape = placement.controls.getValue(TouchControl.Ypad)
        val reach = shape.bounds.width / 2 * 0.75f
        val centre = shape.center
        val expected =
            mapOf(
                Point(centre.x, centre.y - reach) to setOf(PadButton.R2),
                Point(centre.x + reach, centre.y) to setOf(PadButton.R),
                Point(centre.x, centre.y + reach) to setOf(PadButton.L2),
                Point(centre.x - reach, centre.y) to setOf(PadButton.L),
            )

        for ((point, buttons) in expected) {
            assertEquals("$point", buttons, pressedButtons(placement, listOf(point)))
        }
    }

    @Test
    fun `a finger between two arms of the Y pad presses both and one at its centre presses none`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(14f / 9f), pad("ws"))
        val shape = placement.controls.getValue(TouchControl.Ypad)
        val reach = shape.bounds.width / 2 * 0.5f
        val centre = shape.center

        assertEquals(
            setOf(PadButton.R2, PadButton.R),
            pressedButtons(placement, listOf(Point(centre.x + reach, centre.y - reach))),
        )
        assertEquals(emptySet<PadButton>(), pressedButtons(placement, listOf(centre)))
    }

    @Test
    fun `the Y pad is smaller than the D-pad and sits right of centre above A and B`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(14f / 9f), pad("ws")).controls
            val ypad = controls.getValue(TouchControl.Ypad)
            val dpad = controls.getValue(TouchControl.Dpad)
            val a = controls.getValue(TouchControl.A)
            val b = controls.getValue(TouchControl.B)

            assertTrue("$content", ypad.bounds.width < dpad.bounds.width)
            assertEquals("$content", (a.center.x + b.center.x) / 2, ypad.center.x, DELTA)
            assertTrue("$content", ypad.bounds.bottom <= minOf(a.bounds.top, b.bounds.top))
        }
    }

    @Test
    fun `the wonderswan pad keeps A and B adjacent so one finger can press both`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(14f / 9f), pad("ws"))

        assertEquals(
            setOf(PadButton.A, PadButton.B),
            pressedButtons(placement, listOf(placement.abSpot!!.center)),
        )
    }

    @Test
    fun `a wonderswan layout round trips, needs the Y pad and is refused for another pad`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("ws"))
        val layout = customLayoutOf(placement, AREA)
        val text = "v2;Dpad:0.2:0.8:1;Ypad:0.8:0.3:1;A:0.9:0.7:1;B:0.8:0.8:1;Start:0.5:0.9:1"

        assertEquals(layout, decodeCustomLayout(layout.encode(), pad("ws")))
        assertNotNull(decodeCustomLayout(text, pad("ws")))
        assertNull(decodeCustomLayout(text.replace("Ypad:0.8:0.3:1;", ""), pad("ws")))
        assertNull(decodeCustomLayout(text, pad("nes")))
        assertNull(decodeCustomLayout(layout.encode(), pad("gba")))
    }

    @Test
    fun `a wonderswan combination can press the Y pad buttons`() {
        assertEquals(
            listOf(PadButton.A, PadButton.B, PadButton.L, PadButton.R, PadButton.L2, PadButton.R2, PadButton.Start),
            comboButtonsOf(pad("ws")),
        )
    }

    private fun verticalPlacement(content: ContentSize = ContentSize(360f, 640f)) =
        splitScreen(content, NO_INSETS, TouchLayout(9f / 14f, keepClear = false), pad("ws_vertical"))

    @Test
    fun `the X pad presses Y up, X right, A down and B left`() {
        assertEquals(setOf(PadButton.Y, PadButton.X, PadButton.A, PadButton.B), TouchControl.Xpad.buttons)
        val placement = verticalPlacement()
        val shape = placement.controls.getValue(TouchControl.Xpad)
        val reach = shape.bounds.width / 2 * 0.75f
        val centre = shape.center
        val expected =
            mapOf(
                Point(centre.x, centre.y - reach) to setOf(PadButton.Y),
                Point(centre.x + reach, centre.y) to setOf(PadButton.X),
                Point(centre.x, centre.y + reach) to setOf(PadButton.A),
                Point(centre.x - reach, centre.y) to setOf(PadButton.B),
            )

        for ((point, buttons) in expected) {
            assertEquals("$point", buttons, pressedButtons(placement, listOf(point)))
        }
        assertEquals(emptySet<PadButton>(), pressedButtons(placement, listOf(centre)))
    }

    @Test
    fun `the vertical A and B press the RetroPad L and R`() {
        val placement = verticalPlacement()

        assertEquals(
            setOf(PadButton.L),
            pressedButtons(placement, listOf(placement.controls.getValue(TouchControl.RoundL).center)),
        )
        assertEquals(
            setOf(PadButton.R),
            pressedButtons(placement, listOf(placement.controls.getValue(TouchControl.RoundR).center)),
        )
        assertTrue(placement.controls.getValue(TouchControl.RoundL) is Circle)
    }

    @Test
    fun `the vertical pad controls do not overlap and stay in the content`() {
        for (content in ALL_SCREENS) {
            val placement = verticalPlacement(content)
            assertEquals("$content", emptyList<String>(), overlappingPairs(placement))
            for ((control, shape) in placement.controls) {
                assertTrue("$content ${control.name}", shape.bounds.left >= 0f && shape.bounds.right <= content.width)
                assertTrue("$content ${control.name}", shape.bounds.top >= 0f && shape.bounds.bottom <= content.height)
            }
        }
    }

    @Test
    fun `a vertical layout round trips and is refused for the horizontal pad`() {
        val layout = customLayoutOf(verticalPlacement(), AREA)

        assertEquals(layout, decodeCustomLayout(layout.encode(), pad("ws_vertical")))
        assertNull(decodeCustomLayout(layout.encode(), pad("ws")))
        val horizontal =
            customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("ws")), AREA)
        assertNull(decodeCustomLayout(horizontal.encode(), pad("ws_vertical")))
    }

    @Test
    fun `a vertical combination can press the X pad and the vertical A and B buttons`() {
        assertEquals(
            listOf(PadButton.A, PadButton.B, PadButton.X, PadButton.Y, PadButton.L, PadButton.R, PadButton.Start),
            comboButtonsOf(pad("ws_vertical")),
        )
    }

    @Test
    fun `only the atari 2600, PlayStation and nintendo 64 pads have the L2 control`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, system in setOf("atari2600", "psx", "n64"), TouchControl.L2 in pad(system))
        }
    }

    @Test
    fun `the atari 2600 difficulty controls sit on the shoulder row above the D-pad`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("atari2600")).controls
            val l = controls.getValue(TouchControl.L).bounds
            val l2 = controls.getValue(TouchControl.L2).bounds
            val dpad = controls.getValue(TouchControl.Dpad).bounds

            assertEquals("$content", l.top, l2.top, DELTA)
            assertTrue("$content L2 right of L", l2.left >= l.right)
            assertTrue("$content shoulders above the D-pad", l.bottom <= dpad.top)
        }
    }

    @Test
    fun `a finger on the 2600 difficulty controls presses L and L2`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("atari2600"))

        val l = placement.controls.getValue(TouchControl.L).center
        val l2 = placement.controls.getValue(TouchControl.L2).center
        assertEquals(setOf(PadButton.L), pressedButtons(placement, listOf(l)))
        assertEquals(setOf(PadButton.L2), pressedButtons(placement, listOf(l2)))
    }

    @Test
    fun `an atari 2600 layout round trips and a layout of another pad is refused for it`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("atari2600"))
        val a2600 = customLayoutOf(placement, AREA)

        assertEquals(a2600, decodeCustomLayout(a2600.encode(), pad("atari2600")))
        assertNull(decodeCustomLayout(a2600.encode(), pad("gba")))
        val gba = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("gba")), AREA)
        assertEquals(gba, decodeCustomLayout(gba.encode(), pad("gba")))
        assertNull(decodeCustomLayout("${gba.encode()};L2:0.1:0.1:1", pad("gba")))
    }

    @Test
    fun `a system with no known pad has no touch controls`() {
        assertNull(padOf("unknown"))
        assertNull(padOf(""))
        assertNull(padOf("GBA"))
    }

    @Test
    fun `a combination offers only the buttons of the pad`() {
        assertEquals(
            listOf(PadButton.A, PadButton.B, PadButton.Start, PadButton.Select),
            comboButtonsOf(pad("nes")),
        )
        assertEquals(
            listOf(PadButton.A, PadButton.B, PadButton.L, PadButton.R, PadButton.Start, PadButton.Select),
            comboButtonsOf(pad("gba")),
        )
        assertEquals(
            listOf(
                PadButton.A,
                PadButton.B,
                PadButton.X,
                PadButton.Y,
                PadButton.L,
                PadButton.R,
                PadButton.Start,
                PadButton.Select,
            ),
            comboButtonsOf(pad("snes")),
        )
    }

    @Test
    fun `a placement holds exactly the controls of its pad`() {
        for (system in SYSTEMS) {
            for (content in ALL_SCREENS) {
                val placement = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad(system))

                assertEquals("$system $content", pad(system).toSet(), placement.controls.keys)
            }
        }
    }

    @Test
    fun `an empty pad places no control`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, emptyList())

        assertTrue(placement.controls.isEmpty())
    }

    @Test
    fun `no two controls of any pad overlap on small and large screens in both orientations`() {
        for (system in SYSTEMS) {
            for (content in ALL_SCREENS) {
                for (picture in PICTURES) {
                    val placement = splitScreen(content, NO_INSETS, picture, pad(system))

                    assertEquals("$system $content $picture", emptyList<String>(), overlappingPairs(placement))
                }
            }
        }
    }

    @Test
    fun `every control of every pad stays inside the screen`() {
        for (system in SYSTEMS) {
            for (content in ALL_SCREENS) {
                val placement = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad(system))

                for ((control, shape) in placement.controls) {
                    val bounds = shape.bounds
                    val inside =
                        bounds.left >= 0f &&
                            bounds.top >= 0f &&
                            bounds.right <= content.width &&
                            bounds.bottom <= content.height
                    assertTrue("$system ${control.name} on $content: $bounds", inside)
                }
            }
        }
    }

    @Test
    fun `the gba placement is unchanged in portrait`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("gba"))

        assertEquals(1f, placement.scale, DELTA)
        assertCircle(Triple(88f, 512f, 72f), placement.controls[TouchControl.Dpad])
        assertCircle(Triple(312f, 498.26f, 32f), placement.controls[TouchControl.A])
        assertCircle(Triple(258.26f, 552f, 32f), placement.controls[TouchControl.B])
        assertRect(listOf(16f, 240f, 104f, 284f), placement.controls[TouchControl.L])
        assertRect(listOf(256f, 240f, 344f, 284f), placement.controls[TouchControl.R])
        assertRect(listOf(184f, 592f, 256f, 624f), placement.controls[TouchControl.Start])
        assertRect(listOf(104f, 592f, 176f, 624f), placement.controls[TouchControl.Select])
    }

    @Test
    fun `the gba placement is unchanged in landscape`() {
        val placement = splitScreen(ContentSize(640f, 360f), NO_INSETS, TouchLayout.GBA, pad("gba"))

        assertEquals(0.75f, placement.scale, DELTA)
        assertCircle(Triple(70f, 260f, 54f), placement.controls[TouchControl.Dpad])
        assertCircle(Triple(590.15f, 249.69f, 24f), placement.controls[TouchControl.A])
        assertCircle(Triple(549.85f, 290f, 24f), placement.controls[TouchControl.B])
        assertRect(listOf(37f, 16f, 103f, 49f), placement.controls[TouchControl.L])
        assertRect(listOf(537f, 16f, 603f, 49f), placement.controls[TouchControl.R])
        assertRect(listOf(543f, 320f, 597f, 344f), placement.controls[TouchControl.Start])
        assertRect(listOf(43f, 320f, 97f, 344f), placement.controls[TouchControl.Select])
    }

    @Test
    fun `the two button pads keep the gba place of A and B`() {
        val gba = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("gba"))
        val nes = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("nes"))

        assertEquals(gba.controls.getValue(TouchControl.A).center, nes.controls.getValue(TouchControl.A).center)
        assertEquals(gba.controls.getValue(TouchControl.B).center, nes.controls.getValue(TouchControl.B).center)
    }

    @Test
    fun `the snes face buttons form a diamond with X on top, Y left, A right and B at the bottom`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("snes")).controls
            val a = controls.getValue(TouchControl.A).center
            val b = controls.getValue(TouchControl.B).center
            val x = controls.getValue(TouchControl.X).center
            val y = controls.getValue(TouchControl.Y).center

            assertEquals("$content", x.x, b.x, DELTA)
            assertEquals("$content", a.y, y.y, DELTA)
            assertTrue("$content X above the A/Y line", x.y < a.y)
            assertTrue("$content B below the A/Y line", b.y > a.y)
            assertTrue("$content Y left of the X/B line", y.x < x.x)
            assertTrue("$content A right of the X/B line", a.x > x.x)
            assertEquals("$content", a.x - x.x, x.x - y.x, DELTA)
            assertEquals("$content", b.y - a.y, a.y - x.y, DELTA)
        }
    }

    @Test
    fun `the snes diamond sits right of the D-pad and below the shoulders`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("snes")).controls
            val dpad = controls.getValue(TouchControl.Dpad).bounds
            val shoulder = controls.getValue(TouchControl.R).bounds
            val y = controls.getValue(TouchControl.Y).bounds
            val x = controls.getValue(TouchControl.X).bounds

            assertTrue("$content", y.left > dpad.right)
            assertTrue("$content", x.top > shoulder.bottom)
        }
    }

    @Test
    fun `without L and R the stack has no top row so the other controls can be larger`() {
        val content = ContentSize(360f, 480f)
        val gba = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("gba"))
        val nes = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("nes"))

        assertTrue("${nes.scale} vs ${gba.scale}", nes.scale > gba.scale)
    }

    @Test
    fun `Start and Select stay at the bottom of every pad in both orientations`() {
        for (system in SYSTEMS) {
            for (content in SMALL_SCREENS) {
                val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad(system)).controls
                val start = controls.getValue(TouchControl.Start).bounds
                val dpad = controls.getValue(TouchControl.Dpad).bounds

                assertTrue("$system $content", start.top >= dpad.bottom)
                val select = controls[TouchControl.Select]?.bounds
                if (select != null) {
                    assertTrue("$system $content", select.top >= dpad.bottom)
                }
                assertEquals("$system $content", content.height - 16f, start.bottom, DELTA)
            }
        }
    }

    @Test
    fun `a finger on a snes button presses only that button`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("snes"))
        val expected =
            mapOf(
                TouchControl.X to PadButton.X,
                TouchControl.Y to PadButton.Y,
                TouchControl.A to PadButton.A,
                TouchControl.B to PadButton.B,
            )

        for ((control, button) in expected) {
            val centre = placement.controls.getValue(control).center

            assertEquals(setOf(button), pressedButtons(placement, listOf(centre)))
        }
    }

    @Test
    fun `A and B share a spot on the diamond as they are adjacent, and X and Y do not`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("snes"))
        val spot = placement.abSpot

        assertNotNull(spot)
        assertEquals(setOf(PadButton.A, PadButton.B), pressedButtons(placement, listOf(spot!!.center)))
    }

    @Test
    fun `the mega drive buttons sit in a row of three, labelled A B C from the left`() {
        for (content in ALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("md")).controls
            val a = controls.getValue(TouchControl.Y).center
            val b = controls.getValue(TouchControl.B).center
            val c = controls.getValue(TouchControl.A).center

            assertEquals("$content", a.y, b.y, DELTA)
            assertEquals("$content", b.y, c.y, DELTA)
            assertTrue("$content", a.x < b.x && b.x < c.x)
            assertEquals("$content", b.x - a.x, c.x - b.x, DELTA)
        }
    }

    @Test
    fun `the mega drive row is level with the D-pad and right of it in portrait`() {
        val controls = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("md")).controls
        val dpad = controls.getValue(TouchControl.Dpad)

        assertEquals(dpad.center.y, controls.getValue(TouchControl.B).center.y, DELTA)
        assertTrue(controls.getValue(TouchControl.Y).bounds.left > dpad.bounds.right)
    }

    @Test
    fun `a finger on a mega drive button presses the RetroPad button behind its label`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("md"))

        for (button in listOf(PadButton.Y, PadButton.B, PadButton.A)) {
            val control = pad("md").first { it.buttons == setOf(button) }
            val centre = placement.controls.getValue(control).center

            assertEquals(setOf(button), pressedButtons(placement, listOf(centre)))
        }
    }

    @Test
    fun `a mega drive layout round trips and is refused with X or L`() {
        val md = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("md")), AREA)

        assertEquals(md, decodeCustomLayout(md.encode(), pad("md")))
        assertNull(decodeCustomLayout("${md.encode()};X:0.1:0.1:1", pad("md")))
        assertNull(decodeCustomLayout("${md.encode()};L:0.1:0.1:1", pad("md")))
        assertNull(decodeCustomLayout(md.encode(), pad("nes")))
        val snes = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("snes")), AREA)
        assertNull(decodeCustomLayout(snes.encode(), pad("md")))
    }

    @Test
    fun `a master system layout round trips for sms and gg`() {
        val sms = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("sms")), AREA)

        assertEquals(sms, decodeCustomLayout(sms.encode(), pad("gg")))
        assertNull(decodeCustomLayout("${sms.encode()};Select:0.1:0.1:1", pad("sms")))
    }

    @Test
    fun `a gba layout saved by the current format still decodes for gba`() {
        val saved = "v2;$GBA_SPOTS"

        val decoded = decodeCustomLayout(saved, pad("gba"))

        assertEquals(pad("gba").toSet(), decoded?.spots?.keys)
        assertEquals(ControlSpot(0.2f, 0.8f, 1f), decoded?.spots?.get(TouchControl.Dpad))
    }

    @Test
    fun `a gba layout hiding L still decodes for gba`() {
        val saved = "v2;${GBA_SPOTS.replace("L:0.1:0.1:1.0;", "")};hide:L"

        val decoded = decodeCustomLayout(saved, pad("gba"))

        assertEquals(setOf(TouchControl.L), decoded?.hidden)
    }

    @Test
    fun `a layout holding L is not accepted for nes`() {
        val gbaLayout =
            customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("gba")), AREA)

        assertNull(decodeCustomLayout(gbaLayout.encode(), pad("nes")))
        assertNull(
            decodeCustomLayout(
                "v2;$NES_SPOTS;hide:L",
                pad("nes"),
            ),
        )
    }

    @Test
    fun `a nes layout round trips for nes and is not accepted for gba or snes`() {
        val nes = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("nes")), AREA)

        assertEquals(nes, decodeCustomLayout(nes.encode(), pad("nes")))
        assertNull(decodeCustomLayout(nes.encode(), pad("gba")))
        assertNull(decodeCustomLayout(nes.encode(), pad("snes")))
    }

    @Test
    fun `a snes layout with X and Y round trips for snes only`() {
        val snes = customLayoutOf(splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout.GBA, pad("snes")), AREA)

        assertEquals(snes, decodeCustomLayout(snes.encode(), pad("snes")))
        assertNull(decodeCustomLayout(snes.encode(), pad("gba")))
    }

    @Test
    fun `a combination holding a button the pad has not is not accepted`() {
        val combo = "combo:1:A,X:0.5:0.5:1"

        assertNull(decodeCustomLayout("v2;$GBA_SPOTS;$combo", pad("gba")))
        assertNull(decodeCustomLayout("v2;$NES_SPOTS;$combo", pad("nes")))
        val snesLayout = "v2;$GBA_SPOTS;X:0.1:0.1:1;Y:0.2:0.2:1;$combo"
        assertNotNull(decodeCustomLayout(snesLayout, pad("snes")))
    }

    @Test
    fun `an empty pad accepts only an empty layout`() {
        assertNull(decodeCustomLayout("v2;Dpad:0.2:0.8:1", emptyList()))
        assertEquals(CustomLayout(emptyMap()), decodeCustomLayout("v2", emptyList()))
    }

    @Test
    fun `the nintendo ds has the super nintendo pad`() {
        assertEquals(names(pad("snes")), names(pad("nds")))
        assertEquals(listOf("Dpad", "A", "B", "X", "Y", "L", "R", "Start", "Select"), names(pad("nds")))
    }

    @Test
    fun `the PlayStation pad has the diamond, four shoulders and both sticks`() {
        assertEquals(
            listOf("Dpad", "LeftStick", "RightStick", "A", "B", "X", "Y", "L", "R", "L2", "R2", "Start", "Select"),
            names(pad("psx")),
        )
    }

    @Test
    fun `the pc engine cd pad is the pc engine pad`() {
        assertEquals(pad("pce"), pad("pcecd"))
        assertEquals(listOf("Dpad", "A", "B", "Start", "Select"), names(pad("pcecd")))
    }

    @Test
    fun `the sega cd pad is the mega drive pad`() {
        assertEquals(pad("md"), pad("segacd"))
    }

    @Test
    fun `the PlayStation L2 and R2 sit above L and R, each over its own side`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("psx")).controls
            val l = controls.getValue(TouchControl.L).bounds
            val r = controls.getValue(TouchControl.R).bounds
            val l2 = controls.getValue(TouchControl.L2).bounds
            val r2 = controls.getValue(TouchControl.R2).bounds
            val dpad = controls.getValue(TouchControl.Dpad).bounds

            assertEquals("$content", l.left, l2.left, DELTA)
            assertEquals("$content", r.left, r2.left, DELTA)
            assertTrue("$content L2 above L", l2.bottom <= l.top)
            assertTrue("$content R2 above R", r2.bottom <= r.top)
            assertTrue("$content shoulders above the D-pad", l.bottom <= dpad.top)
        }
    }

    @Test
    fun `a PlayStation layout survives the codec and a finger on R2 presses R2`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("psx"))
        val layout = customLayoutOf(placement, AREA)
        val r2 = placement.controls.getValue(TouchControl.R2).center

        assertEquals(layout, decodeCustomLayout(layout.encode(), pad("psx")))
        assertEquals(setOf(PadButton.R2), pressedButtons(placement, listOf(r2)))
    }

    @Test
    fun `the PSP pad is the PlayStation pad without L2, R2 and the right stick`() {
        assertEquals(
            listOf("Dpad", "LeftStick", "A", "B", "X", "Y", "L", "R", "Start", "Select"),
            names(pad("psp")),
        )
        assertEquals(names(pad("psx")) - setOf("L2", "R2", "RightStick"), names(pad("psp")))
    }

    @Test
    fun `the nintendo 64 pad has the D-pad, A, B, Z, L, R, Start, the C cross and the left stick`() {
        assertEquals(listOf("Dpad", "LeftStick", "Cpad", "Y", "B", "L2", "L", "R", "Start"), names(pad("n64")))
    }

    @Test
    fun `only the three analog consoles have a left stick and only the PlayStation a right stick`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, system in setOf("n64", "psp", "psx"), TouchControl.LeftStick in pad(system))
            assertEquals(system, system == "psx", TouchControl.RightStick in pad(system))
        }
    }

    @Test
    fun `no pad has both the C cross and the right stick as both drive the right stick`() {
        for (id in KNOWN_PADS) {
            val pad = pad(id)
            assertTrue(id, TouchControl.Cpad !in pad || TouchControl.RightStick !in pad)
        }
    }

    @Test
    fun `the sticks press no button`() {
        assertEquals(emptySet<PadButton>(), TouchControl.LeftStick.buttons)
        assertEquals(emptySet<PadButton>(), TouchControl.RightStick.buttons)
        assertEquals(DPAD_SIZE, TouchControl.LeftStick.width, DELTA)
        assertTrue(TouchControl.RightStick.round)
    }

    @Test
    fun `the C cross presses the four right stick directions`() {
        assertEquals(
            setOf(
                PadButton.RightStickUp,
                PadButton.RightStickRight,
                PadButton.RightStickDown,
                PadButton.RightStickLeft,
            ),
            TouchControl.Cpad.buttons,
        )
    }

    @Test
    fun `a finger on an arm of the C cross presses that stick direction and one at its centre none`() {
        for (content in SMALL_SCREENS) {
            val placement = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("n64"))
            val shape = placement.controls.getValue(TouchControl.Cpad)
            val reach = shape.bounds.width / 2 * 0.75f
            val centre = shape.center
            val expected =
                mapOf(
                    Point(centre.x, centre.y - reach) to setOf(PadButton.RightStickUp),
                    Point(centre.x + reach, centre.y) to setOf(PadButton.RightStickRight),
                    Point(centre.x, centre.y + reach) to setOf(PadButton.RightStickDown),
                    Point(centre.x - reach, centre.y) to setOf(PadButton.RightStickLeft),
                    centre to emptySet(),
                )

            for ((point, buttons) in expected) {
                assertEquals("$content $point", buttons, pressedButtons(placement, listOf(point)))
            }
        }
    }

    @Test
    fun `a finger between two arms of the C cross presses no direction`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("n64"))
        val shape = placement.controls.getValue(TouchControl.Cpad)
        val reach = shape.bounds.width / 2 * 0.5f
        val corner = Point(shape.center.x + reach, shape.center.y - reach)

        assertEquals(emptySet<PadButton>(), pressedButtons(placement, listOf(corner)))
    }

    @Test
    fun `the nintendo 64 shoulders sit in two rows with the C cross and D-pad below them and above the stick`() {
        for (content in SMALL_SCREENS) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("n64")).controls
            val z = controls.getValue(TouchControl.L2).bounds
            val l = controls.getValue(TouchControl.L).bounds
            val r = controls.getValue(TouchControl.R).bounds
            val c = controls.getValue(TouchControl.Cpad).bounds
            val dpad = controls.getValue(TouchControl.Dpad).bounds
            val stick = controls.getValue(TouchControl.LeftStick).bounds

            assertTrue("$content Z above L", z.bottom <= l.top)
            assertEquals("$content", l.top, r.top, DELTA)
            assertTrue("$content C cross below the shoulders", l.bottom <= c.top)
            assertTrue("$content D-pad below the shoulders", l.bottom <= dpad.top)
            assertTrue("$content C cross above the stick", c.bottom <= stick.top)
            assertTrue("$content D-pad above the stick", dpad.bottom <= stick.top)
        }
    }

    @Test
    fun `the analog pads keep every control apart and inside the content, the stick below the D-pad`() {
        val screens =
            listOf(
                ContentSize(360f, 640f),
                ContentSize(411f, 891f),
                ContentSize(320f, 568f),
                ContentSize(891f, 411f),
                ContentSize(800f, 400f),
            )
        for (id in listOf("n64", "psp", "psx")) {
            for (content in screens + extraScreens(id)) {
                val placement = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad(id))
                assertEquals("$id $content", emptyList<String>(), overlappingPairs(placement))
                for ((control, shape) in placement.controls) {
                    val bounds = shape.bounds
                    assertTrue("$id $content ${control.name}", bounds.left >= 0f && bounds.right <= content.width)
                    assertTrue("$id $content ${control.name}", bounds.top >= 0f && bounds.bottom <= content.height)
                }
                val dpad = placement.controls.getValue(TouchControl.Dpad).bounds
                val stick = placement.controls.getValue(TouchControl.LeftStick).bounds
                assertTrue("$id $content", dpad.bottom <= stick.top)
                assertTrue("$id $content D-pad smaller than the stick", dpad.width < stick.width)
            }
        }
    }

    private fun extraScreens(id: String): List<ContentSize> {
        if (id == "psx") {
            return emptyList()
        }
        return listOf(ContentSize(640f, 360f))
    }

    @Test
    fun `the PlayStation right stick sits above the face buttons and clear of the left column`() {
        for (content in listOf(ContentSize(360f, 640f), ContentSize(891f, 411f))) {
            val controls = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("psx")).controls
            val right = controls.getValue(TouchControl.RightStick).bounds
            val left = controls.getValue(TouchControl.LeftStick).bounds
            val dpad = controls.getValue(TouchControl.Dpad).bounds
            val faces = listOf(TouchControl.A, TouchControl.B, TouchControl.X, TouchControl.Y)

            for (face in faces) {
                assertTrue("$content $face", right.bottom <= controls.getValue(face).bounds.top)
            }
            assertTrue("$content", left.right <= right.left)
            assertEquals(
                "$content right stick as small as the D-pad above the left stick",
                dpad.width,
                right.width,
                DELTA,
            )
        }
    }

    @Test
    fun `a finger on a stick presses no button`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("psx"))

        for (stick in listOf(TouchControl.LeftStick, TouchControl.RightStick)) {
            val centre = placement.controls.getValue(stick).center
            assertEquals(stick.name, emptySet<PadButton>(), pressedButtons(placement, listOf(centre)))
        }
    }

    @Test
    fun `a default analog layout keeps the D-pad at its smaller size through the codec`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("n64"))
        val layout = customLayoutOf(placement, AREA)
        val applied = layout.applyTo(placement, AREA)

        val before = placement.controls.getValue(TouchControl.Dpad) as Circle
        val after = applied.controls.getValue(TouchControl.Dpad) as Circle
        assertEquals(before.radius, after.radius, DELTA)
        assertEquals(layout, decodeCustomLayout(layout.encode(), pad("n64")))
    }

    @Test
    fun `a nintendo 64 layout survives the codec and a finger on Z presses L2`() {
        val placement = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("n64"))
        val layout = customLayoutOf(placement, AREA)
        val z = placement.controls.getValue(TouchControl.L2).center

        assertEquals(layout, decodeCustomLayout(layout.encode(), pad("n64")))
        assertEquals(setOf(PadButton.L2), pressedButtons(placement, listOf(z)))
    }

    @Test
    fun `the nintendo 64 face buttons sit where the A and B of a two button pad sit`() {
        for (content in SMALL_SCREENS) {
            val n64 = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("n64")).controls
            val gb = splitScreen(content, NO_INSETS, TouchLayout(10f / 9f), pad("gb")).controls
            val n64A = n64.getValue(TouchControl.B).center
            val n64B = n64.getValue(TouchControl.Y).center
            val gbA = gb.getValue(TouchControl.A).center
            val gbB = gb.getValue(TouchControl.B).center

            assertEquals(
                "$content A at the right edge",
                gb.getValue(TouchControl.A).bounds.right,
                n64.getValue(TouchControl.B).bounds.right,
                DELTA,
            )
            val gbSize = gb.getValue(TouchControl.A).bounds.width
            val n64Size = n64.getValue(TouchControl.B).bounds.width
            assertEquals("$content B to the left of A", (gbA.x - gbB.x) / gbSize, (n64A.x - n64B.x) / n64Size, DELTA)
            assertEquals("$content B below A", (gbB.y - gbA.y) / gbSize, (n64B.y - n64A.y) / n64Size, DELTA)
        }
    }

    @Test
    fun `the nintendo 64 landscape picture is not narrowed for a face button row`() {
        val content = ContentSize(800f, 360f)
        val n64 = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("n64"))
        val nes = splitScreen(content, NO_INSETS, TouchLayout(4f / 3f), pad("nes"))

        assertEquals(nes.picture, n64.picture)
    }

    @Test
    fun `the Mega Drive face buttons stay in a row level with the D-pad`() {
        val controls = splitScreen(ContentSize(360f, 640f), NO_INSETS, TouchLayout(4f / 3f), pad("md")).controls
        val y = controls.getValue(TouchControl.Y).center
        val b = controls.getValue(TouchControl.B).center
        val a = controls.getValue(TouchControl.A).center

        assertEquals(y.y, b.y, DELTA)
        assertEquals(b.y, a.y, DELTA)
        assertEquals(b.x - y.x, a.x - b.x, DELTA)
        assertTrue(y.x < b.x)
    }
}

private val AREA = Rect(0f, 0f, 360f, 640f)
