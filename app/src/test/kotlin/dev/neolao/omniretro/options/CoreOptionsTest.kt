package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.DsOrientationSetting
import dev.neolao.omniretro.display.DsScreensSetting
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.PicturePosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val REGION = CoreOption("region", "Region", listOf("auto", "ntsc", "pal"), "auto")
private val OVERCLOCK = CoreOption("overclock", "Overclock", listOf("off", "on"), "off")
private val CATALOG = listOf(REGION, OVERCLOCK)

class CoreOptionsTest {
    @Test
    fun `a description with a label and values gives the label, the values and the first as default`() {
        val option = parseOption("region", "ntsc", "Region; auto|ntsc|pal")
        assertEquals(CoreOption("region", "Region", listOf("auto", "ntsc", "pal"), "auto"), option)
    }

    @Test
    fun `spaces around the label and the values are trimmed and empty values dropped`() {
        val option = parseOption("k", "a", "  Some label ;  a | |b  ")
        assertEquals(CoreOption("k", "Some label", listOf("a", "b"), "a"), option)
    }

    @Test
    fun `a description without a semicolon is the label and its values are unknown`() {
        val option = parseOption("k", "7", "Skip BIOS intro")
        assertEquals(CoreOption("k", "Skip BIOS intro", emptyList(), "7"), option)
    }

    @Test
    fun `an empty description labels the option with its key`() {
        assertEquals(CoreOption("k", "k", emptyList(), "v"), parseOption("k", "v", ""))
    }

    @Test
    fun `a semicolon with no value gives unknown values`() {
        assertEquals(CoreOption("k", "Label", emptyList(), "v"), parseOption("k", "v", "Label; "))
    }

    @Test
    fun `an option with unknown values is not editable`() {
        assertTrue(!parseOption("k", "v", "Label").editable)
        assertTrue(REGION.editable)
    }

    @Test
    fun `the catalog survives its codec`() {
        val odd = CoreOption("k", "A\tB\nC", listOf("x", "y"), "x")
        val decoded = decodeCatalog(encodeCatalog(listOf(REGION, odd, CoreOption("f", "Free", emptyList(), "9"))))
        assertEquals(listOf(REGION, odd.copy(label = "A B C"), CoreOption("f", "Free", emptyList(), "9")), decoded)
    }

    @Test
    fun `a corrupt or unknown version catalog is empty`() {
        assertEquals(emptyList<CoreOption>(), decodeCatalog(null))
        assertEquals(emptyList<CoreOption>(), decodeCatalog("garbage"))
        assertEquals(emptyList<CoreOption>(), decodeCatalog("v9\nregion\tRegion\tauto\tauto|pal"))
        assertEquals(emptyList<CoreOption>(), decodeCatalog("v1\nonly\ttwo"))
    }

    @Test
    fun `a game override wins over the system value which wins over the core default`() {
        val system = mapOf("region" to "ntsc", "overclock" to "on")
        val game = GameOverrides(mapOf("region" to "pal"), DisplayOverrides.NONE)
        val effective = effectiveOptions(CATALOG, system, game)
        assertEquals(mapOf("region" to "pal", "overclock" to "on"), effective)
    }

    @Test
    fun `nothing stored gives the core defaults`() {
        assertEquals(
            mapOf("region" to "auto", "overclock" to "off"),
            effectiveOptions(CATALOG, emptyMap(), GameOverrides.NONE),
        )
    }

    @Test
    fun `unknown keys and values outside the allowed list are ignored`() {
        val system = mapOf("ghost" to "1", "region" to "mars")
        val game = GameOverrides(mapOf("overclock" to "turbo"), DisplayOverrides.NONE)
        val effective = effectiveOptions(CATALOG, system, game)
        assertEquals(mapOf("region" to "auto", "overclock" to "off"), effective)
    }

    @Test
    fun `an invalid game value falls back to the system value`() {
        val game = GameOverrides(mapOf("region" to "mars"), DisplayOverrides.NONE)
        assertEquals("ntsc", effectiveOptions(CATALOG, mapOf("region" to "ntsc"), game).getValue("region"))
    }

    @Test
    fun `any value is accepted for an option with unknown values`() {
        val free = CoreOption("f", "Free", emptyList(), "1")
        assertEquals("42", effectiveOptions(listOf(free), mapOf("f" to "42"), GameOverrides.NONE).getValue("f"))
    }

    @Test
    fun `only the values that differ from the core default are applied`() {
        val effective = mapOf("region" to "auto", "overclock" to "on")
        assertEquals(mapOf("overclock" to "on"), valuesToApply(CATALOG, effective))
    }

    @Test
    fun `game display overrides replace only the fields they set`() {
        val system = DisplaySettings.DEFAULT.copy(filter = Filter.Crt, integerScaling = true)
        val game = DisplayOverrides.NONE.copy(aspect = AspectRatio.Stretch, integerScaling = false)
        val merged = game.over(system)
        assertEquals(system.copy(aspect = AspectRatio.Stretch, integerScaling = false), merged)
    }

    @Test
    fun `no display override keeps the system display`() {
        val system = DisplaySettings.DEFAULT.copy(filter = Filter.Lcd)
        assertEquals(system, DisplayOverrides.NONE.over(system))
    }

    @Test
    fun `system values survive their codec and a corrupt text is empty`() {
        val values = mapOf("region" to "pal", "a" to "b c")
        assertEquals(values, decodeValues(encodeValues(values)))
        assertEquals(emptyMap<String, String>(), decodeValues("junk"))
        assertEquals(emptyMap<String, String>(), decodeValues(null))
        assertEquals(emptyMap<String, String>(), decodeValues("v1\nnotabs"))
    }

    @Test
    fun `game overrides survive their codec`() {
        val game =
            GameOverrides(
                mapOf("region" to "pal"),
                DisplayOverrides(
                    Filter.Sharp,
                    true,
                    null,
                    AspectRatio.FourThree,
                    false,
                    DsOverrides.NONE,
                    true,
                    22,
                    null,
                    ConsoleHeld.HORIZONTALLY,
                ),
            )
        assertEquals(game, decodeGameOverrides(encodeGameOverrides(game)))
    }

    @Test
    fun `a game held vertically survives the codec and a horizontal one writes nothing`() {
        val vertical = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(consoleHeld = ConsoleHeld.VERTICALLY))
        assertEquals("v1\nd\tconsoleHeld\tvertically", encodeGameOverrides(vertical))
        assertEquals(vertical, decodeGameOverrides(encodeGameOverrides(vertical)))
        assertEquals("v1", encodeGameOverrides(GameOverrides.NONE))
    }

    @Test
    fun `an unknown console held id reads as horizontally`() {
        val decoded = decodeGameOverrides("v1\nd\tconsoleHeld\tupside-down")
        assertEquals(ConsoleHeld.HORIZONTALLY, decoded.display.consoleHeld)
        assertEquals(GameOverrides.NONE, decoded)
    }

    @Test
    fun `corrupt game overrides are none`() {
        assertEquals(GameOverrides.NONE, decodeGameOverrides("junk"))
        assertEquals(GameOverrides.NONE, decodeGameOverrides(null))
        assertEquals(GameOverrides.NONE, decodeGameOverrides("v1\nd\tfilter"))
    }

    @Test
    fun `an unknown display id in game overrides is ignored`() {
        val decoded = decodeGameOverrides("v1\nd\tfilter\tnope\nd\taspect\tstretch")
        assertEquals(DisplayOverrides.NONE.copy(aspect = AspectRatio.Stretch), decoded.display)
    }

    @Test
    fun `game overrides keep their Nintendo DS screens through the codec`() {
        val ds =
            DsOverrides(
                portrait = DsOrientationOverride(DsLayout.HYBRID, true),
                landscape = DsOrientationOverride(null, false),
                hybridRatio = DsHybridRatio.THIRD,
                gap = DsGap.LARGE,
            )
        val game = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(ds = ds))
        assertEquals(game, decodeGameOverrides(encodeGameOverrides(game)))
    }

    @Test
    fun `an unknown Nintendo DS id in game overrides follows the console`() {
        val decoded =
            decodeGameOverrides(
                "v1\nd\tdsLayoutPortrait\tgrid\nd\tdsSwapLandscape\ttrue\nd\tdsHybrid\t9\nd\tdsGap\twide",
            )
        val ds = DsOverrides.NONE.copy(landscape = DsOrientationOverride(null, true))
        assertEquals(DisplayOverrides.NONE.copy(ds = ds), decoded.display)
    }

    @Test
    fun `a game stored with the legacy layout and swap overrides both orientations`() {
        val decoded = decodeGameOverrides("v1\nd\tdsLayout\tone-screen\nd\tdsSwap\ttrue")
        val both = DsOrientationOverride(DsLayout.ONE_SCREEN, true)
        assertEquals(DsOverrides(both, both, null, null), decoded.display.ds)
    }

    @Test
    fun `a game stored with the automatic layout follows the console, keeping its swap`() {
        val decoded = decodeGameOverrides("v1\nd\tdsLayout\tautomatic\nd\tdsSwap\tfalse")
        val both = DsOrientationOverride(null, false)
        assertEquals(DsOverrides(both, both, null, null), decoded.display.ds)
    }

    @Test
    fun `a game overriding only the landscape layout keeps the console portrait`() {
        val console = DsScreensSetting.DEFAULT.copy(portrait = DsOrientationSetting(DsLayout.HYBRID, true))
        val ds = DsOverrides.NONE.copy(landscape = DsOrientationOverride(DsLayout.ONE_SCREEN, null))
        val shown = ds.over(console)
        assertEquals(DsOrientationSetting(DsLayout.HYBRID, true), shown.portrait)
        assertEquals(DsOrientationSetting(DsLayout.ONE_SCREEN, false), shown.landscape)
    }

    @Test
    fun `game overrides keep the bands through the codec`() {
        val off = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(sideBands = false))
        val width = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(sideBandWidth = 30))

        assertEquals(off, decodeGameOverrides(encodeGameOverrides(off)))
        assertEquals(width, decodeGameOverrides(encodeGameOverrides(width)))
    }

    @Test
    fun `game overrides without bands lines follow the console`() {
        val decoded = decodeGameOverrides("v1\nd\tfilter\tcrt")

        assertNull(decoded.display.sideBands)
        assertNull(decoded.display.sideBandWidth)
    }

    @Test
    fun `a game band width out of range is brought to the limit and an unreadable one is ignored`() {
        val decoded = decodeGameOverrides("v1\nd\tbandWidth\t3\nd\tbands\tmaybe")
        val wide = decodeGameOverrides("v1\nd\tbandWidth\t99")
        val text = decodeGameOverrides("v1\nd\tbandWidth\twide")

        assertEquals(5, decoded.display.sideBandWidth)
        assertNull(decoded.display.sideBands)
        assertEquals(30, wide.display.sideBandWidth)
        assertNull(text.display.sideBandWidth)
    }

    @Test
    fun `a game decides the bands and the width, and a null field follows the console`() {
        val console = DisplaySettings.DEFAULT.copy(sideBands = true, sideBandWidth = 10)

        assertEquals(console, DisplayOverrides.NONE.over(console))
        assertEquals(
            false,
            DisplayOverrides.NONE
                .copy(sideBands = false)
                .over(console)
                .sideBands,
        )
        assertEquals(
            10,
            DisplayOverrides.NONE
                .copy(sideBands = false)
                .over(console)
                .sideBandWidth,
        )
        assertEquals(
            25,
            DisplayOverrides.NONE
                .copy(sideBandWidth = 25)
                .over(console)
                .sideBandWidth,
        )
        assertEquals(
            true,
            DisplayOverrides.NONE
                .copy(sideBandWidth = 25)
                .over(console)
                .sideBands,
        )
    }

    @Test
    fun `game overrides keep the position through the codec`() {
        val top = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(picturePosition = PicturePosition.Top))

        assertEquals(top, decodeGameOverrides(encodeGameOverrides(top)))
        assertEquals("v1\nd\tposition\ttop", encodeGameOverrides(top))
    }

    @Test
    fun `an unknown game position follows the console and keeps the other fields`() {
        val decoded = decodeGameOverrides("v1\nd\tposition\tmiddle\nd\tfilter\tcrt")

        assertNull(decoded.display.picturePosition)
        assertEquals(Filter.Crt, decoded.display.filter)
    }

    @Test
    fun `a game position wins over the console one and a null follows it`() {
        val console = DisplaySettings.DEFAULT.copy(picturePosition = PicturePosition.Top)

        assertEquals(PicturePosition.Top, DisplayOverrides.NONE.over(console).picturePosition)
        assertEquals(
            PicturePosition.Bottom,
            DisplayOverrides.NONE
                .copy(picturePosition = PicturePosition.Bottom)
                .over(console)
                .picturePosition,
        )
    }

    @Test
    fun `a tilt setting is stored only when it is not the default`() {
        val tilted = GameOverrides(emptyMap(), DisplayOverrides.NONE, TiltSetting(TiltControl.LEFT_STICK, 35))
        assertEquals("v1\nt\tcontrol\tleftStick\nt\tangle\t35", encodeGameOverrides(tilted))
        assertEquals(tilted, decodeGameOverrides(encodeGameOverrides(tilted)))
        assertEquals("v1", encodeGameOverrides(GameOverrides.NONE))
        val onlyAngle = GameOverrides(emptyMap(), DisplayOverrides.NONE, TiltSetting(TiltControl.OFF, 10))
        assertEquals("v1\nt\tangle\t10", encodeGameOverrides(onlyAngle))
        assertEquals(onlyAngle, decodeGameOverrides(encodeGameOverrides(onlyAngle)))
    }

    @Test
    fun `an unknown tilt control or an unreadable angle reads back as the default`() {
        val decoded = decodeGameOverrides("v1\nt\tcontrol\ttwist\nt\tangle\tabc")
        assertEquals(TiltSetting.OFF, decoded.tilt)
    }

    @Test
    fun `a tilt angle off the grid is limited and snapped`() {
        assertEquals(45, decodeGameOverrides("v1\nt\tangle\t90").tilt.angle)
        assertEquals(5, decodeGameOverrides("v1\nt\tangle\t-3").tilt.angle)
        assertEquals(25, decodeGameOverrides("v1\nt\tangle\t23").tilt.angle)
    }
}
