package dev.neolao.omniretro.rom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class SystemCoresTest {
    private val expected =
        mapOf(
            "gba" to listOf(Core.MGBA),
            "nes" to listOf(Core.FCEUMM),
            "snes" to listOf(Core.SNES9X),
            "gb" to listOf(Core.GAMBATTE, Core.MGBA),
            "gbc" to listOf(Core.GAMBATTE, Core.MGBA),
            "md" to listOf(Core.GENESIS_PLUS_GX),
            "sms" to listOf(Core.GENESIS_PLUS_GX),
            "gg" to listOf(Core.GENESIS_PLUS_GX),
            "nds" to listOf(Core.MELONDS_DS),
            "atari2600" to listOf(Core.STELLA),
            "atari7800" to listOf(Core.PROSYSTEM),
            "lynx" to listOf(Core.HANDY),
            "pce" to listOf(Core.MEDNAFEN_PCE_FAST),
            "ngp" to listOf(Core.MEDNAFEN_NGP),
            "ngc" to listOf(Core.MEDNAFEN_NGP),
            "ws" to listOf(Core.MEDNAFEN_WSWAN),
            "wsc" to listOf(Core.MEDNAFEN_WSWAN),
            "n64" to listOf(Core.MUPEN64PLUS_NEXT),
            "psp" to listOf(Core.PPSSPP),
            "psx" to listOf(Core.PCSX_REARMED),
            "segacd" to listOf(Core.GENESIS_PLUS_GX),
            "pcecd" to listOf(Core.MEDNAFEN_PCE_FAST),
            "arcade" to listOf(Core.FBNEO),
        )

    @Test
    fun `the table covers every known system and lists the cores each offers`() {
        assertEquals(expected.keys, KNOWN_SYSTEMS.toSet())
        for ((system, cores) in expected) {
            assertEquals(system, cores, coresOf(system))
        }
    }

    @Test
    fun `the first core offered is the one the platform table runs by default`() {
        for (system in KNOWN_SYSTEMS) {
            assertEquals(system, defaultCoreOf(system), coresOf(system).first())
        }
    }

    @Test
    fun `an unknown system offers no core`() {
        assertEquals(emptyList<Core>(), coresOf("unknown"))
    }

    @Test
    fun `the stored core is the chosen one when the system offers it`() {
        assertEquals(Core.MGBA, chosenCoreOf("gb", "mgba"))
        assertEquals(Core.GAMBATTE, chosenCoreOf("gbc", "gambatte"))
    }

    @Test
    fun `nothing stored gives the default core`() {
        assertEquals(Core.GAMBATTE, chosenCoreOf("gb", null))
        assertEquals(Core.SNES9X, chosenCoreOf("snes", null))
    }

    @Test
    fun `an unknown stored id gives the default core`() {
        assertEquals(Core.GAMBATTE, chosenCoreOf("gb", "nonsense"))
    }

    @Test
    fun `the id of a core the system does not offer gives the default core`() {
        assertEquals(Core.SNES9X, chosenCoreOf("snes", "mgba"))
        assertEquals(Core.MGBA, chosenCoreOf("gba", "gambatte"))
    }

    @Test
    fun `an unknown system has no chosen core`() {
        assertNull(chosenCoreOf("unknown", "mgba"))
        assertNull(chosenCoreOf("unknown", null))
    }

    @Test
    fun `picking the default core stores nothing and another core stores its id`() {
        assertNull(storedCoreOf("gb", Core.GAMBATTE))
        assertEquals("mgba", storedCoreOf("gb", Core.MGBA))
        assertNull(storedCoreOf("gba", Core.MGBA))
    }

    @Test
    fun `what a pick stores gives that core back`() {
        for (system in listOf("gb", "gbc")) {
            for (core in coresOf(system)) {
                assertEquals(core, chosenCoreOf(system, storedCoreOf(system, core)))
            }
        }
    }

    @Test
    fun `only the cores a console can be switched between have a display name`() {
        assertEquals("Gambatte", coreNameOf(Core.GAMBATTE))
        assertEquals("mGBA", coreNameOf(Core.MGBA))
        for (core in Core.entries - setOf(Core.GAMBATTE, Core.MGBA)) {
            assertNull(core.id, coreNameOf(core))
        }
    }

    @Test
    fun `every core of a console with several has a display name`() {
        for (system in KNOWN_SYSTEMS.filter { coresOf(it).size > 1 }) {
            for (core in coresOf(system)) {
                assertNotNull("$system ${core.id}", coreNameOf(core))
            }
        }
    }

    @Test
    fun `a prepared game and a disc game take the chosen core and keep the rest`() {
        val prepared = RomResolution.Prepared(File("game.gb"), Core.GAMBATTE, "gb")
        val disc = RomResolution.Disc(emptyList(), Core.GAMBATTE, "gb", listOf("a"))
        assertEquals(RomResolution.Prepared(File("game.gb"), Core.MGBA, "gb"), prepared.withCore(Core.MGBA))
        assertEquals(RomResolution.Disc(emptyList(), Core.MGBA, "gb", listOf("a")), disc.withCore(Core.MGBA))
    }

    @Test
    fun `a failure has no core to replace`() {
        val failure = RomResolution.Failure.Empty("game.gb")
        assertEquals(failure, failure.withCore(Core.MGBA))
    }
}
