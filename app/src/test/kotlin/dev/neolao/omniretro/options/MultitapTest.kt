package dev.neolao.omniretro.options

import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MultitapTest {
    @Test
    fun `the stored ids are fixed`() {
        assertEquals(listOf("none", "multitap", "teamPlayer", "fourWayPlay"), Multitap.entries.map { it.id })
    }

    @Test
    fun `an unknown or missing id is none`() {
        assertEquals(Multitap.FOUR_WAY_PLAY, Multitap.fromId("fourWayPlay"))
        assertEquals(Multitap.NONE, Multitap.fromId("laser"))
        assertEquals(Multitap.NONE, Multitap.fromId(null))
    }

    @Test
    fun `the consoles offer their adapters, none first`() {
        assertEquals(listOf(Multitap.NONE, Multitap.MULTITAP), MULTITAPS["snes"])
        assertEquals(listOf(Multitap.NONE, Multitap.MULTITAP), MULTITAPS["psx"])
        val megaDrive = listOf(Multitap.NONE, Multitap.TEAM_PLAYER, Multitap.FOUR_WAY_PLAY)
        assertEquals(megaDrive, MULTITAPS["md"])
        assertEquals(megaDrive, MULTITAPS["segacd"])
    }

    @Test
    fun `the other consoles offer no adapter`() {
        for (system in KNOWN_SYSTEMS - setOf("snes", "psx", "md", "segacd")) {
            assertNull(system, MULTITAPS[system])
        }
    }

    @Test
    fun `every console with adapters is a known system`() {
        assertEquals(emptySet<String>(), MULTITAPS.keys - KNOWN_SYSTEMS)
    }

    @Test
    fun `an adapter the console does not offer is none`() {
        assertEquals(Multitap.NONE, effectiveMultitap("snes", Multitap.FOUR_WAY_PLAY))
        assertEquals(Multitap.NONE, effectiveMultitap("snes", Multitap.TEAM_PLAYER))
        assertEquals(Multitap.NONE, effectiveMultitap("nes", Multitap.MULTITAP))
        assertEquals(Multitap.MULTITAP, effectiveMultitap("psx", Multitap.MULTITAP))
        assertEquals(Multitap.FOUR_WAY_PLAY, effectiveMultitap("md", Multitap.FOUR_WAY_PLAY))
    }

    @Test
    fun `the playstation option is the multitap in port 1 or disabled`() {
        assertEquals(mapOf("pcsx_rearmed_multitap" to "port 1"), multitapCoreOptions("psx", Multitap.MULTITAP))
        assertEquals(mapOf("pcsx_rearmed_multitap" to "disabled"), multitapCoreOptions("psx", Multitap.NONE))
    }

    @Test
    fun `no other console has an app option for it`() {
        assertEquals(emptyMap<String, String>(), multitapCoreOptions("snes", Multitap.MULTITAP))
        assertEquals(emptyMap<String, String>(), multitapCoreOptions("md", Multitap.FOUR_WAY_PLAY))
    }

    @Test
    fun `the playstation multitap option is hidden from the lists and the app value is sent at start`() {
        val catalog = listOf(CoreOption("pcsx_rearmed_multitap", "Multitap", listOf("disabled", "port 1"), "disabled"))

        assertEquals(emptyList<String>(), listedOptions(catalog, "psx").map { it.key })
        val gameValue = GameOverrides(mapOf("pcsx_rearmed_multitap" to "disabled"), DisplayOverrides.NONE)
        val values =
            startOptionValues(
                catalog,
                "psx",
                Core.PCSX_REARMED,
                emptyMap(),
                gameValue,
                multitapCoreOptions("psx", Multitap.MULTITAP),
            )
        assertEquals("port 1", values.getValue("pcsx_rearmed_multitap"))
    }

    @Test
    fun `the option is listed for another console`() {
        val catalog = listOf(CoreOption("pcsx_rearmed_multitap", "Multitap", listOf("disabled", "port 1"), "disabled"))

        assertEquals(listOf("pcsx_rearmed_multitap"), listedOptions(catalog, "snes").map { it.key })
    }

    @Test
    fun `the adapter is stored only when it is not none and read back`() {
        val game = GameOverrides(emptyMap(), DisplayOverrides.NONE, multitap = Multitap.FOUR_WAY_PLAY)

        assertEquals("v1\nm\tadapter\tfourWayPlay", encodeGameOverrides(game))
        assertEquals(game, decodeGameOverrides(encodeGameOverrides(game)))
        assertEquals("v1", encodeGameOverrides(GameOverrides.NONE))
    }

    @Test
    fun `an unknown adapter id reads as none and an old line without it is none`() {
        assertEquals(Multitap.NONE, decodeGameOverrides("v1\nm\tadapter\tlaser").multitap)
        assertEquals(Multitap.NONE, decodeGameOverrides("v1\no\tregion\tpal\nt\tangle\t10").multitap)
    }
}
