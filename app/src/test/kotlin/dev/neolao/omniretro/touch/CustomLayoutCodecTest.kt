package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun uniform(spot: ControlSpot): CustomLayout = CustomLayout(TouchControl.defaults.associateWith { spot })

private const val VALID =
    "v1;Dpad:0.5:0.25:1.5;A:0.5:0.25:1.5;B:0.5:0.25:1.5;L:0.5:0.25:1.5;" +
        "R:0.5:0.25:1.5;Start:0.5:0.25:1.5;Select:0.5:0.25:1.5"

class CustomLayoutCodecTest {
    @Test
    fun `a layout is written with its version and one entry per control`() {
        assertEquals(VALID.replaceFirst("v1", "v2"), uniform(ControlSpot(0.5f, 0.25f, 1.5f)).encode())
    }

    @Test
    fun `a written layout is read back unchanged`() {
        val layout = uniform(ControlSpot(0.1234567f, 0.9f, 0.5f))
        val varied = CustomLayout(layout.spots + (TouchControl.B to ControlSpot(1f, 0f, 2f)))

        assertEquals(varied, decodeCustomLayout(varied.encode()))
    }

    @Test
    fun `no text decodes to no layout`() {
        assertNull(decodeCustomLayout(null))
        assertNull(decodeCustomLayout(""))
    }

    @Test
    fun `garbage decodes to no layout`() {
        assertNull(decodeCustomLayout("garbage"))
        assertNull(decodeCustomLayout("v1;nonsense"))
        assertNull(decodeCustomLayout("v1;Dpad:a:b:c;A:0.5:0.5:1"))
    }

    @Test
    fun `an unknown version decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("v1", "v3")))
    }

    @Test
    fun `a missing control decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.substringBeforeLast(";Select")))
        assertNull(decodeCustomLayout(VALID.replace("Select:", "Start:")))
    }

    @Test
    fun `a repeated control decodes to no layout`() {
        assertNull(decodeCustomLayout("$VALID;A:0.5:0.25:1.5"))
    }

    @Test
    fun `an unknown control decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replace("Select:", "Turbo:")))
    }

    @Test
    fun `a size factor out of range decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("1.5", "2.5")))
        assertNull(decodeCustomLayout(VALID.replaceFirst("1.5", "0.3")))
    }

    @Test
    fun `a position out of the area decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.5", "1.5")))
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.25", "-0.1")))
    }

    @Test
    fun `a value that is not a number decodes to no layout`() {
        assertNull(decodeCustomLayout(VALID.replaceFirst("0.5", "NaN")))
    }
}
