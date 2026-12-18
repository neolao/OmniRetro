package dev.neolao.omniretro.settings

import dev.neolao.omniretro.gamepad.Assignment
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Role
import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private val A = Role.Game(PadButton.A)
private val B = Role.Game(PadButton.B)

private val DEFAULT =
    PadMapping(linkedMapOf(A to 96, B to 97, Role.Pause to 4, Role.FastForward to 105, Role.Rewind to null))

class PadMappingsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val file by lazy { SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() } }

    @Test
    fun `a pad never edited has the default mapping and is not listed`() {
        val mappings = PadMappings(file)
        assertEquals(DEFAULT, mappings.mapping("gba", "Pad", DEFAULT))
        assertEquals(emptyList<String>(), mappings.padNames("gba", DEFAULT))
    }

    @Test
    fun `an assignment is stored and read back`() {
        val mappings = PadMappings(file)
        val result = mappings.assign("gba", "Pad", DEFAULT, A, 110)
        assertEquals(Assignment.Done(PadMapping(DEFAULT.inputs + (A to 110))), result)
        assertEquals(110, PadMappings(file).mapping("gba", "Pad", DEFAULT).inputs[A])
        assertEquals(listOf("Pad"), mappings.padNames("gba", DEFAULT))
    }

    @Test
    fun `the first edit keeps the whole table so a later default never moves a button`() {
        PadMappings(file).assign("gba", "Pad", DEFAULT, A, 110)
        val laterDefault = PadMapping(DEFAULT.inputs + (Role.FastForward to 104))
        assertEquals(105, PadMappings(file).mapping("gba", "Pad", laterDefault).inputs[Role.FastForward])
    }

    @Test
    fun `a taken input changes nothing and names its role`() {
        val mappings = PadMappings(file)
        assertEquals(Assignment.Taken(B), mappings.assign("gba", "Pad", DEFAULT, A, 97))
        assertEquals(emptyList<String>(), mappings.padNames("gba", DEFAULT))
    }

    @Test
    fun `swap and clear are stored`() {
        val mappings = PadMappings(file)
        mappings.swap("gba", "Pad", DEFAULT, A, 97)
        mappings.clear("gba", "Pad", DEFAULT, Role.FastForward)
        val stored = mappings.mapping("gba", "Pad", DEFAULT)
        assertEquals(97, stored.inputs[A])
        assertEquals(96, stored.inputs[B])
        assertNull(stored.inputs[Role.FastForward])
    }

    @Test
    fun `pads and consoles are independent and names are trimmed`() {
        val mappings = PadMappings(file)
        mappings.assign("gba", " Pad ", DEFAULT, A, 110)
        assertEquals(110, mappings.mapping("gba", "Pad", DEFAULT).inputs[A])
        assertEquals(96, mappings.mapping("gba", "Other", DEFAULT).inputs[A])
        assertEquals(96, mappings.mapping("snes", "Pad", DEFAULT).inputs[A])
    }

    @Test
    fun `reset forgets only that pad`() {
        val mappings = PadMappings(file)
        mappings.assign("gba", "One", DEFAULT, A, 110)
        mappings.assign("gba", "Two", DEFAULT, A, 111)
        mappings.reset("gba", "One", DEFAULT)
        assertEquals(listOf("Two"), mappings.padNames("gba", DEFAULT))
        assertEquals(96, mappings.mapping("gba", "One", DEFAULT).inputs[A])
    }

    @Test
    fun `an unreadable stored value reads as the default`() {
        file.set("gamepad_mapping_v1_gba", "###")
        assertEquals(DEFAULT, PadMappings(file).mapping("gba", "Pad", DEFAULT))
    }

    @Test
    fun `the legacy shortcut settings are left alone`() {
        file.set("fast_forward_button", "l2")
        PadMappings(file).assign("gba", "Pad", DEFAULT, A, 110)
        assertEquals("l2", file.get("fast_forward_button"))
        assertNull(file.get("rewind_button"))
    }

    @Test
    fun `a pause chord is stored per pad and read back, the roles untouched`() {
        val mappings = PadMappings(file)
        val chorded = PadMapping(DEFAULT.inputs, 109 to 108)
        mappings.setPauseChord("gba", "Pad", chorded, 103 to 102)
        assertEquals(103 to 102, PadMappings(file).mapping("gba", "Pad", chorded).pauseChord)
        assertEquals(DEFAULT.inputs, PadMappings(file).mapping("gba", "Pad", chorded).inputs)
        assertEquals(109 to 108, PadMappings(file).mapping("gba", "Other", chorded).pauseChord)
    }

    @Test
    fun `a chord on the key of a shortcut clears that shortcut and keeps the other roles`() {
        val mappings = PadMappings(file)
        val onStart = PadMapping(DEFAULT.inputs + (Role.Rewind to 108) + (A to 120), 103 to 102)
        mappings.assign("gba", "Pad", onStart, A, 121)
        mappings.setPauseChord("gba", "Pad", onStart, 109 to 108)
        val stored = PadMappings(file).mapping("gba", "Pad", onStart)
        assertEquals(109 to 108, stored.pauseChord)
        assertEquals(DEFAULT.inputs + (A to 121) + (Role.Rewind to null), stored.inputs)
    }
}
