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
        assertEquals(true, canSwap(BASE, A, B))
        assertEquals(true, canSwap(BASE, Role.FastForward, Role.Pause))
    }

    @Test
    fun `a swap is possible when the holder may be none`() {
        assertEquals(true, canSwap(BASE, Role.Rewind, Role.FastForward))
    }

    @Test
    fun `a swap is impossible when the role has no input and the holder needs one`() {
        assertEquals(false, canSwap(BASE, Role.Rewind, A))
        assertEquals(false, canSwap(BASE, Role.Rewind, Role.Pause))
    }
}
