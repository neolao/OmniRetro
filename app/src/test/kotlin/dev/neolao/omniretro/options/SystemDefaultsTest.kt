package dev.neolao.omniretro.options

import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.rom.coreOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val BIOS = CoreOption("genesis_plus_gx_bios", "System Boot ROM", listOf("disabled", "enabled"), "disabled")
private val REGION = CoreOption("genesis_plus_gx_region_detect", "Region", listOf("auto", "pal"), "auto")
private val CATALOG = listOf(BIOS, REGION)

class SystemDefaultsTest {
    private fun effective(
        system: String,
        stored: Map<String, String>,
    ) = effectiveOptions(withSystemDefaults(CATALOG, system), stored, GameOverrides.NONE)

    @Test
    fun `the boot ROM is enabled by default on the Mega Drive, Master System and Game Gear`() {
        for (system in listOf("md", "sms", "gg")) {
            assertEquals(system, "enabled", effective(system, emptyMap()).getValue("genesis_plus_gx_bios"))
        }
    }

    @Test
    fun `a stored system value wins over the system default`() {
        val stored = mapOf("genesis_plus_gx_bios" to "disabled")
        assertEquals("disabled", effective("md", stored).getValue("genesis_plus_gx_bios"))
    }

    @Test
    fun `a system without a default keeps the core default`() {
        assertEquals("disabled", effective("gb", emptyMap()).getValue("genesis_plus_gx_bios"))
    }

    @Test
    fun `other options keep the core default`() {
        assertEquals("auto", effective("md", emptyMap()).getValue("genesis_plus_gx_region_detect"))
    }

    @Test
    fun `a default the option does not allow is ignored`() {
        val strict = CoreOption("genesis_plus_gx_bios", "System Boot ROM", listOf("off", "on"), "off")
        assertEquals(listOf(strict), withSystemDefaults(listOf(strict), "md"))
    }

    @Test
    fun `every default row is for a known system`() {
        for (system in SYSTEM_OPTION_DEFAULTS.keys) {
            assertTrue("$system is not a known system", system in KNOWN_SYSTEMS)
        }
    }

    private fun started(
        system: String,
        catalog: List<CoreOption>,
        stored: Map<String, String> = emptyMap(),
        game: GameOverrides = GameOverrides.NONE,
    ) = startOptionValues(catalog, system, stored, game)

    @Test
    fun `the first launch of a Mega Drive game sends the boot ROM before the core declared any option`() {
        assertEquals(mapOf("genesis_plus_gx_bios" to "enabled"), started("md", emptyList()))
    }

    @Test
    fun `a declared boot ROM option left at its core default is sent enabled on the Mega Drive`() {
        assertEquals(mapOf("genesis_plus_gx_bios" to "enabled"), started("md", CATALOG))
    }

    @Test
    fun `a stored or game value disabling the boot ROM wins at start, declared or not`() {
        val stored = mapOf("genesis_plus_gx_bios" to "disabled")
        val game = GameOverrides(mapOf("genesis_plus_gx_bios" to "disabled"), DisplayOverrides.NONE)
        assertEquals(emptyMap<String, String>(), started("md", CATALOG, stored))
        assertEquals(mapOf("genesis_plus_gx_bios" to "disabled"), started("md", emptyList(), stored))
        assertEquals(emptyMap<String, String>(), started("md", CATALOG, game = game))
    }

    @Test
    fun `the game value wins over the stored one at start with an empty catalog`() {
        val key = "genesis_plus_gx_bios"
        val disabledByGame = GameOverrides(mapOf(key to "disabled"), DisplayOverrides.NONE)
        val enabledByGame = GameOverrides(mapOf(key to "enabled"), DisplayOverrides.NONE)
        assertEquals(
            mapOf(key to "disabled"),
            started("md", emptyList(), mapOf(key to "enabled"), disabledByGame),
        )
        assertEquals(
            mapOf(key to "enabled"),
            started("md", emptyList(), mapOf(key to "disabled"), enabledByGame),
        )
    }

    @Test
    fun `a system without a default sends nothing for an untouched catalog`() {
        assertEquals(emptyMap<String, String>(), started("gb", CATALOG))
        assertEquals(emptyMap<String, String>(), started("gb", emptyList()))
    }

    @Test
    fun `every system played by Genesis Plus GX has a default row`() {
        val systems = KNOWN_SYSTEMS.filter { coreOf(it) == Core.GENESIS_PLUS_GX }
        assertTrue(systems.isNotEmpty())
        for (system in systems) {
            assertTrue("$system has no default row", system in SYSTEM_OPTION_DEFAULTS)
        }
    }
}
