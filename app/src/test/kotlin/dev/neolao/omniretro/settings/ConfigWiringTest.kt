package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.defaultDisplayOf
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.share.MadeOn
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

private val DEVICE = MadeOn("Pixel 7", "Google", "14", "0.1.0")
private val CRT = DisplaySettings.DEFAULT.copy(filter = Filter.Crt)
private val OVERRIDES = GameOverrides(mapOf("color" to "GBC"), DisplayOverrides.NONE)
private val GAME = GameId("gba", "gba:0badc0de", "Super Game (EU).gba", "Super Game", "mgba")

private fun game(
    system: String,
    crc: Long,
    fileName: String,
    title: String,
) = Game(title, "folder", "sub/$fileName", fileName, system, crc)

class ConfigWiringTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val local by lazy {
        LocalConfigStore(
            CoreOptionsStore(SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() }),
            { DisplaySettings.DEFAULT },
            { _, _ -> },
        )
    }

    @Test
    fun `local config keeps a system display only when it differs from the default`() {
        val config =
            localConfigOf(
                systems = listOf("gba", "nes"),
                values = { emptyMap() },
                display = { if (it == "gba") CRT else defaultDisplayOf(it) },
                games = emptyList(),
                overridesOf = { GameOverrides.NONE },
                coreOf = { "mgba" },
            )
        assertEquals(mapOf("gba" to SystemConfig(emptyMap(), CRT)), config.systems)
    }

    @Test
    fun `local config keeps the core option values of a system and drops an empty system`() {
        val config =
            localConfigOf(
                systems = listOf("gba", "nes"),
                values = { if (it == "nes") mapOf("region" to "pal") else emptyMap() },
                display = { defaultDisplayOf(it) },
                games = emptyList(),
                overridesOf = { GameOverrides.NONE },
                coreOf = { "mgba" },
            )
        assertEquals(mapOf("nes" to SystemConfig(mapOf("region" to "pal"), null)), config.systems)
    }

    @Test
    fun `local config maps a game with overrides to its rom file name and skips the others`() {
        val withOverrides = game("gba", 0x0badc0de, "Super Game (EU).gba", "Super Game")
        val plain = game("gba", 1, "Plain.gba", "Plain")
        val config =
            localConfigOf(
                systems = emptyList(),
                values = { emptyMap() },
                display = { DisplaySettings.DEFAULT },
                games = listOf(withOverrides, plain),
                overridesOf = { if (it == "gba:0badc0de") OVERRIDES else GameOverrides.NONE },
                coreOf = { "mgba" },
            )
        assertEquals(listOf(LocalGame(GAME, OVERRIDES)), config.games)
    }

    @Test
    fun `local config lists a game once when the library holds it twice`() {
        val first = game("gba", 0x0badc0de, "Super Game (EU).gba", "Super Game")
        val second = first.copy(folderId = "other")
        val config =
            localConfigOf(emptyList(), {
                emptyMap()
            }, { DisplaySettings.DEFAULT }, listOf(first, second), { OVERRIDES }, { "mgba" })
        assertEquals(1, config.games.size)
    }

    @Test
    fun `app storage selects the local store`() {
        assertSame(local, configStoreOf(ConfigRoot.AppStorage, local, DEVICE))
    }

    @Test
    fun `a chosen folder selects a store that reads and writes the folder`() =
        runBlocking {
            val store = configStoreOf(ConfigRoot.Chosen(FileFolder(tmp.root), "Sync"), local, DEVICE)
            store.setSystemValue("gba", "region", "pal")
            assertTrue(tmp.root.resolve("systems/gba.json").exists())
        }

    @Test
    fun `an unavailable folder selects a store that is unreachable and never falls back to local`() =
        runBlocking {
            val store = configStoreOf(ConfigRoot.Unavailable, local, DEVICE)
            assertTrue(store.setSystemValue("gba", "region", "pal") is ConfigResult.Unreachable)
            assertEquals(ConfigResult.Ready(emptyMap<String, String>()), local.systemValues("gba"))
        }

    @Test
    fun `no stored folder resolves to app storage`() {
        assertSame(ConfigRoot.AppStorage, resolveConfigRoot(null, true) { error("not opened") })
    }

    @Test
    fun `a stored folder whose permission is gone is unavailable`() {
        assertSame(ConfigRoot.Unavailable, resolveConfigRoot("tree:x", false) { error("not opened") })
    }

    @Test
    fun `a stored folder that cannot be opened is unavailable`() {
        val root = resolveConfigRoot("tree:x", true) { throw IOException("gone") }
        assertSame(ConfigRoot.Unavailable, root)
    }

    @Test
    fun `a stored folder that opens is chosen`() {
        val chosen = ConfigRoot.Chosen(FileFolder(tmp.root), "Sync")
        assertSame(chosen, resolveConfigRoot("tree:x", true) { chosen })
    }

    @Test
    fun `game start reads the system values, the system display and the game overrides`() =
        runBlocking {
            local.setSystemValue("gba", "region", "pal")
            local.setSystemDisplay("gba", CRT)
            local.changeGame(GAME) { OVERRIDES }
            val start = loadGameStart(local, GAME)
            assertEquals(GameStart(mapOf("region" to "pal"), DisplaySettings.DEFAULT, OVERRIDES, true), start)
        }

    @Test
    fun `game start under an unreachable folder uses the defaults and says the folder is not reached`() =
        runBlocking {
            val start = loadGameStart(configStoreOf(ConfigRoot.Unavailable, local, DEVICE), GAME)
            assertEquals(GameStart(emptyMap(), DisplaySettings.DEFAULT, GameOverrides.NONE, false), start)
        }

    @Test
    fun `the local config copies a television display only when it differs from 4 to 3`() {
        val four = DisplaySettings.DEFAULT.copy(aspect = AspectRatio.FourThree)
        val original = DisplaySettings.DEFAULT
        val local =
            localConfigOf(
                listOf("snes", "gb"),
                { emptyMap() },
                { if (it == "snes") four else original },
                emptyList(),
                { GameOverrides.NONE },
                { null },
            )
        assertEquals(emptySet<String>(), local.systems.keys)
        val changed =
            localConfigOf(listOf("snes"), { emptyMap() }, { original }, emptyList(), { GameOverrides.NONE }, { null })
        assertEquals(setOf("snes"), changed.systems.keys)
    }

    @Test
    fun `game start of a television under an unreachable folder uses 4 to 3`() =
        runBlocking {
            val game = GAME.copy(system = "nes")
            val start = loadGameStart(configStoreOf(ConfigRoot.Unavailable, local, DEVICE), game)
            assertEquals(AspectRatio.FourThree, start.systemDisplay.aspect)
        }
}
