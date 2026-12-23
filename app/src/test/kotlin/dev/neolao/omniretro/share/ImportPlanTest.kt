package dev.neolao.omniretro.share

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOrientationOverride
import dev.neolao.omniretro.options.DsOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.options.TiltSetting
import dev.neolao.omniretro.options.listedOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val COLOR = CoreOption("color", "Color Correction", listOf("OFF", "GBA", "GBC"), "OFF")
private val BIOS = CoreOption("bios", "Skip BIOS Intro", listOf("OFF", "ON"), "OFF")
private val CATALOG = listOf(COLOR, BIOS)
private val TARGET = ImportTarget("gba", "mgba", "Super Game", "gba:0badc0de")
private val DEVICE = MadeOn("Pixel 7", "Google", "14", "0.1.0")

private fun config(
    options: Map<String, String> = emptyMap(),
    display: DisplayOverrides = DisplayOverrides.NONE,
    system: String = "gba",
    core: String = "mgba",
    name: String = "Super Game",
    key: String = "gba:0badc0de",
    tilt: TiltSetting = TiltSetting.OFF,
    multitap: Multitap = Multitap.NONE,
) = GameConfig(system, core, name, key, DEVICE, GameOverrides(options, display, tilt, multitap))

private fun plan(
    config: GameConfig,
    catalog: List<CoreOption> = CATALOG,
    system: Map<String, String> = emptyMap(),
    current: GameOverrides = GameOverrides.NONE,
) = planImport(config, TARGET, catalog, system, current)

class ImportPlanTest {
    @Test
    fun `an option the core knows is applied and listed as a change from its current value`() {
        val result = plan(config(mapOf("color" to "GBC")), system = mapOf("color" to "GBA"))
        assertEquals(mapOf("color" to "GBC"), result.overrides.options)
        assertEquals(listOf(OptionChange("color", "Color Correction", "GBA", "GBC")), result.changes)
        assertTrue(result.skipped.isEmpty())
    }

    @Test
    fun `an option the core does not know is skipped and listed, the rest applies`() {
        val result = plan(config(mapOf("color" to "GBC", "gone" to "1")))
        assertEquals(mapOf("color" to "GBC"), result.overrides.options)
        assertEquals(listOf("gone"), result.skipped)
    }

    @Test
    fun `a value the option does not allow is skipped`() {
        val result = plan(config(mapOf("color" to "purple")))
        assertTrue(result.overrides.options.isEmpty())
        assertEquals(listOf("color"), result.skipped)
    }

    @Test
    fun `without a catalog the options are kept as they are and shown by key`() {
        val result = plan(config(mapOf("color" to "GBC")), catalog = emptyList())
        assertEquals(mapOf("color" to "GBC"), result.overrides.options)
        assertEquals(listOf(OptionChange("color", "color", null, "GBC")), result.changes)
        assertTrue(result.skipped.isEmpty())
    }

    @Test
    fun `an option the game overrides now and the file lacks goes back to the system value and is listed`() {
        val current = GameOverrides(mapOf("bios" to "ON"), DisplayOverrides.NONE)
        val result = plan(config(), current = current)
        assertTrue(result.overrides.options.isEmpty())
        assertEquals(listOf(OptionChange("bios", "Skip BIOS Intro", "ON", "OFF")), result.changes)
    }

    @Test
    fun `a value equal to the current one is not a change but is still stored`() {
        val current = GameOverrides(mapOf("color" to "GBC"), DisplayOverrides.NONE)
        val result = plan(config(mapOf("color" to "GBC")), current = current)
        assertTrue(result.changes.isEmpty())
        assertEquals(mapOf("color" to "GBC"), result.overrides.options)
    }

    @Test
    fun `display fields replace the current ones and each difference is listed`() {
        val current =
            GameOverrides(
                emptyMap(),
                DisplayOverrides(
                    Filter.Crt,
                    true,
                    null,
                    null,
                    null,
                    DsOverrides.NONE,
                    null,
                    null,
                    null,
                    ConsoleHeld.HORIZONTALLY,
                ),
            )
        val display =
            DisplayOverrides(
                Filter.Lcd,
                null,
                null,
                AspectRatio.FourThree,
                null,
                DsOverrides.NONE,
                null,
                null,
                null,
                ConsoleHeld.HORIZONTALLY,
            )
        val result = plan(config(display = display), current = current)
        assertEquals(display, result.overrides.display)
        assertEquals(
            listOf(
                DisplayChange(DisplayField.Filter, "crt", "lcd"),
                DisplayChange(DisplayField.HdMode, "true", null),
                DisplayChange(DisplayField.Aspect, null, "4:3"),
            ),
            result.display,
        )
    }

    @Test
    fun `a change of the way the console is held is listed`() {
        val current = GameOverrides(emptyMap(), DisplayOverrides.NONE)
        val display = DisplayOverrides.NONE.copy(consoleHeld = ConsoleHeld.VERTICALLY)
        val result = plan(config(display = display), current = current)
        assertEquals(listOf(DisplayChange(DisplayField.ConsoleHeld, "horizontally", "vertically")), result.display)
    }

    @Test
    fun `a config made for the same system, core and game has no warning`() {
        val result = plan(config())
        assertNull(result.otherSystem)
        assertNull(result.otherCore)
        assertNull(result.otherGame)
    }

    @Test
    fun `a config made for another system, core or game warns and is still applied`() {
        val result =
            plan(config(mapOf("color" to "GBC"), system = "snes", core = "snes9x", name = "Other", key = "snes:1"))
        assertEquals("snes", result.otherSystem)
        assertEquals("snes9x", result.otherCore)
        assertEquals("Other", result.otherGame)
        assertEquals(mapOf("color" to "GBC"), result.overrides.options)
    }

    @Test
    fun `a config for the same game under another name warns nothing`() {
        assertNull(plan(config(name = "Renamed copy")).otherGame)
    }

    @Test
    fun `a hidden Nintendo DS layout option is skipped when the catalog is the listed one`() {
        val layout = CoreOption("melonds_screen_layout1", "Layout", listOf("top-bottom", "left-right"), "top-bottom")
        val render = CoreOption("melonds_render_mode", "Render", listOf("opengl", "software"), "opengl")
        val listed = listedOptions(listOf(layout, render), "nds")
        val result =
            plan(config(mapOf("melonds_screen_layout1" to "left-right", "melonds_render_mode" to "opengl")), listed)
        assertEquals(mapOf("melonds_render_mode" to "opengl"), result.overrides.options)
        assertEquals(listOf("melonds_screen_layout1"), result.skipped)
    }

    @Test
    fun `a Nintendo DS screens difference is listed by field`() {
        val current =
            GameOverrides(
                emptyMap(),
                DisplayOverrides.NONE.copy(
                    ds = DsOverrides.NONE.copy(portrait = DsOrientationOverride(DsLayout.STACKED, null)),
                ),
            )
        val ds =
            DsOverrides(
                portrait = DsOrientationOverride(DsLayout.ONE_SCREEN, null),
                landscape = DsOrientationOverride(DsLayout.HYBRID, true),
                hybridRatio = DsHybridRatio.THIRD,
                gap = DsGap.LARGE,
            )
        val result = plan(config(display = DisplayOverrides.NONE.copy(ds = ds)), current = current)
        assertEquals(
            listOf(
                DisplayChange(DisplayField.DsLayoutPortrait, "stacked", "one-screen"),
                DisplayChange(DisplayField.DsLayoutLandscape, null, "hybrid"),
                DisplayChange(DisplayField.DsSwapLandscape, null, "true"),
                DisplayChange(DisplayField.DsHybridRatio, null, "3"),
                DisplayChange(DisplayField.DsGap, null, "64"),
            ),
            result.display,
        )
    }

    @Test
    fun `a change of the bands is listed`() {
        val current = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(sideBands = true, sideBandWidth = 10))
        val display = DisplayOverrides.NONE.copy(sideBandWidth = 20)
        val result = plan(config(display = display), current = current)

        assertEquals(
            listOf(
                DisplayChange(DisplayField.SideBands, "true", null),
                DisplayChange(DisplayField.SideBandWidth, "10", "20"),
            ),
            result.display,
        )
    }

    @Test
    fun `a change of the position is listed`() {
        val current = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(picturePosition = PicturePosition.Top))
        val display = DisplayOverrides.NONE.copy(picturePosition = PicturePosition.Bottom)
        val result = plan(config(display = display), current = current)

        assertEquals(listOf(DisplayChange(DisplayField.Position, "top", "bottom")), result.display)
    }

    @Test
    fun `a change of the tilt is listed and applied`() {
        val current = GameOverrides(emptyMap(), DisplayOverrides.NONE, TiltSetting(TiltControl.DPAD, 20))
        val imported = TiltSetting(TiltControl.LEFT_STICK, 30)
        val result = plan(config(tilt = imported), current = current)

        assertEquals(imported, result.overrides.tilt)
        assertEquals(
            listOf(
                DisplayChange(DisplayField.TiltControl, "dpad", "leftStick"),
                DisplayChange(DisplayField.TiltAngle, "20", "30"),
            ),
            result.display,
        )
    }

    @Test
    fun `an unchanged tilt is not listed`() {
        assertEquals(emptyList<DisplayChange>(), plan(config()).display)
    }

    @Test
    fun `a change of the adapter is listed and applied`() {
        val target = ImportTarget("snes", "snes9x", "Super Game", "snes:0badc0de")
        val imported = config(system = "snes", core = "snes9x", key = "snes:0badc0de", multitap = Multitap.MULTITAP)
        val result = planImport(imported, target, emptyList(), emptyMap(), GameOverrides.NONE)

        assertEquals(Multitap.MULTITAP, result.overrides.multitap)
        assertEquals(listOf(DisplayChange(DisplayField.Multitap, "none", "multitap")), result.display)
    }

    @Test
    fun `an adapter the console of the game does not offer is dropped`() {
        val result = plan(config(multitap = Multitap.MULTITAP))

        assertEquals(Multitap.NONE, result.overrides.multitap)
        assertEquals(emptyList<DisplayChange>(), result.display)
    }

    @Test
    fun `the team player of a mega drive config is dropped on a super nintendo game`() {
        val target = ImportTarget("snes", "snes9x", "Super Game", "snes:0badc0de")
        val imported =
            config(system = "md", core = "genesis_plus_gx", key = "md:0badc0de", multitap = Multitap.TEAM_PLAYER)
        val result = planImport(imported, target, emptyList(), emptyMap(), GameOverrides.NONE)

        assertEquals(Multitap.NONE, result.overrides.multitap)
    }
}
