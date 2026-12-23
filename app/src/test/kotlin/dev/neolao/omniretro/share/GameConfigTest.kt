package dev.neolao.omniretro.share

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOrientationOverride
import dev.neolao.omniretro.options.DsOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.options.TiltSetting
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val DEVICE = MadeOn("Pixel 7", "Google", "14", "0.1.0")
private val OVERRIDES =
    GameOverrides(
        mapOf("color" to "GBC", "bios" to "ON"),
        DisplayOverrides(
            Filter.Lcd,
            null,
            null,
            AspectRatio.FourThree,
            true,
            DsOverrides.NONE,
            true,
            22,
            null,
            ConsoleHeld.HORIZONTALLY,
        ),
    )
private val CONFIG = GameConfig("gba", "mgba", "Super Game", "gba:0badc0de", DEVICE, OVERRIDES)

class GameConfigTest {
    @Test
    fun `a config read back from its text is the same config`() {
        assertEquals(CONFIG, decodeConfig(encodeConfig(CONFIG)))
    }

    @Test
    fun `the text names the format, the version, the game and the phone`() {
        val json = JSONObject(encodeConfig(CONFIG))
        assertEquals("omniretro-game-config", json.getString("format"))
        assertEquals(1, json.getInt("version"))
        assertEquals("gba", json.getString("system"))
        assertEquals("mgba", json.getString("core"))
        assertEquals("gba:0badc0de", json.getJSONObject("game").getString("key"))
        assertEquals("Super Game", json.getJSONObject("game").getString("name"))
        assertEquals("Pixel 7", json.getJSONObject("made_on").getString("model"))
        assertEquals("Google", json.getJSONObject("made_on").getString("manufacturer"))
        assertEquals("14", json.getJSONObject("made_on").getString("android"))
        assertEquals("0.1.0", json.getJSONObject("made_on").getString("omniretro"))
        assertEquals("GBC", json.getJSONObject("core_options").getString("color"))
    }

    @Test
    fun `only the overridden display fields are written`() {
        val display = JSONObject(encodeConfig(CONFIG)).getJSONObject("display")
        assertEquals("lcd", display.getString("filter"))
        assertEquals("4:3", display.getString("aspect"))
        assertTrue(display.getBoolean("integer"))
        assertFalse(display.has("hd"))
        assertFalse(display.has("hdQuality"))
        assertTrue(display.getBoolean("sideBands"))
        assertEquals(22, display.getInt("sideBandWidth"))
    }

    @Test
    fun `a game without overrides still exports empty sections`() {
        val config = CONFIG.copy(overrides = GameOverrides.NONE)
        val json = JSONObject(encodeConfig(config))
        assertEquals(0, json.getJSONObject("core_options").length())
        assertEquals(0, json.getJSONObject("display").length())
        assertEquals(config, decodeConfig(encodeConfig(config)))
    }

    @Test
    fun `touch layout and gamepad bindings are not in the text`() {
        val keys = JSONObject(encodeConfig(CONFIG)).keys().asSequence().toSet()
        assertEquals(setOf("format", "version", "system", "core", "game", "made_on", "core_options", "display"), keys)
    }

    @Test
    fun `text that is not a config is refused`() {
        assertNull(decodeConfig("not json at all"))
        assertNull(decodeConfig(""))
        assertNull(decodeConfig("[1, 2]"))
        assertNull(decodeConfig("{}"))
    }

    @Test
    fun `another format name is refused`() {
        assertNull(decodeConfig(changed { it.put("format", "something-else") }))
    }

    @Test
    fun `a newer version is refused`() {
        assertNull(decodeConfig(changed { it.put("version", 2) }))
    }

    @Test
    fun `a field of the wrong type is refused`() {
        assertNull(decodeConfig(changed { it.put("system", 5) }))
        assertNull(decodeConfig(changed { it.put("core_options", JSONObject().put("color", 3)) }))
        assertNull(decodeConfig(changed { it.put("display", JSONObject().put("hd", "yes")) }))
        assertNull(decodeConfig(changed { it.put("game", "Super Game") }))
        assertNull(decodeConfig(changed { it.remove("made_on") }))
    }

    @Test
    fun `an unknown display id is ignored and the rest is read`() {
        val config =
            decodeConfig(changed { it.put("display", JSONObject().put("filter", "plasma").put("integer", true)) })
        assertNotNull(config)
        assertEquals(
            DisplayOverrides(
                null,
                null,
                null,
                null,
                true,
                DsOverrides.NONE,
                null,
                null,
                null,
                ConsoleHeld.HORIZONTALLY,
            ),
            config?.overrides?.display,
        )
    }

    @Test
    fun `a deeply nested text is refused`() {
        assertNull(decodeConfig("[".repeat(500_000)))
        assertNull(decodeConfig("{\"a\":".repeat(500_000)))
        val deep = "[".repeat(20) + "]".repeat(20)
        val text = encodeConfig(CONFIG).replaceFirst("{", "{\"extra\": $deep,")
        assertNull(decodeConfig(text))
    }

    @Test
    fun `brackets inside strings do not count as nesting`() {
        val json = JSONObject(encodeConfig(CONFIG))
        json.getJSONObject("game").put("name", "[[[[[[[[[[[[[[[[ \\\" ]]]]]]]]]]]]")
        assertNotNull(decodeConfig(json.toString()))
    }

    @Test
    fun `a long multibyte name gives a file name of at most 255 bytes without a split character`() {
        val name = exportFileName("é".repeat(200) + "😀".repeat(50))
        assertTrue(name.toByteArray(Charsets.UTF_8).size <= 255)
        assertTrue(name.endsWith(".omniretro.json"))
        assertFalse(name.contains('\uFFFD'))
        assertFalse(name.dropLast(15).last().isHighSurrogate())
    }

    @Test
    fun `the file name is the game name with the config extension and no path character`() {
        assertEquals("Super Game.omniretro.json", exportFileName("Super Game"))
        assertEquals("a_b_c.omniretro.json", exportFileName("a/b:c"))
        assertEquals("game.omniretro.json", exportFileName("  "))
    }

    private fun changed(edit: (JSONObject) -> Unit): String {
        val json = JSONObject(encodeConfig(CONFIG))
        edit(json)
        return json.toString()
    }

    @Test
    fun `the Nintendo DS screens of a game are written only when overridden and read back`() {
        val ds =
            DsOverrides(
                portrait = DsOrientationOverride(DsLayout.HYBRID, true),
                landscape = DsOrientationOverride(DsLayout.SIDE_BY_SIDE, null),
                hybridRatio = DsHybridRatio.THIRD,
                gap = DsGap.SMALL,
            )
        val config = CONFIG.copy(overrides = GameOverrides(emptyMap(), DisplayOverrides.NONE.copy(ds = ds)))
        val display = JSONObject(encodeConfig(config)).getJSONObject("display")
        assertEquals("hybrid", display.getString("dsLayoutPortrait"))
        assertEquals("side-by-side", display.getString("dsLayoutLandscape"))
        assertTrue(display.getBoolean("dsSwapPortrait"))
        assertFalse(display.has("dsSwapLandscape"))
        assertEquals("3", display.getString("dsHybrid"))
        assertEquals("16", display.getString("dsGap"))
        assertEquals(config, decodeConfig(encodeConfig(config)))
        assertFalse(JSONObject(encodeConfig(CONFIG)).getJSONObject("display").has("dsLayoutPortrait"))
    }

    @Test
    fun `an unknown Nintendo DS id is ignored and a swap of the wrong type is refused`() {
        val unknown =
            decodeConfig(
                changed {
                    it.put(
                        "display",
                        JSONObject().put("dsLayoutPortrait", "grid").put("dsSwapLandscape", true).put("dsGap", "wide"),
                    )
                },
            )
        val ds = DsOverrides.NONE.copy(landscape = DsOrientationOverride(null, true))
        assertEquals(DisplayOverrides.NONE.copy(ds = ds), unknown?.overrides?.display)
        assertNull(decodeConfig(changed { it.put("display", JSONObject().put("dsSwapPortrait", "yes")) }))
        assertNull(decodeConfig(changed { it.put("display", JSONObject().put("dsSwap", "yes")) }))
    }

    @Test
    fun `a config with the legacy layout and swap overrides both orientations`() {
        val legacy =
            decodeConfig(changed { it.put("display", JSONObject().put("dsLayout", "stacked").put("dsSwap", true)) })
        val both = DsOrientationOverride(DsLayout.STACKED, true)
        assertEquals(DsOverrides(both, both, null, null), legacy?.overrides?.display?.ds)
    }

    @Test
    fun `a config with the automatic layout follows the console and keeps the legacy swap`() {
        val legacy =
            decodeConfig(changed { it.put("display", JSONObject().put("dsLayout", "automatic").put("dsSwap", true)) })
        val both = DsOrientationOverride(null, true)
        assertEquals(DsOverrides(both, both, null, null), legacy?.overrides?.display?.ds)
    }

    @Test
    fun `the new fields win over the legacy ones in a config`() {
        val mixed =
            decodeConfig(
                changed {
                    it.put("display", JSONObject().put("dsLayout", "stacked").put("dsLayoutLandscape", "hybrid"))
                },
            )
        val ds = mixed?.overrides?.display?.ds
        assertEquals(DsLayout.STACKED, ds?.portrait?.layout)
        assertEquals(DsLayout.HYBRID, ds?.landscape?.layout)
    }

    @Test
    fun `a config without bands follows the console`() {
        val config = decodeConfig(changed { it.put("display", JSONObject().put("filter", "crt")) })

        assertNull(config?.overrides?.display?.sideBands)
        assertNull(config?.overrides?.display?.sideBandWidth)
    }

    @Test
    fun `a band width out of range is brought to the limit`() {
        val narrow = decodeConfig(changed { it.put("display", JSONObject().put("sideBandWidth", 3)) })
        val wide = decodeConfig(changed { it.put("display", JSONObject().put("sideBandWidth", 99)) })

        assertEquals(5, narrow?.overrides?.display?.sideBandWidth)
        assertEquals(30, wide?.overrides?.display?.sideBandWidth)
    }

    @Test
    fun `a band of the wrong type is ignored and the other display fields are kept`() {
        val display = JSONObject().put("sideBands", "yes").put("sideBandWidth", "wide").put("filter", "crt")
        val config = decodeConfig(changed { it.put("display", display) })

        assertNotNull(config)
        assertNull(config?.overrides?.display?.sideBands)
        assertNull(config?.overrides?.display?.sideBandWidth)
        assertEquals(Filter.Crt, config?.overrides?.display?.filter)
    }

    @Test
    fun `a config keeps the position`() {
        val display = DisplayOverrides.NONE.copy(picturePosition = PicturePosition.Top)
        val config = CONFIG.copy(overrides = CONFIG.overrides.copy(display = display))

        assertEquals("top", JSONObject(encodeConfig(config)).getJSONObject("display").getString("picturePosition"))
        assertEquals(PicturePosition.Top, decodeConfig(encodeConfig(config))?.overrides?.display?.picturePosition)
    }

    @Test
    fun `an unknown or mistyped position is ignored and the other display fields are kept`() {
        val unknown = JSONObject().put("picturePosition", "middle").put("filter", "crt")
        val mistyped = JSONObject().put("picturePosition", 3).put("filter", "crt")

        for (display in listOf(unknown, mistyped)) {
            val config = decodeConfig(changed { it.put("display", display) })

            assertNull(config?.overrides?.display?.picturePosition)
            assertEquals(Filter.Crt, config?.overrides?.display?.filter)
        }
    }

    @Test
    fun `a config keeps a game held vertically and writes nothing for a horizontal one`() {
        val vertical = DisplayOverrides.NONE.copy(consoleHeld = ConsoleHeld.VERTICALLY)
        val config = CONFIG.copy(overrides = CONFIG.overrides.copy(display = vertical))

        assertEquals("vertically", JSONObject(encodeConfig(config)).getJSONObject("display").getString("consoleHeld"))
        assertEquals(ConsoleHeld.VERTICALLY, decodeConfig(encodeConfig(config))?.overrides?.display?.consoleHeld)
        assertFalse(JSONObject(encodeConfig(CONFIG)).getJSONObject("display").has("consoleHeld"))
    }

    @Test
    fun `a config without the way the console is held, or with an unknown one, reads horizontally`() {
        val unknown = JSONObject().put("consoleHeld", "sideways").put("filter", "crt")

        assertEquals(
            ConsoleHeld.HORIZONTALLY,
            decodeConfig(
                changed {
                    it.put("display", JSONObject())
                },
            )?.overrides?.display?.consoleHeld,
        )
        val config = decodeConfig(changed { it.put("display", unknown) })
        assertEquals(ConsoleHeld.HORIZONTALLY, config?.overrides?.display?.consoleHeld)
        assertEquals(Filter.Crt, config?.overrides?.display?.filter)
    }

    @Test
    fun `a tilt setting survives the text and is absent when it is the default`() {
        val tilted = CONFIG.copy(overrides = OVERRIDES.copy(tilt = TiltSetting(TiltControl.DPAD, 30)))
        val json = JSONObject(encodeConfig(tilted))
        assertEquals("dpad", json.getJSONObject("tilt").getString("control"))
        assertEquals(30, json.getJSONObject("tilt").getInt("angle"))
        assertEquals(tilted, decodeConfig(encodeConfig(tilted)))
        assertFalse(JSONObject(encodeConfig(CONFIG)).has("tilt"))
    }

    @Test
    fun `a config without the tilt key reads the default tilt`() {
        val json = JSONObject(encodeConfig(CONFIG))
        json.remove("tilt")
        assertEquals(TiltSetting.OFF, decodeConfig(json.toString())?.overrides?.tilt)
    }

    @Test
    fun `a tilt with an unknown control or an angle of the wrong type reads the default`() {
        val json = JSONObject(encodeConfig(CONFIG))
        json.put("tilt", JSONObject().put("control", "twist").put("angle", "big"))
        assertEquals(TiltSetting.OFF, decodeConfig(json.toString())?.overrides?.tilt)
    }

    @Test
    fun `an adapter survives the text and is absent when none`() {
        val adapted = CONFIG.copy(system = "md", overrides = OVERRIDES.copy(multitap = Multitap.FOUR_WAY_PLAY))
        val json = JSONObject(encodeConfig(adapted))

        assertEquals("fourWayPlay", json.getString("multitap"))
        assertEquals(adapted, decodeConfig(encodeConfig(adapted)))
        assertFalse(JSONObject(encodeConfig(CONFIG)).has("multitap"))
    }

    @Test
    fun `a config without the multitap key or with an unknown one reads none`() {
        val json = JSONObject(encodeConfig(CONFIG))
        assertEquals(Multitap.NONE, decodeConfig(json.toString())?.overrides?.multitap)
        json.put("multitap", "laser")
        assertEquals(Multitap.NONE, decodeConfig(json.toString())?.overrides?.multitap)
        json.put("multitap", 3)
        assertEquals(Multitap.NONE, decodeConfig(json.toString())?.overrides?.multitap)
    }
}
