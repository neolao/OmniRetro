package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Test

private val A = Role.Game(PadButton.A)
private val B = Role.Game(PadButton.B)

/** A on 96, B on 97, Pause on 4, fast forward on 105, rewind none. */
private val BASE =
    PadMapping(
        linkedMapOf(A to 96, B to 97, Role.Pause to 4, Role.FastForward to 105, Role.Rewind to null),
    )

class PadMappingTest {
    @Test
    fun `assigns a free input`() {
        val result = assign(BASE, A, 110)
        assertEquals(Assignment.Done(PadMapping(BASE.inputs + (A to 110))), result)
    }

    @Test
    fun `names the role that holds a taken input and changes nothing`() {
        assertEquals(Assignment.Taken(B), assign(BASE, A, 97))
    }

    @Test
    fun `assigning the input a role already has is done and unchanged`() {
        assertEquals(Assignment.Done(BASE), assign(BASE, A, 96))
    }

    @Test
    fun `a shortcut can take a free input from none`() {
        val result = assign(BASE, Role.Rewind, 104) as Assignment.Done
        assertEquals(104, result.mapping.inputs[Role.Rewind])
    }

    @Test
    fun `swap exchanges the inputs of two roles`() {
        val result = swap(BASE, A, 97)
        assertEquals(97, result.inputs[A])
        assertEquals(96, result.inputs[B])
    }

    @Test
    fun `swap with Pause gives Pause the former input`() {
        val result = swap(BASE, A, 4)
        assertEquals(4, result.inputs[A])
        assertEquals(96, result.inputs[Role.Pause])
    }

    @Test
    fun `swap from a shortcut with no input leaves a game button unchanged`() {
        assertEquals(BASE, swap(BASE, Role.Rewind, 96))
    }

    @Test
    fun `swap from a shortcut with no input frees another shortcut`() {
        val result = swap(BASE, Role.Rewind, 105)
        assertEquals(105, result.inputs[Role.Rewind])
        assertEquals(null, result.inputs[Role.FastForward])
    }

    @Test
    fun `clear leaves a shortcut without input`() {
        assertEquals(null, clear(BASE, Role.FastForward).inputs[Role.FastForward])
    }

    @Test
    fun `clear refuses Pause and a game button`() {
        assertEquals(BASE, clear(BASE, Role.Pause))
        assertEquals(BASE, clear(BASE, A))
    }

    @Test
    fun `routes each input to its role`() {
        assertEquals(Route.Game(PadButton.A), routeOf(BASE, 96))
        assertEquals(Route.Pause, routeOf(BASE, 4))
        assertEquals(Route.FastForward, routeOf(BASE, 105))
    }

    @Test
    fun `routes an input nobody uses to unmapped`() {
        assertEquals(Route.Unmapped, routeOf(BASE, 110))
    }

    @Test
    fun `a swap is possible when the role being set has an input`() {
        assertEquals(SwapCheck.Possible, canSwap(BASE, A, 97))
        assertEquals(SwapCheck.Possible, canSwap(BASE, Role.FastForward, 4))
    }

    @Test
    fun `a swap is possible when the holder may be none`() {
        assertEquals(SwapCheck.Possible, canSwap(BASE, Role.Rewind, 105))
    }

    @Test
    fun `a swap is impossible when the role has no input and the holder needs one`() {
        assertEquals(SwapCheck.NeedsInput, canSwap(BASE, Role.Rewind, 96))
        assertEquals(SwapCheck.NeedsInput, canSwap(BASE, Role.Rewind, 4))
    }

    @Test
    fun `assign, swap and clear keep the pause chord`() {
        val chorded = PadMapping(BASE.inputs, 102 to 103)
        assertEquals(102 to 103, (assign(chorded, A, 110) as Assignment.Done).mapping.pauseChord)
        assertEquals(102 to 103, swap(chorded, A, 97).pauseChord)
        assertEquals(102 to 103, clear(chorded, Role.Rewind).pauseChord)
    }

    @Test
    fun `refuses a shortcut on a key of the pause chord`() {
        val chorded = PadMapping(BASE.inputs, 109 to 108)
        assertEquals(Assignment.InChord, assign(chorded, Role.FastForward, 108))
        assertEquals(Assignment.InChord, assign(chorded, Role.Rewind, 109))
    }

    @Test
    fun `lets Pause take a key of the pause chord`() {
        val chorded = PadMapping(BASE.inputs, 109 to 108)
        val result = assign(chorded, Role.Pause, 109) as Assignment.Done
        assertEquals(109, result.mapping.inputs[Role.Pause])
        assertEquals(SwapCheck.Possible, canSwap(chorded, Role.Pause, 108))
    }

    @Test
    fun `lets a game button take a key of the pause chord`() {
        val chorded = PadMapping(BASE.inputs, 109 to 108)
        val result = assign(chorded, A, 109) as Assignment.Done
        assertEquals(109, result.mapping.inputs[A])
    }

    @Test
    fun `a swap is refused when it puts a shortcut on a chord key`() {
        val chorded = PadMapping(BASE.inputs + (A to 109), 109 to 108)
        assertEquals(SwapCheck.InChord, canSwap(chorded, Role.FastForward, 109))
        assertEquals(chorded, swap(chorded, Role.FastForward, 109))
    }

    @Test
    fun `a swap is refused when the holder shortcut would take a chord key`() {
        val chorded = PadMapping(BASE.inputs + (A to 109), 109 to 108)
        assertEquals(SwapCheck.InChord, canSwap(chorded, A, 105))
        assertEquals(chorded, swap(chorded, A, 105))
    }

    @Test
    fun `chord keys are the same pair in either order`() {
        assertEquals(109 to 108, chordOf(108, 109))
        assertEquals(109 to 108, chordOf(109, 108))
    }

    @Test
    fun `a chord clears the shortcuts on its keys and keeps every other role`() {
        val start = PadMapping(BASE.inputs + (Role.Rewind to 108) + (Role.FastForward to 109))
        val chorded = start.withChord(109 to 108)
        assertEquals(109 to 108, chorded.pauseChord)
        assertEquals(BASE.inputs + (Role.Rewind to null) + (Role.FastForward to null), chorded.inputs)
    }

    @Test
    fun `a chord leaves Pause on one of its keys and the game buttons alone`() {
        val start = PadMapping(BASE.inputs + (Role.Pause to 109) + (A to 108))
        assertEquals(start.inputs, start.withChord(109 to 108).inputs)
    }

    @Test
    fun `a swap with no holder on a free input is possible`() {
        assertEquals(SwapCheck.Possible, canSwap(BASE, A, 110))
    }
}
