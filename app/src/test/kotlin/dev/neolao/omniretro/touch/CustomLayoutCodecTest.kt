package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

private fun uniform(spot: ControlSpot): CustomLayout = CustomLayout(GBA_PAD.associateWith { spot })

private const val VALID =
    "v1;Dpad:0.5:0.25:1.5;A:0.5:0.25:1.5;B:0.5:0.25:1.5;L:0.5:0.25:1.5;" +
        "R:0.5:0.25:1.5;Start:0.5:0.25:1.5;Select:0.5:0.25:1.5"

class CustomLayoutCodecTest {
    @Test
    fun `a layout is written with its version and one entry per control`() {
        assertEquals(VALID.replaceFirst("v1", "v2"), uniform(ControlSpot(0.5f, 0.25f, 1.5f)).encode())
    }

    @Test
    fun `a layout stored before L2 existed is still read`() {
        assertEquals(uniform(ControlSpot(0.5f, 0.25f, 1.5f)), decodeCustomLayout(VALID, GBA_PAD))
    }

    @Test
    fun `a combination with an unknown button name is refused`() {
        val v2 = VALID.replaceFirst("v1", "v2")
        assertNotNull(decodeCustomLayout("$v2;combo:1:A,L:0.5:0.25:1", GBA_PAD))
        assertNull(decodeCustomLayout("$v2;combo:1:A,L3:0.5:0.25:1", GBA_PAD))
    }

    @Test
    fun `a written layout is read back unchanged`() {
        val layout = uniform(ControlSpot(0.1234567f, 0.9f, 0.5f))
        val varied = CustomLayout(layout.spots + (TouchControl.B to ControlSpot(1f, 0f, 2f)))

        assertEquals(varied, decodeCustomLayout(varied.encode(), GBA_PAD))
    }

    @Test
    fun `no text decodes to no layout`() {
        assertNull(decodeCustomLayout(null, GBA_PAD))
        assertNull(decodeCustomLayout("", GBA_PAD))
    }

    @Test
    fun `garbage decodes to no layout`() {
        assertNull(decodeCustomLayout("garbage", GBA_PAD))
        assertNull(decodeCustomLayout("v1;nonsense", GBA_PAD))
        assertNull(decodeCustomLayout("v1;Dpad:a:b:c;A:0.5:0.5:1", GBA_PAD))
    }

    @Test
    fun `an unknown version decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("v1", "v3"), GBA_PAD))
    }

    @Test
    fun `a missing control decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.substringBeforeLast(";Select"), GBA_PAD))
        assertNull(decodeCustomLayout(VALID.replace("Select:", "Start:"), GBA_PAD))
    }

    @Test
    fun `a repeated control decodes to no layout`() {
        assertNull(decodeCustomLayout("$VALID;A:0.5:0.25:1.5", GBA_PAD))
    }

    @Test
    fun `an unknown control decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replace("Select:", "Turbo:"), GBA_PAD))
    }

    @Test
    fun `a size factor out of range decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("1.5", "2.5"), GBA_PAD))
        assertNull(decodeCustomLayout(VALID.replaceFirst("1.5", "0.2"), GBA_PAD))
    }

    @Test
    fun `a position out of the area decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.5", "1.5"), GBA_PAD))
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.25", "-0.1"), GBA_PAD))
    }

    @Test
    fun `a value that is not a number decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.5", "NaN"), GBA_PAD))
    }

    @Test
    fun `a nintendo 64 layout stored before the sticks decodes to no layout while a GBA one still decodes`() {
        val old =
            "v2;Dpad:0.2:0.8:1;Cpad:0.8:0.3:1;Y:0.9:0.7:1;B:0.8:0.8:1;L2:0.1:0.1:1;L:0.1:0.2:1;R:0.9:0.2:1;Start:0.5:0.9:1"
        val n64 = padOf("n64")!!

        assertNull(decodeCustomLayout(old, n64))
        assertNotNull(decodeCustomLayout(old.replace("Dpad:0.2:0.8:1;", "Dpad:0.2:0.8:1;LeftStick:0.1:0.9:1;"), n64))
        assertNotNull(decodeCustomLayout(VALID, GBA_PAD))
    }
}
