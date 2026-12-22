package dev.neolao.omniretro.settings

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
import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.writeSave
import dev.neolao.omniretro.share.GameConfig
import dev.neolao.omniretro.share.MadeOn
import dev.neolao.omniretro.share.decodeConfig
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

private val DEVICE = MadeOn("Pixel 7", "Google", "14", "0.1.0")
private val GAME = GameId("gba", "gba:0badc0de", "Super Game (EU).gba", "Super Game", "mgba")
private val OVERRIDES =
    GameOverrides(
        mapOf("color" to "GBC"),
        DisplayOverrides(
            Filter.Lcd,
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
    )
private val DISPLAY = DisplaySettings.DEFAULT.copy(filter = Filter.Crt, aspect = AspectRatio.FourThree)

private class BrokenFolder : Folder {
    private fun fail(): Nothing = throw IOException("unreachable")

    override fun find(name: String): Entry? = fail()

    override fun names(): List<String> = fail()

    override fun entries(): List<Entry> = fail()

    override fun folders(): Map<String, Folder> = fail()

    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? = fail()

    override fun create(name: String): Entry = fail()

    override fun rename(
        entry: Entry,
        name: String,
    ): String = fail()

    override fun delete(entry: Entry) = fail()

    override fun read(entry: Entry): ByteArray = fail()

    override fun writeSynced(
        entry: Entry,
        bytes: ByteArray,
    ) = fail()
}

class ConfigStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val root by lazy { FileFolder(tmp.root) }

    private fun store(folder: Folder? = root) = FolderConfigStore(folder, DEVICE)

    private fun <T> ready(result: ConfigResult<T>): T {
        assertTrue("expected Ready but was $result", result is ConfigResult.Ready)
        return (result as ConfigResult.Ready).value
    }

    private fun text(path: String) = tmp.root.resolve(path).readText()

    @Test
    fun `a system file holds the option values and the display, pretty printed`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            ready(store.setSystemDisplay("gba", DISPLAY))
            assertEquals(mapOf("region" to "pal"), ready(store.systemValues("gba")))
            assertEquals(DISPLAY, ready(store.systemDisplay("gba")))
            val json = JSONObject(text("systems/gba.json"))
            assertEquals("omniretro-system-config", json.getString("format"))
            assertEquals("crt", json.getJSONObject("display").getString("filter"))
            assertTrue(text("systems/gba.json").contains("\n  "))
        }

    @Test
    fun `a null value takes a system option back to the core default`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            ready(store.setSystemValue("gba", "region", null))
            assertEquals(emptyMap<String, String>(), ready(store.systemValues("gba")))
        }

    @Test
    fun `nothing stored reads as defaults and creates nothing`() =
        runBlocking {
            val store = store()
            assertEquals(emptyMap<String, String>(), ready(store.systemValues("gba")))
            assertEquals(DisplaySettings.DEFAULT, ready(store.systemDisplay("gba")))
            assertEquals(GameOverrides.NONE, ready(store.game(GAME)))
            assertEquals(emptyList<String>(), tmp.root.list()!!.toList())
        }

    @Test
    fun `a game file is the shared game config named after the rom file without its extension`() =
        runBlocking {
            val store = store()
            ready(store.changeGame(GAME) { OVERRIDES })
            val expected = GameConfig("gba", "mgba", "Super Game", "gba:0badc0de", DEVICE, OVERRIDES)
            assertEquals(expected, decodeConfig(text("games/gba/Super Game (EU).json")))
            assertEquals(OVERRIDES, ready(store.game(GAME)))
        }

    @Test
    fun `resetting a game removes its file`() =
        runBlocking {
            val store = store()
            ready(store.changeGame(GAME) { OVERRIDES })
            ready(store.resetGame(GAME))
            assertFalse(tmp.root.resolve("games/gba/Super Game (EU).json").exists())
            assertEquals(GameOverrides.NONE, ready(store.game(GAME)))
        }

    @Test
    fun `conflict copies and scratch files are ignored`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            val dir = tmp.root.resolve("systems")
            dir
                .resolve(
                    "gba.sync-conflict-20260101-000000-ABCDEFG.json",
                ).writeText(text("systems/gba.json").replace("pal", "ntsc"))
            dir.resolve(".syncthing.gba.json.tmp").writeText("{")
            assertEquals(mapOf("region" to "pal"), ready(store.systemValues("gba")))
        }

    @Test
    fun `a conflict copy alone does not make a file`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            val dir = tmp.root.resolve("systems")
            dir.resolve("gba.json").renameTo(dir.resolve("nes.sync-conflict-20260101-000000-ABCDEFG.json"))
            assertEquals(emptyMap<String, String>(), ready(store.systemValues("nes")))
        }

    @Test
    fun `a corrupt file reads as empty and a change replaces it`() =
        runBlocking {
            val store = store()
            tmp.root.resolve("systems").mkdirs()
            tmp.root.resolve("systems/gba.json").writeText("not json")
            tmp.root.resolve("games/gba").mkdirs()
            tmp.root.resolve("games/gba/Super Game (EU).json").writeText("{\"format\":\"other\"}")
            assertEquals(emptyMap<String, String>(), ready(store.systemValues("gba")))
            assertEquals(DisplaySettings.DEFAULT, ready(store.systemDisplay("gba")))
            assertEquals(GameOverrides.NONE, ready(store.game(GAME)))
            ready(store.setSystemValue("gba", "region", "pal"))
            assertEquals(mapOf("region" to "pal"), ready(store.systemValues("gba")))
        }

    @Test
    fun `a file changed by another device is what the next read returns`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            val other = text("systems/gba.json").replace("pal", "ntsc")
            writeSave(root.subfolder("systems", false)!!, "gba.json", other.toByteArray())
            assertEquals(mapOf("region" to "ntsc"), ready(store.systemValues("gba")))
        }

    @Test
    fun `a folder that cannot be used gives Unreachable for every operation`() =
        runBlocking {
            for (folder in listOf(BrokenFolder(), null)) {
                val store = store(folder)
                assertTrue(store.systemValues("gba") is ConfigResult.Unreachable)
                assertTrue(store.setSystemValue("gba", "k", "v") is ConfigResult.Unreachable)
                assertTrue(store.systemDisplay("gba") is ConfigResult.Unreachable)
                assertTrue(store.setSystemDisplay("gba", DISPLAY) is ConfigResult.Unreachable)
                assertTrue(store.game(GAME) is ConfigResult.Unreachable)
                assertTrue(store.changeGame(GAME) { OVERRIDES } is ConfigResult.Unreachable)
                assertTrue(store.resetGame(GAME) is ConfigResult.Unreachable)
                assertTrue(
                    store.adopt(
                        LocalConfig(mapOf("gba" to SystemConfig(mapOf("k" to "v"), null)), emptyList()),
                    ) is ConfigResult.Unreachable,
                )
            }
            assertEquals(emptyList<String>(), tmp.root.list()!!.toList())
        }

    @Test
    fun `the first choice keeps the folder files and copies the local data the folder lacks`() =
        runBlocking {
            val store = store()
            ready(store.setSystemValue("gba", "region", "pal"))
            ready(store.changeGame(GAME) { OVERRIDES })
            val other = GameId("nes", "nes:1", "Mario.nes", "Mario", "fceumm")
            val local =
                LocalConfig(
                    systems =
                        mapOf(
                            "gba" to SystemConfig(mapOf("region" to "local"), null),
                            "nes" to SystemConfig(mapOf("overscan" to "on"), DISPLAY),
                            "snes" to SystemConfig(emptyMap(), null),
                        ),
                    games =
                        listOf(
                            LocalGame(GAME, GameOverrides(mapOf("color" to "local"), DisplayOverrides.NONE)),
                            LocalGame(other, OVERRIDES),
                        ),
                )
            assertEquals(2, ready(store.adopt(local)))
            assertEquals(mapOf("region" to "pal"), ready(store.systemValues("gba")))
            assertEquals(mapOf("overscan" to "on"), ready(store.systemValues("nes")))
            assertEquals(DISPLAY, ready(store.systemDisplay("nes")))
            assertEquals(OVERRIDES, ready(store.game(GAME)))
            assertEquals(OVERRIDES, ready(store.game(other)))
            assertFalse(tmp.root.resolve("systems/snes.json").exists())
        }

    @Test
    fun `characters a provider may rename become underscores in the file key`() {
        val id = GameId("gba", "gba:1", "A:B*C?D\"E<F>G|H\u0001I/J\\K.gba", "A", "mgba")
        assertEquals(ConfigKey("gba", "A_B_C_D_E_F_G_H_I_J_K"), gameKey(id))
    }

    @Test
    fun `only the first choice of a config folder copies the local data`() {
        assertEquals(ConfigChoice.First, configChoiceOf(FolderChoice.Chosen, null))
        assertEquals(ConfigChoice.Replaced, configChoiceOf(FolderChoice.Chosen, "content://a"))
        assertEquals(ConfigChoice.Replaced, configChoiceOf(FolderChoice.Chosen, "content://same"))
        assertEquals(ConfigChoice.Refused, configChoiceOf(FolderChoice.Refused, null))
    }

    @Test
    fun `the copy plan leaves out what the folder has, even when its file is unreadable`() {
        val local =
            LocalConfig(
                mapOf("gba" to SystemConfig(mapOf("a" to "b"), null), "nes" to SystemConfig(mapOf("a" to "b"), null)),
                listOf(LocalGame(GAME, OVERRIDES)),
            )
        val plan = copyPlan(setOf(ConfigKey("gba", null), ConfigKey("gba", "Super Game (EU)")), local)
        assertEquals(setOf("nes"), plan.systems.keys)
        assertEquals(emptyList<LocalGame>(), plan.games)
    }

    @Test
    fun `the local store reads and writes the settings file and the display functions`() =
        runBlocking {
            val file = SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() }
            var shown = DisplaySettings.DEFAULT
            val local = LocalConfigStore(CoreOptionsStore(file), { shown }, { _, value -> shown = value })
            ready(local.setSystemValue("gba", "region", "pal"))
            ready(local.setSystemDisplay("gba", DISPLAY))
            ready(local.changeGame(GAME) { OVERRIDES })
            assertEquals(mapOf("region" to "pal"), ready(local.systemValues("gba")))
            assertEquals(DISPLAY, ready(local.systemDisplay("gba")))
            assertEquals(OVERRIDES, ready(local.game(GAME)))
            assertNotNull(file.get("game_overrides_v1_gba:0badc0de"))
            ready(local.resetGame(GAME))
            assertEquals(GameOverrides.NONE, ready(local.game(GAME)))
        }

    @Test
    fun `nothing stored reads a television as 4 to 3 and a stored display wins`() =
        runBlocking {
            val store = store()
            assertEquals(AspectRatio.FourThree, ready(store.systemDisplay("snes")).aspect)
            assertEquals(AspectRatio.Original, ready(store.systemDisplay("gb")).aspect)
            val original = DisplaySettings.DEFAULT.copy(aspect = AspectRatio.Original)
            ready(store.setSystemDisplay("snes", original))
            assertEquals(original, ready(store.systemDisplay("snes")))
        }

    @Test
    fun `the Nintendo DS screens of a system survive its file`() =
        runBlocking {
            val store = store()
            val screens =
                DsScreensSetting(
                    portrait = DsOrientationSetting(DsLayout.HYBRID, true),
                    landscape = DsOrientationSetting(DsLayout.ONE_SCREEN, false),
                    hybridRatio = DsHybridRatio.THIRD,
                    gap = DsGap.MEDIUM,
                )
            ready(store.setSystemDisplay("nds", DISPLAY.copy(dsScreens = screens)))
            assertEquals(screens, ready(store.systemDisplay("nds")).dsScreens)
            val json = JSONObject(text("systems/nds.json")).getJSONObject("display")
            assertEquals("hybrid", json.getString("dsLayoutPortrait"))
            assertEquals("one-screen", json.getString("dsLayoutLandscape"))
            assertTrue(json.getBoolean("dsSwapPortrait"))
            assertEquals("3", json.getString("dsHybrid"))
            assertEquals("32", json.getString("dsGap"))
            assertFalse(json.has("dsLayout"))
            assertFalse(json.has("dsSwap"))
        }

    @Test
    fun `an unknown Nintendo DS id in a system file reads as the default of its field`() =
        runBlocking {
            val store = store()
            ready(store.setSystemDisplay("nds", DISPLAY))
            val file = tmp.root.resolve("systems/nds.json")
            val json = JSONObject(file.readText())
            json
                .getJSONObject("display")
                .put("dsLayoutPortrait", "grid")
                .put("dsLayoutLandscape", "hybrid")
                .put("dsHybrid", "9")
                .put("dsGap", "wide")
            file.writeText(json.toString())
            val expected = DsScreensSetting.DEFAULT.copy(landscape = DsOrientationSetting(DsLayout.HYBRID, false))
            assertEquals(expected, ready(store.systemDisplay("nds")).dsScreens)
        }

    @Test
    fun `a system file written with the automatic layout reads stacked in portrait and side by side in landscape`() =
        runBlocking {
            val store = store()
            ready(store.setSystemDisplay("nds", DISPLAY.copy(aspect = AspectRatio.Stretch)))
            val file = tmp.root.resolve("systems/nds.json")
            val json = JSONObject(file.readText())
            json.getJSONObject("display").apply {
                remove("dsLayoutPortrait")
                remove("dsLayoutLandscape")
                remove("dsSwapPortrait")
                remove("dsSwapLandscape")
                remove("dsHybrid")
                remove("dsGap")
                put("dsLayout", "automatic")
                put("dsSwap", true)
            }
            file.writeText(json.toString())
            val display = ready(store.systemDisplay("nds"))
            assertEquals(AspectRatio.Stretch, display.aspect)
            assertEquals(
                DsScreensSetting.DEFAULT.copy(
                    portrait = DsOrientationSetting(DsLayout.STACKED, true),
                    landscape = DsOrientationSetting(DsLayout.SIDE_BY_SIDE, true),
                ),
                display.dsScreens,
            )
        }

    @Test
    fun `a system file written with one fixed layout reads it for both orientations`() =
        runBlocking {
            val store = store()
            ready(store.setSystemDisplay("nds", DISPLAY))
            val file = tmp.root.resolve("systems/nds.json")
            val json = JSONObject(file.readText())
            json.getJSONObject("display").apply {
                remove("dsLayoutPortrait")
                remove("dsLayoutLandscape")
                remove("dsSwapPortrait")
                remove("dsSwapLandscape")
                put("dsLayout", "one-screen")
                put("dsSwap", false)
            }
            file.writeText(json.toString())
            val both = DsOrientationSetting(DsLayout.ONE_SCREEN, false)
            assertEquals(
                DsScreensSetting.DEFAULT.copy(portrait = both, landscape = both),
                ready(store.systemDisplay("nds")).dsScreens,
            )
        }

    @Test
    fun `a system file whose screen swap is not a flag reads as the default display`() =
        runBlocking {
            val store = store()
            ready(store.setSystemDisplay("nds", DISPLAY.copy(aspect = AspectRatio.Stretch)))
            val file = tmp.root.resolve("systems/nds.json")
            val json = JSONObject(file.readText())
            json.getJSONObject("display").put("dsSwapLandscape", "yes")
            file.writeText(json.toString())
            assertEquals(AspectRatio.Original, ready(store.systemDisplay("nds")).aspect)
        }

    @Test
    fun `a system file keeps the bands and their width`() {
        val display = DISPLAY.copy(sideBands = true, sideBandWidth = 22)
        val json = JSONObject(encodeSystemConfig("gba", SystemConfig(emptyMap(), display))).getJSONObject("display")

        assertTrue(json.getBoolean("sideBands"))
        assertEquals(22, json.getInt("sideBandWidth"))
        assertEquals(
            display,
            decodeSystemConfig("gba", encodeSystemConfig("gba", SystemConfig(emptyMap(), display)))?.display,
        )
    }

    @Test
    fun `an older system file without bands reads them off at 15 percent`() {
        val text = withDisplay(JSONObject().put("filter", "crt"))

        val display = decodeSystemConfig("gba", text)?.display

        assertEquals(DisplaySettings.DEFAULT.copy(filter = Filter.Crt), display)
    }

    @Test
    fun `a band width out of range in a system file is brought to the limit`() {
        assertEquals(
            5,
            decodeSystemConfig("gba", withDisplay(JSONObject().put("sideBandWidth", 3)))?.display?.sideBandWidth,
        )
        assertEquals(
            30,
            decodeSystemConfig("gba", withDisplay(JSONObject().put("sideBandWidth", 99)))?.display?.sideBandWidth,
        )
    }

    @Test
    fun `bands of the wrong type in a system file fall back and keep the other display fields`() {
        val display =
            JSONObject()
                .put(
                    "sideBands",
                    "yes",
                ).put("sideBandWidth", "wide")
                .put("filter", "crt")
                .put("aspect", "4:3")

        val decoded = decodeSystemConfig("gba", withDisplay(display))?.display

        assertEquals(DisplaySettings.DEFAULT.copy(filter = Filter.Crt, aspect = AspectRatio.FourThree), decoded)
    }

    private fun withDisplay(display: JSONObject): String =
        JSONObject(encodeSystemConfig("gba", SystemConfig(emptyMap(), null))).put("display", display).toString()

    @Test
    fun `a system file keeps the position`() {
        val display = DISPLAY.copy(picturePosition = PicturePosition.Bottom)
        val text = encodeSystemConfig("gba", SystemConfig(emptyMap(), display))

        assertEquals("bottom", JSONObject(text).getJSONObject("display").getString("picturePosition"))
        assertEquals(display, decodeSystemConfig("gba", text)?.display)
    }

    @Test
    fun `an unknown or mistyped position in a system file is centred and keeps the other display fields`() {
        val unknown = JSONObject().put("picturePosition", "middle").put("filter", "crt")
        val mistyped = JSONObject().put("picturePosition", 3).put("filter", "crt")

        assertEquals(
            DisplaySettings.DEFAULT.copy(filter = Filter.Crt),
            decodeSystemConfig("gba", withDisplay(unknown))?.display,
        )
        assertEquals(
            DisplaySettings.DEFAULT.copy(filter = Filter.Crt),
            decodeSystemConfig("gba", withDisplay(mistyped))?.display,
        )
    }
}
