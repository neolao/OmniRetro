package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DsLastScreensTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun file() = SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() }

    @Test
    fun `a game never switched shows the top screen`() {
        assertEquals(DsScreen.TOP, DsLastScreens(file()).get("nds:0badc0de"))
    }

    @Test
    fun `the last screen of a game is read back by a new instance`() {
        val file = file()
        DsLastScreens(file).set("nds:0badc0de", DsScreen.BOTTOM)

        assertEquals(DsScreen.BOTTOM, DsLastScreens(file).get("nds:0badc0de"))
    }

    @Test
    fun `each game keeps its own last screen`() {
        val screens = DsLastScreens(file())
        screens.set("nds:00000001", DsScreen.BOTTOM)
        screens.set("nds:00000002", DsScreen.TOP)

        assertEquals(DsScreen.BOTTOM, screens.get("nds:00000001"))
        assertEquals(DsScreen.TOP, screens.get("nds:00000002"))
        assertEquals(DsScreen.TOP, screens.get("nds:00000003"))
    }

    @Test
    fun `a stored value that is not a screen reads as top`() {
        val file = file()
        file.set("ds_last_screen_nds:00000001", "left")

        assertEquals(DsScreen.TOP, DsLastScreens(file).get("nds:00000001"))
    }

    @Test
    fun `a write that fails is reported instead of thrown`() {
        val blocker = tmp.newFile("blocker")
        val file = SettingsFile(blocker.resolve("s.properties")) { emptyMap() }

        assertFalse(DsLastScreens(file).set("nds:00000001", DsScreen.BOTTOM))
    }

    @Test
    fun `a write that works is reported`() {
        assertTrue(DsLastScreens(file()).set("nds:00000001", DsScreen.BOTTOM))
    }
}
