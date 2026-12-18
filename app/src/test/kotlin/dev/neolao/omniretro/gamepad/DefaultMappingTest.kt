package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val A = 96
private const val B = 97
private const val X = 99
private const val Y = 100
private const val L1 = 102
private const val R1 = 103
private const val L2 = 104
private const val R2 = 105
private const val START = 108
private const val SELECT = 109
private const val BACK = 4

private fun game(button: PadButton) = Role.Game(button)

private fun mapping(
    system: String,
    ff: Int? = R2,
    rewind: Int? = L2,
    ds: Int? = null,
    rewindEnabled: Boolean = false,
    rewinds: Boolean = true,
    isDs: Boolean = false,
) = defaultMapping(system, ff, rewind, ds, rewindEnabled, rewinds, isDs)

class DefaultMappingTest {
    @Test
    fun `a Game Boy Advance pad keeps its buttons, Back pauses and fast forward is the legacy right trigger`() {
        val expected =
            mapOf(
                game(PadButton.A) to A,
                game(PadButton.B) to B,
                game(PadButton.L) to L1,
                game(PadButton.R) to R1,
                game(PadButton.Start) to START,
                game(PadButton.Select) to SELECT,
                Role.Pause to BACK,
                Role.FastForward to R2,
                Role.Rewind to null,
            )
        assertEquals(expected, mapping("gba").inputs)
    }

    @Test
    fun `a Mega Drive pad has Y, B, A and Start`() {
        val expected =
            mapOf(
                game(PadButton.Y) to Y,
                game(PadButton.B) to B,
                game(PadButton.A) to A,
                game(PadButton.Start) to START,
                Role.Pause to BACK,
                Role.FastForward to R2,
                Role.Rewind to null,
            )
        assertEquals(expected, mapping("md").inputs)
    }

    @Test
    fun `a Super Nintendo pad has its eight buttons`() {
        val buttons =
            mapping("snes")
                .inputs.keys
                .filterIsInstance<Role.Game>()
                .map { it.button }
        assertEquals(
            setOf(
                PadButton.A,
                PadButton.B,
                PadButton.X,
                PadButton.Y,
                PadButton.L,
                PadButton.R,
                PadButton.Start,
                PadButton.Select,
            ),
            buttons.toSet(),
        )
        assertEquals(8, buttons.size)
    }

    @Test
    fun `an Atari 2600 drops a shortcut on the left trigger it uses as a game input`() {
        val result = mapping("atari2600", ff = L2, rewind = L2, rewindEnabled = true)
        assertEquals(L2, result.inputs[game(PadButton.L2)])
        assertEquals(null, result.inputs[Role.FastForward])
        assertEquals(null, result.inputs[Role.Rewind])
    }

    @Test
    fun `a WonderSwan mapping holds both pads buttons and drops fast forward and rewind on the triggers it uses`() {
        val result = mapping("ws", ff = R2, rewind = L2, rewindEnabled = true)
        val expected =
            listOf(
                PadButton.R2,
                PadButton.R,
                PadButton.L2,
                PadButton.L,
                PadButton.A,
                PadButton.B,
                PadButton.Start,
                PadButton.Y,
                PadButton.X,
            )
        assertEquals(expected, gameButtonsOf("ws"))
        assertEquals(expected, gameButtonsOf("wsc"))
        assertEquals(R2, result.inputs[game(PadButton.R2)])
        assertEquals(L2, result.inputs[game(PadButton.L2)])
        assertEquals(Y, result.inputs[game(PadButton.Y)])
        assertEquals(X, result.inputs[game(PadButton.X)])
        assertEquals(null, result.inputs[Role.FastForward])
        assertEquals(null, result.inputs[Role.Rewind])
    }

    @Test
    fun `rewind on takes the button it shares with fast forward`() {
        val result = mapping("gba", ff = R2, rewind = R2, rewindEnabled = true)
        assertEquals(R2, result.inputs[Role.Rewind])
        assertEquals(null, result.inputs[Role.FastForward])
    }

    @Test
    fun `rewind off leaves no input to rewind and keeps fast forward`() {
        val result = mapping("gba", ff = R2, rewind = R2, rewindEnabled = false)
        assertEquals(null, result.inputs[Role.Rewind])
        assertEquals(R2, result.inputs[Role.FastForward])
    }

    @Test
    fun `rewind on with another button keeps both`() {
        val result = mapping("gba", ff = R2, rewind = L2, rewindEnabled = true)
        assertEquals(L2, result.inputs[Role.Rewind])
        assertEquals(R2, result.inputs[Role.FastForward])
    }

    @Test
    fun `a console that does not rewind has no rewind role`() {
        val result = mapping("nds", rewinds = false, rewindEnabled = true, isDs = true)
        assertEquals(false, Role.Rewind in result.inputs)
    }

    @Test
    fun `a Nintendo DS screen switch on the fast forward button is none`() {
        val result = mapping("nds", ff = L2, ds = L2, rewinds = false, isDs = true)
        assertEquals(L2, result.inputs[Role.FastForward])
        assertEquals(null, result.inputs[Role.DsScreen])
    }

    @Test
    fun `a Nintendo DS screen switch on another button keeps it`() {
        val result = mapping("nds", ff = R2, ds = L2, rewinds = false, isDs = true)
        assertEquals(L2, result.inputs[Role.DsScreen])
    }

    @Test
    fun `another console has no screen switch`() {
        assertEquals(false, Role.DsScreen in mapping("gba", ds = L2).inputs)
    }

    @Test
    fun `directions are never mapped`() {
        val roles = mapping("snes").inputs.keys
        assertEquals(false, roles.any { it is Role.Game && it.button == PadButton.Up })
    }

    @Test
    fun `a PlayStation pad maps L2 and R2 as game buttons`() {
        val buttons =
            mapping("psx")
                .inputs.keys
                .filterIsInstance<Role.Game>()
                .map { it.button }

        assertTrue(PadButton.L2 in buttons)
        assertTrue(PadButton.R2 in buttons)
    }

    @Test
    fun `the pause chord is Select with Start whatever the console`() {
        assertEquals(SELECT to START, mapping("gba").pauseChord)
        assertEquals(SELECT to START, mapping("nes").pauseChord)
    }
}
