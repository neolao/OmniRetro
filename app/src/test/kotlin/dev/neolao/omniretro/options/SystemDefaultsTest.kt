package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsView
import dev.neolao.omniretro.display.coreOptions
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.rom.defaultCoreOf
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
        appValues: Map<String, String> = emptyMap(),
        core: Core = checkNotNull(defaultCoreOf(system)),
    ) = startOptionValues(catalog, system, core, stored, game, appValues)

    @Test
    fun `the first launch of a Mega Drive game sends the boot ROM before the core declared any option`() {
        assertEquals(mapOf("genesis_plus_gx_bios" to "enabled"), started("md", emptyList()))
    }

    @Test
    fun `a Sega CD game starts without the backup cartridge, whose saves the app does not keep`() {
        assertEquals("disabled", started("segacd", emptyList())["genesis_plus_gx_cart_size"])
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
    fun `the first launch of a Nintendo 64 game sends the 4 3 screen size and frame duplication`() {
        assertEquals(
            mapOf("mupen64plus-43screensize" to "320x240", "mupen64plus-FrameDuping" to "True"),
            started("n64", emptyList()),
        )
    }

    @Test
    fun `the first launch of a PSP game sends frame duplication and a stored value wins`() {
        assertEquals(mapOf("ppsspp_frame_duplication" to "enabled"), started("psp", emptyList()))
        val stored = mapOf("ppsspp_frame_duplication" to "disabled")
        assertEquals(stored, started("psp", emptyList(), stored))
    }

    @Test
    fun `a system without a default sends nothing for an untouched catalog`() {
        assertEquals(emptyMap<String, String>(), started("gb", CATALOG))
        assertEquals(emptyMap<String, String>(), started("gb", emptyList()))
    }

    @Test
    fun `every system played by Genesis Plus GX has a default row`() {
        val systems = KNOWN_SYSTEMS.filter { defaultCoreOf(it) == Core.GENESIS_PLUS_GX }
        assertTrue(systems.isNotEmpty())
        for (system in systems) {
            assertTrue("$system has no default row", system in SYSTEM_OPTION_DEFAULTS)
        }
    }

    private val ndsDefaults =
        mapOf(
            "melonds_render_mode" to "software",
            "melonds_threaded_renderer" to "enabled",
            "melonds_jit_enable" to "enabled",
            "melonds_sysfile_mode" to "native",
            "melonds_firmware_nds_path" to "firmware.bin",
        )

    @Test
    fun `the first launch of a Nintendo DS game sends the lightest settings`() {
        assertEquals(ndsDefaults, started("nds", emptyList()))
    }

    @Test
    fun `a stored value wins over a Nintendo DS default at start`() {
        val stored = mapOf("melonds_render_mode" to "opengl")
        assertEquals(ndsDefaults + stored, started("nds", emptyList(), stored))
    }

    @Test
    fun `the screen layout options are hidden on the Nintendo DS only`() {
        val keys =
            listOf(
                "melonds_screen_layout1",
                "melonds_screen_layout8",
                "melonds_number_of_screen_layouts",
                "melonds_hybrid_ratio",
                "melonds_hybrid_small_screen",
                "melonds_screen_gap",
                "melonds_render_mode",
                "melonds_jit_enable",
            )
        val catalog = keys.map { CoreOption(it, it, listOf("a", "b"), "a") }

        assertEquals(listOf("melonds_render_mode", "melonds_jit_enable"), listedOptions(catalog, "nds").map { it.key })
        assertEquals(keys, listedOptions(catalog, "gba").map { it.key })
    }

    @Test
    fun `a hidden layout option is never listed nor sent from the catalog`() {
        val declared = CoreOption("melonds_number_of_screen_layouts", "Layouts", listOf("2", "1"), "2")
        assertEquals(ndsDefaults, started("nds", listOf(declared)))
        assertEquals(emptyList<CoreOption>(), listedOptions(listOf(declared), "nds"))
    }

    @Test
    fun `a stored or game layout value is not sent on the Nintendo DS`() {
        val declared = CoreOption("melonds_screen_layout1", "Layout", listOf("top-bottom", "left-right"), "top-bottom")
        val stored = mapOf("melonds_screen_layout1" to "left-right", "melonds_screen_gap" to "64")
        val game = GameOverrides(mapOf("melonds_number_of_screen_layouts" to "4"), DisplayOverrides.NONE)
        assertEquals(ndsDefaults, started("nds", listOf(declared), stored, game))
        assertEquals(ndsDefaults, started("nds", emptyList(), stored, game))
    }

    @Test
    fun `a layout key stored for another system is still sent`() {
        val gap = CoreOption("melonds_screen_gap", "Gap", listOf("0", "64"), "0")
        val stored = mapOf("melonds_screen_gap" to "64")
        assertEquals(stored, started("gb", listOf(gap), stored))
    }

    @Test
    fun `the listed options of the Nintendo DS have its defaults and no layout option`() {
        val catalog =
            listOf(
                CoreOption("melonds_screen_layout1", "Layout", listOf("top-bottom", "left-right"), "left-right"),
                CoreOption("melonds_render_mode", "Render", listOf("opengl", "software"), "opengl"),
            )
        val listed = listedOptions(catalog, "nds")
        assertEquals(listOf("melonds_render_mode"), listed.map { it.key })
        assertEquals("software", listed.single().default)
    }

    @Test
    fun `the first launch of a WonderSwan game sends no option of its own`() {
        for (system in listOf("ws", "wsc")) {
            assertEquals(system, emptyMap<String, String>(), started(system, emptyList()))
        }
    }

    @Test
    fun `the rotation the app asks for wins over a stored rotation at start`() {
        val stored = mapOf("wswan_rotate_display" to "manual")
        val app = mapOf("wswan_rotate_display" to "portrait", "wswan_rotate_keymap" to "enabled")
        assertEquals(app, started("ws", emptyList(), stored, appValues = app))
    }

    @Test
    fun `the rotation options are hidden on the WonderSwan only`() {
        val keys = listOf("wswan_rotate_display", "wswan_rotate_keymap", "wswan_mono_palette", "wswan_gfx_colors")
        val catalog = keys.map { CoreOption(it, it, listOf("a", "b"), "a") }

        for (system in listOf("ws", "wsc")) {
            assertEquals(
                system,
                listOf("wswan_mono_palette", "wswan_gfx_colors"),
                listedOptions(catalog, system).map { it.key },
            )
        }
        assertEquals(keys, listedOptions(catalog, "ngp").map { it.key })
    }

    @Test
    fun `the card choice option is hidden on the PC Engine CD and still listed on the PC Engine`() {
        val keys = listOf("pce_fast_cdbios", "pce_fast_cddavolume")
        val catalog = keys.map { CoreOption(it, it, listOf("a", "b"), "a") }

        assertEquals(listOf("pce_fast_cddavolume"), listedOptions(catalog, "pcecd").map { it.key })
        assertEquals(keys, listedOptions(catalog, "pce").map { it.key })
    }

    @Test
    fun `the Neo Geo Pocket and the PC Engine have no option default`() {
        for (system in listOf("pce", "ngp", "ngc")) {
            assertEquals(system, emptyMap<String, String>(), started(system, emptyList()))
        }
    }

    @Test
    fun `the Nintendo DS layout options come from the view asked for`() {
        val view = DsView.SideBySide(true)
        val values =
            startOptionValues(emptyList(), "nds", Core.MELONDS_DS, emptyMap(), GameOverrides.NONE, coreOptions(view))
        assertEquals("right-left", values.getValue("melonds_screen_layout1"))
        assertEquals("1", values.getValue("melonds_number_of_screen_layouts"))
        assertEquals("software", values.getValue("melonds_render_mode"))
    }

    @Test
    fun `a stored layout value still loses to the view on the Nintendo DS`() {
        val stored = mapOf("melonds_screen_layout1" to "left-right")
        val values =
            startOptionValues(
                emptyList(),
                "nds",
                Core.MELONDS_DS,
                stored,
                GameOverrides.NONE,
                coreOptions(DsView.Stacked(false, DsGap.NONE)),
            )
        assertEquals("top-bottom", values.getValue("melonds_screen_layout1"))
    }

    @Test
    fun `a system without a view sends no layout option`() {
        assertEquals(null, started("gb", emptyList())["melonds_screen_layout1"])
    }

    private val borders = "mgba_sgb_borders"

    @Test
    fun `mGBA playing a Game Boy game is told to turn off the Super Game Boy border`() {
        for (system in listOf("gb", "gbc")) {
            assertEquals(system, mapOf(borders to "OFF"), started(system, emptyList(), core = Core.MGBA))
        }
    }

    @Test
    fun `Gambatte playing a Game Boy game is told nothing`() {
        for (system in listOf("gb", "gbc")) {
            assertEquals(system, emptyMap<String, String>(), started(system, emptyList(), core = Core.GAMBATTE))
        }
    }

    @Test
    fun `a value of the player for the border wins over the app default with mGBA`() {
        val stored = mapOf(borders to "ON")
        val game = GameOverrides(mapOf(borders to "OFF"), DisplayOverrides.NONE)
        assertEquals(stored, started("gb", emptyList(), stored, core = Core.MGBA))
        assertEquals(mapOf(borders to "ON"), started("gbc", emptyList(), stored, core = Core.MGBA))
        assertEquals(mapOf(borders to "OFF"), started("gb", emptyList(), stored, game, core = Core.MGBA))
    }

    @Test
    fun `mGBA playing a Game Boy Advance game is told nothing`() {
        assertEquals(emptyMap<String, String>(), started("gba", emptyList()))
    }

    @Test
    fun `the border option is declared off by default for the Game Boy lists`() {
        val declared = CoreOption(borders, "Super Game Boy Borders", listOf("ON", "OFF"), "ON")
        assertEquals("OFF", listedOptions(listOf(declared), "gb").single().default)
        assertEquals("ON", listedOptions(listOf(declared), "gba").single().default)
    }
}
