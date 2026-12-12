package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Test

private val A = Role.Game(PadButton.A)
private val B = Role.Game(PadButton.B)

private val DEFAULT =
    PadMapping(linkedMapOf(A to 96, B to 97, Role.Pause to 4, Role.FastForward to 105, Role.Rewind to null))

private const val HEAD = "pad-mappings-v1\n"

class PadMappingCodecTest {
    @Test
    fun `a table round-trips`() {
        val edited =
            PadMapping(
                linkedMapOf(
                    A to 97,
                    B to 96,
                    Role.Pause to 110,
                    Role.FastForward to null,
                    Role.Rewind to 105,
                ),
            )
        val back = decodeMappings(encodeMappings(mapOf("Pad" to edited)), DEFAULT)
        assertEquals(mapOf("Pad" to edited), back)
    }

    @Test
    fun `a WonderSwan table with the R2 role is written with its button name and read back`() {
        val wonderSwan = PadMapping(linkedMapOf(Role.Game(PadButton.R2) to 105, Role.Game(PadButton.A) to 96))
        val text = encodeMappings(mapOf("Pad" to wonderSwan))

        assertEquals(HEAD + "Pad\tR2=105\tA=96", text)
        assertEquals(mapOf("Pad" to wonderSwan), decodeMappings(text, wonderSwan))
    }

    @Test
    fun `pad names with separators, equals signs and newlines round-trip`() {
        val names = listOf("A\tB", "x=y", "line\nbreak", "100% 8BitDo & co", "")
        val tables = names.associateWith { DEFAULT }
        assertEquals(tables, decodeMappings(encodeMappings(tables), DEFAULT))
    }

    @Test
    fun `no text and another version read as empty`() {
        assertEquals(emptyMap<String, PadMapping>(), decodeMappings(null, DEFAULT))
        assertEquals(emptyMap<String, PadMapping>(), decodeMappings("", DEFAULT))
        assertEquals(emptyMap<String, PadMapping>(), decodeMappings("pad-mappings-v9\nP\tA=96", DEFAULT))
        assertEquals(emptyMap<String, PadMapping>(), decodeMappings("garbage", DEFAULT))
    }

    @Test
    fun `two roles on one input keep the first and give the other its default`() {
        val text = HEAD + "P\tA=110\tB=110\tPause=4\tFastForward=105\tRewind=none"
        val table = decodeMappings(text, DEFAULT)["P"]!!
        assertEquals(110, table.inputs[A])
        assertEquals(97, table.inputs[B])
    }

    @Test
    fun `a default that still clashes after the repair gives the whole default`() {
        val text = HEAD + "P\tA=97\tB=garbage\tPause=4\tFastForward=105\tRewind=none"
        assertEquals(DEFAULT, decodeMappings(text, DEFAULT)["P"])
    }

    @Test
    fun `Pause with no input falls back to Back`() {
        val text = HEAD + "P\tA=96\tB=97\tPause=none\tFastForward=105\tRewind=none"
        assertEquals(4, decodeMappings(text, DEFAULT)["P"]!!.inputs[Role.Pause])
    }

    @Test
    fun `a missing game button falls back to its default and an unknown role is ignored`() {
        val text = HEAD + "P\tA=110\tZ=111\tPause=4\tFastForward=none\tRewind=none"
        val table = decodeMappings(text, DEFAULT)["P"]!!
        assertEquals(110, table.inputs[A])
        assertEquals(97, table.inputs[B])
        assertEquals(null, table.inputs[Role.FastForward])
        assertEquals(DEFAULT.inputs.keys, table.inputs.keys)
    }

    @Test
    fun `a game button with no input falls back to its default`() {
        val text = HEAD + "P\tA=none\tB=97\tPause=4\tFastForward=105\tRewind=none"
        assertEquals(96, decodeMappings(text, DEFAULT)["P"]!!.inputs[A])
    }
}
