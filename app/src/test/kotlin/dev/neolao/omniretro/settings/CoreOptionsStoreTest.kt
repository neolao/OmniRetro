package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.GameOverrides
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CoreOptionsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val file by lazy { SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() } }

    private val region = CoreOption("region", "Region", listOf("auto", "pal"), "auto")

    @Test
    fun `nothing stored reads as empty`() {
        val store = CoreOptionsStore(file)
        assertEquals(emptyList<CoreOption>(), store.catalog("mgba"))
        assertEquals(emptyMap<String, String>(), store.systemValues("gba"))
        assertEquals(GameOverrides.NONE, store.game("k"))
    }

    @Test
    fun `a saved catalog is read back per core`() {
        val store = CoreOptionsStore(file)
        store.saveCatalog("mgba", listOf(region))
        assertEquals(listOf(region), CoreOptionsStore(file).catalog("mgba"))
        assertEquals(emptyList<CoreOption>(), store.catalog("other"))
    }

    @Test
    fun `system values are set per key and a null value resets the key`() {
        val store = CoreOptionsStore(file)
        store.setSystemValue("gba", "region", "pal")
        store.setSystemValue("gba", "x", "1")
        store.setSystemValue("gba", "x", null)
        assertEquals(mapOf("region" to "pal"), store.systemValues("gba"))
        assertEquals(emptyMap<String, String>(), store.systemValues("nes"))
    }

    @Test
    fun `a corrupt stored value reads as empty and the next change replaces it`() {
        file.set("core_catalog_v1_mgba", "garbage")
        file.set("core_values_v1_gba", "garbage")
        file.set("game_overrides_v1_k", "garbage")
        val store = CoreOptionsStore(file)
        assertEquals(emptyList<CoreOption>(), store.catalog("mgba"))
        assertEquals(emptyMap<String, String>(), store.systemValues("gba"))
        assertEquals(GameOverrides.NONE, store.game("k"))
        store.setSystemValue("gba", "region", "pal")
        assertEquals(mapOf("region" to "pal"), store.systemValues("gba"))
    }

    @Test
    fun `game overrides change by read-modify-write and reset clears them`() {
        val store = CoreOptionsStore(file)
        store.changeGame("k") { it.copy(options = it.options + ("region" to "pal")) }
        store.changeGame("k") { it.copy(display = DisplayOverrides.NONE.copy(filter = Filter.Crt)) }
        val game = store.game("k")
        assertEquals(mapOf("region" to "pal"), game.options)
        assertEquals(Filter.Crt, game.display.filter)
        store.resetGame("k")
        assertEquals(GameOverrides.NONE, store.game("k"))
        assertEquals(GameOverrides.NONE, store.game("other"))
    }
}
