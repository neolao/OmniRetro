package dev.neolao.omniretro.gamepad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PAD = "Xbox Controller"

private fun key(
    keyCode: Int,
    down: Boolean = true,
    repeat: Boolean = false,
    padName: String? = PAD,
    gamepad: Boolean = true,
) = CaptureKey(gamepad, padName, keyCode, down, repeat)

class PadCaptureTest {
    @Test
    fun `accepts a fresh A from the edited pad and consumes it`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(96))
        assertEquals(CaptureOutcome(consumed = true, input = 96), outcome)
    }

    @Test
    fun `recognises the edited pad despite spaces around its name`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(97, padName = "  Xbox Controller "))
        assertEquals(97, outcome.input)
    }

    @Test
    fun `accepts Back as an input`() {
        assertEquals(4, PadCapture(PAD, emptySet()).handle(key(4)).input)
    }

    @Test
    fun `ignores a repeat but still consumes it`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(96, repeat = true))
        assertEquals(CaptureOutcome(consumed = true, input = null), outcome)
    }

    @Test
    fun `ignores a key held when the dialog opened until it is released and pressed again`() {
        val capture = PadCapture(PAD, setOf(96))
        assertNull(capture.handle(key(96)).input)
        assertNull(capture.handle(key(96, down = false)).input)
        assertEquals(96, capture.handle(key(96)).input)
    }

    @Test
    fun `leaves another pad's keys alone`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(96, padName = "8BitDo"))
        assertEquals(CaptureOutcome(consumed = false, input = null), outcome)
    }

    @Test
    fun `leaves a key from a source that is no gamepad alone`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(96, gamepad = false))
        assertEquals(CaptureOutcome(consumed = false, input = null), outcome)
    }

    @Test
    fun `leaves a key from a device without a name alone`() {
        assertFalse(PadCapture(PAD, emptySet()).handle(key(96, padName = null)).consumed)
        assertFalse(PadCapture(PAD, emptySet()).handle(key(96, padName = "  ")).consumed)
    }

    @Test
    fun `consumes the D-pad directions without assigning them`() {
        val capture = PadCapture(PAD, emptySet())
        for (direction in 19..22) {
            assertEquals(CaptureOutcome(consumed = true, input = null), capture.handle(key(direction)))
        }
    }

    @Test
    fun `consumes a key release without assigning it`() {
        val outcome = PadCapture(PAD, emptySet()).handle(key(96, down = false))
        assertEquals(CaptureOutcome(consumed = true, input = null), outcome)
    }

    @Test
    fun `accepts a pulled analog trigger as its key`() {
        val edge = AnalogTriggers().edges(1, 0.9f, 0f).single()
        val outcome = PadCapture(PAD, emptySet()).handle(key(edge.keyCode, down = edge.pressed))
        assertEquals(104, outcome.input)
    }

    @Test
    fun `an analog trigger release assigns nothing`() {
        val triggers = AnalogTriggers()
        triggers.edges(1, 0.9f, 0f)
        val edge = triggers.edges(1, 0f, 0f).single()
        assertTrue(!edge.pressed)
        assertNull(PadCapture(PAD, emptySet()).handle(key(edge.keyCode, down = edge.pressed)).input)
    }
}
