package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val PAD = "Xbox Controller"
private const val SELECT = 109
private const val START = 108
private const val BACK = 4
private const val FAST = 105

private val MAPPING =
    PadMapping(
        linkedMapOf(Role.Game(PadButton.A) to 96, Role.Pause to BACK, Role.FastForward to FAST),
    )

private fun capture(held: Set<Int> = emptySet()) = ChordCapture(PAD, held, MAPPING)

private fun ChordCapture.press(
    keyCode: Int,
    repeat: Boolean = false,
    padName: String? = PAD,
) = handle(CaptureKey(true, padName, keyCode, true, repeat))

private fun ChordCapture.release(keyCode: Int) = handle(CaptureKey(true, PAD, keyCode, false, false))

class ChordCaptureTest {
    @Test
    fun `accepts two distinct buttons held at once`() {
        val capture = capture()
        capture.press(START)
        capture.press(SELECT)
        assertEquals(ChordCaptureResult.Accepted(SELECT to START), capture.result)
    }

    @Test
    fun `shows the buttons held so far`() {
        val capture = capture()
        capture.press(START)
        assertEquals(listOf(START), capture.held)
        assertNull(capture.result)
    }

    @Test
    fun `rejects a single button released`() {
        val capture = capture()
        capture.press(START)
        capture.release(START)
        assertEquals(ChordCaptureResult.Rejected(ChordRejection.SingleButton), capture.result)
    }

    @Test
    fun `rejects the same button pressed twice`() {
        val capture = capture()
        capture.press(START)
        capture.press(START)
        assertEquals(ChordCaptureResult.Rejected(ChordRejection.SameButton), capture.result)
    }

    @Test
    fun `rejects a button bound to a shortcut and names its role`() {
        val capture = capture()
        capture.press(FAST)
        assertEquals(ChordCaptureResult.Rejected(ChordRejection.Used(Role.FastForward)), capture.result)
    }

    @Test
    fun `accepts the Pause button as part of the combination`() {
        val capture = capture()
        capture.press(BACK)
        capture.press(START)
        assertEquals(ChordCaptureResult.Accepted(chordOf(BACK, START)), capture.result)
    }

    @Test
    fun `accepts a button that is a game button`() {
        val capture = capture()
        capture.press(96)
        capture.press(START)
        assertEquals(ChordCaptureResult.Accepted(START to 96), capture.result)
    }

    @Test
    fun `starts again with a fresh press after a rejection`() {
        val capture = capture()
        capture.press(START)
        capture.release(START)
        capture.press(START)
        capture.press(SELECT)
        assertEquals(ChordCaptureResult.Accepted(SELECT to START), capture.result)
    }

    @Test
    fun `ignores a repeat and a button held before the dialog opened`() {
        val capture = capture(held = setOf(SELECT))
        capture.press(SELECT)
        capture.press(START)
        capture.press(START, repeat = true)
        assertEquals(listOf(START), capture.held)
        assertNull(capture.result)
    }

    @Test
    fun `leaves the keys of another pad alone`() {
        val capture = capture()
        val outcome = capture.press(START, padName = "Other")
        assertEquals(false, outcome)
        assertEquals(emptyList<Int>(), capture.held)
    }

    @Test
    fun `lets the keys through once a combination is accepted so the dialog can be navigated`() {
        val capture = capture()
        capture.press(START)
        capture.press(SELECT)
        assertEquals(false, capture.release(START))
        assertEquals(ChordCaptureResult.Accepted(SELECT to START), capture.result)
    }

    @Test
    fun `stores the same chord whichever button goes down first`() {
        val first = capture()
        first.press(START)
        first.press(SELECT)
        val second = capture()
        second.press(SELECT)
        second.press(START)
        assertEquals(second.result, first.result)
    }

    @Test
    fun `ignores directions`() {
        val capture = capture()
        assertEquals(true, capture.handle(CaptureKey(true, PAD, 19, true, false)))
        assertEquals(emptyList<Int>(), capture.held)
        assertNull(capture.result)
    }

    @Test
    fun `lets a key of another source through`() {
        val capture = capture()
        assertEquals(false, capture.handle(CaptureKey(false, PAD, START, true, false)))
        assertEquals(emptyList<Int>(), capture.held)
    }

    @Test
    fun `accepts a button held at open, released, then pressed with another`() {
        val capture = capture(held = setOf(START))
        capture.press(START)
        capture.release(START)
        capture.press(START)
        capture.press(SELECT)
        assertEquals(ChordCaptureResult.Accepted(SELECT to START), capture.result)
    }
}
