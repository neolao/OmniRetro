package dev.neolao.omniretro.game

import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Role
import dev.neolao.omniretro.gamepad.Route
import dev.neolao.omniretro.settings.PadMappings
import dev.neolao.omniretro.settings.SettingsFile
import dev.neolao.omniretro.touch.PadButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private val A = Role.Game(PadButton.A)
private val B = Role.Game(PadButton.B)

// A is key 96, B is key 97, Pause is Back (4), fast forward is R2 (105), rewind is L2 (104).
private val DEFAULT =
    PadMapping(linkedMapOf(A to 96, B to 97, Role.Pause to 4, Role.FastForward to 105, Role.Rewind to 104))

// The same console on another pad: the A button sits on key 97 and B on 96.
private val SWAPPED =
    PadMapping(linkedMapOf(A to 97, B to 96, Role.Pause to 4, Role.FastForward to 105, Role.Rewind to 104))

class PadRoutingTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val store by lazy { PadMappings(SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() }) }

    @Test
    fun `a stored pad routes by its own table`() {
        val routing = PadRouting(DEFAULT, mapOf("Xbox" to SWAPPED))
        assertEquals(Route.Game(PadButton.A), routing.routeOf("Xbox", 97))
    }

    @Test
    fun `a pad without a table routes by the default`() {
        val routing = PadRouting(DEFAULT, mapOf("Xbox" to SWAPPED))
        assertEquals(Route.Game(PadButton.A), routing.routeOf("Other", 96))
        assertEquals(Route.Pause, routing.routeOf("Other", 4))
    }

    @Test
    fun `a pad name is trimmed before the lookup`() {
        val routing = PadRouting(DEFAULT, mapOf("Xbox" to SWAPPED))
        assertEquals(Route.Game(PadButton.A), routing.routeOf("  Xbox ", 97))
    }

    @Test
    fun `no device or a blank name routes by the default`() {
        val routing = PadRouting(DEFAULT, mapOf("" to SWAPPED))
        assertEquals(Route.Game(PadButton.A), routing.routeOf(null, 96))
        assertEquals(Route.Game(PadButton.A), routing.routeOf("   ", 96))
    }

    @Test
    fun `a key no role holds is unmapped`() {
        assertEquals(Route.Unmapped, PadRouting(DEFAULT, emptyMap()).routeOf("Xbox", 19))
    }

    @Test
    fun `the stored tables of a console are read once into the routing`() {
        store.swap("gba", "Xbox", DEFAULT, A, 97)
        val routing = padRoutingOf(store, "gba", DEFAULT)
        assertEquals(Route.Game(PadButton.A), routing.routeOf("Xbox", 97))
        assertEquals(Route.Game(PadButton.B), routing.routeOf("Xbox", 96))
        assertEquals(Route.Game(PadButton.A), routing.routeOf("Other", 96))
    }

    @Test
    fun `a corrupt stored table falls back to the default`() {
        val file = tmp.root.resolve("s.properties")
        file.writeText("gamepad_mapping_v1_gba=garbage\n")
        val routing = padRoutingOf(PadMappings(SettingsFile(file) { emptyMap() }), "gba", DEFAULT)
        assertEquals(Route.Game(PadButton.A), routing.routeOf("Xbox", 96))
    }
}

class PressedKeysTest {
    @Test
    fun `a release gives the route the press had even when the mapping changed since`() {
        val pressed = PressedKeys()
        pressed.down(3, 96, false, Route.Game(PadButton.B))
        assertEquals(Route.Game(PadButton.B), pressed.up(3, 96))
    }

    @Test
    fun `a repeat keeps the route of the first press`() {
        val pressed = PressedKeys()
        pressed.down(3, 96, false, Route.Game(PadButton.B))
        assertEquals(Route.Game(PadButton.B), pressed.down(3, 96, true, Route.Pause))
    }

    @Test
    fun `a new press takes the current route`() {
        val pressed = PressedKeys()
        pressed.down(3, 96, false, Route.Game(PadButton.B))
        pressed.up(3, 96)
        assertEquals(Route.Pause, pressed.down(3, 96, false, Route.Pause))
    }

    @Test
    fun `a release without a press has no route`() {
        assertNull(PressedKeys().up(3, 96))
    }

    @Test
    fun `the same key on two pads is tracked apart`() {
        val pressed = PressedKeys()
        pressed.down(3, 96, false, Route.Game(PadButton.B))
        pressed.down(4, 96, false, Route.Pause)
        assertEquals(Route.Pause, pressed.up(4, 96))
        assertEquals(Route.Game(PadButton.B), pressed.up(3, 96))
    }
}

class UsableRouteTest {
    @Test
    fun `while the game runs every route acts`() {
        assertEquals(Route.FastForward, usableRoute(Route.FastForward, 4, running = true, forwardsToCore = true))
        assertEquals(
            Route.Game(PadButton.A),
            usableRoute(Route.Game(PadButton.A), 96, running = true, forwardsToCore = true),
        )
    }

    @Test
    fun `outside the game Back goes to the screen shown whatever shortcut it holds`() {
        assertEquals(Route.Unmapped, usableRoute(Route.FastForward, 4, running = false, forwardsToCore = false))
        assertEquals(Route.Unmapped, usableRoute(Route.Rewind, 4, running = false, forwardsToCore = false))
    }

    @Test
    fun `outside the game a shortcut on another button keeps being held by the app`() {
        assertEquals(Route.FastForward, usableRoute(Route.FastForward, 105, running = false, forwardsToCore = false))
    }

    @Test
    fun `outside the game Pause and game buttons go to the screen shown`() {
        assertEquals(Route.Unmapped, usableRoute(Route.Pause, 105, running = false, forwardsToCore = false))
        assertEquals(Route.Unmapped, usableRoute(Route.Game(PadButton.B), 97, running = false, forwardsToCore = false))
    }
}

class SwallowsUnmappedKeyTest {
    @Test
    fun `a console button key is swallowed once no role holds it`() {
        assertTrue(swallowsUnmapped("gba", 96))
        assertTrue(swallowsUnmapped("gba", 108))
    }

    @Test
    fun `a key that is no button of this console still reaches the core`() {
        assertFalse(swallowsUnmapped("gba", 19))
        assertFalse(swallowsUnmapped("gba", 99))
    }

    @Test
    fun `a pad's chord is its table's, else the default's`() {
        val routing =
            PadRouting(
                PadMapping(DEFAULT.inputs, 109 to 108),
                mapOf(
                    "Xbox" to PadMapping(SWAPPED.inputs, 102 to 103),
                ),
            )
        assertEquals(102 to 103, routing.pauseChordFor("  Xbox "))
        assertEquals(109 to 108, routing.pauseChordFor("Other"))
        assertEquals(109 to 108, routing.pauseChordFor(null))
    }
}
