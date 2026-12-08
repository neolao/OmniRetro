package dev.neolao.omniretro.display

import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.rom.GameSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun setting(
    layout: DsLayout,
    swap: Boolean = false,
) = DsScreensSetting(layout, swap)

class DsScreensTest {
    @Test
    fun `layout ids are the stored words`() {
        assertEquals(
            listOf("automatic", "stacked", "side-by-side", "one-screen"),
            DsLayout.entries.map { it.id },
        )
        assertEquals(DsLayout.SIDE_BY_SIDE, DsLayout.fromId("side-by-side"))
    }

    @Test
    fun `an unknown or missing layout id is not a layout`() {
        assertNull(DsLayout.fromId("grid"))
        assertNull(DsLayout.fromId(null))
    }

    @Test
    fun `automatic is stacked in portrait and side by side in landscape`() {
        assertEquals(
            DsView.Stacked(false),
            resolve(setting(DsLayout.AUTOMATIC), landscape = false, shown = DsScreen.TOP),
        )
        assertEquals(
            DsView.SideBySide(false),
            resolve(setting(DsLayout.AUTOMATIC), landscape = true, shown = DsScreen.TOP),
        )
    }

    @Test
    fun `a fixed layout ignores the orientation`() {
        for (landscape in listOf(false, true)) {
            assertEquals(DsView.Stacked(false), resolve(setting(DsLayout.STACKED), landscape, DsScreen.TOP))
            assertEquals(DsView.SideBySide(false), resolve(setting(DsLayout.SIDE_BY_SIDE), landscape, DsScreen.TOP))
        }
    }

    @Test
    fun `swap carries to the stacked and side by side views, also from automatic`() {
        assertEquals(DsView.Stacked(true), resolve(setting(DsLayout.STACKED, true), false, DsScreen.TOP))
        assertEquals(DsView.SideBySide(true), resolve(setting(DsLayout.AUTOMATIC, true), true, DsScreen.TOP))
    }

    @Test
    fun `one screen shows the screen asked for`() {
        assertEquals(
            DsView.OneScreen(DsScreen.BOTTOM),
            resolve(setting(DsLayout.ONE_SCREEN, true), false, DsScreen.BOTTOM),
        )
        assertEquals(DsView.OneScreen(DsScreen.TOP), resolve(setting(DsLayout.ONE_SCREEN), true, DsScreen.TOP))
    }

    @Test
    fun `each view tells the core its layout and one layout only`() {
        val count = "melonds_number_of_screen_layouts" to "1"
        assertEquals(mapOf(count, "melonds_screen_layout1" to "top-bottom"), coreOptions(DsView.Stacked(false)))
        assertEquals(mapOf(count, "melonds_screen_layout1" to "bottom-top"), coreOptions(DsView.Stacked(true)))
        assertEquals(mapOf(count, "melonds_screen_layout1" to "left-right"), coreOptions(DsView.SideBySide(false)))
        assertEquals(mapOf(count, "melonds_screen_layout1" to "right-left"), coreOptions(DsView.SideBySide(true)))
        assertEquals(mapOf(count, "melonds_screen_layout1" to "top"), coreOptions(DsView.OneScreen(DsScreen.TOP)))
        assertEquals(mapOf(count, "melonds_screen_layout1" to "bottom"), coreOptions(DsView.OneScreen(DsScreen.BOTTOM)))
    }

    @Test
    fun `each view has the native size of its picture`() {
        assertEquals(GameSize(256, 384), gameSize(DsView.Stacked(false)))
        assertEquals(GameSize(256, 384), gameSize(DsView.Stacked(true)))
        assertEquals(GameSize(512, 192), gameSize(DsView.SideBySide(true)))
        assertEquals(GameSize(256, 192), gameSize(DsView.OneScreen(DsScreen.BOTTOM)))
    }

    @Test
    fun `the touch area is the lower screen and swap moves it`() {
        assertEquals(PictureArea(0f, 0.5f, 1f, 1f), touchArea(DsView.Stacked(false)))
        assertEquals(PictureArea(0f, 0f, 1f, 0.5f), touchArea(DsView.Stacked(true)))
        assertEquals(PictureArea(0.5f, 0f, 1f, 1f), touchArea(DsView.SideBySide(false)))
        assertEquals(PictureArea(0f, 0f, 0.5f, 1f), touchArea(DsView.SideBySide(true)))
    }

    @Test
    fun `one screen has a touch area only when the bottom screen is shown`() {
        assertEquals(PictureArea(0f, 0f, 1f, 1f), touchArea(DsView.OneScreen(DsScreen.BOTTOM)))
        assertNull(touchArea(DsView.OneScreen(DsScreen.TOP)))
    }

    @Test
    fun `the game layout wins over the console one, field by field, and null follows the console`() {
        val console = DisplaySettings.DEFAULT.copy(dsScreens = setting(DsLayout.STACKED, swap = true))
        val none = DisplayOverrides.NONE
        assertEquals(setting(DsLayout.STACKED, true), none.over(console).dsScreens)
        assertEquals(
            setting(DsLayout.ONE_SCREEN, true),
            none.copy(dsLayout = DsLayout.ONE_SCREEN).over(console).dsScreens,
        )
        assertEquals(setting(DsLayout.STACKED, false), none.copy(dsSwap = false).over(console).dsScreens)
    }

    @Test
    fun `the default is automatic with no swap`() {
        assertEquals(setting(DsLayout.AUTOMATIC, false), DisplaySettings.DEFAULT.dsScreens)
    }
}

class DsScreenSwitchTest {
    @Test
    fun `the other screen of top is bottom and back`() {
        assertEquals(DsScreen.BOTTOM, DsScreen.TOP.other())
        assertEquals(DsScreen.TOP, DsScreen.BOTTOM.other())
    }

    @Test
    fun `switching screens changes the core layout and the touch area`() {
        val top = resolve(setting(DsLayout.ONE_SCREEN), landscape = false, shown = DsScreen.TOP)
        val bottom = resolve(setting(DsLayout.ONE_SCREEN), landscape = false, shown = DsScreen.TOP.other())

        assertEquals("top", coreOptions(top)["melonds_screen_layout1"])
        assertEquals("bottom", coreOptions(bottom)["melonds_screen_layout1"])
        assertNull(touchArea(top))
        assertEquals(PictureArea(0f, 0f, 1f, 1f), touchArea(bottom))
    }

    @Test
    fun `screen ids are the stored words and an unknown id reads as top`() {
        assertEquals(listOf("top", "bottom"), DsScreen.entries.map { it.id })
        assertEquals(DsScreen.BOTTOM, dsScreenOf("bottom"))
        assertEquals(DsScreen.TOP, dsScreenOf("middle"))
        assertEquals(DsScreen.TOP, dsScreenOf(null))
    }
}

class DsOptionChangesTest {
    private val stacked = DsView.Stacked(swap = false)
    private val bottom = DsView.OneScreen(DsScreen.BOTTOM)

    @Test
    fun `a first view changes every layout option`() {
        assertEquals(
            mapOf("melonds_number_of_screen_layouts" to "1", "melonds_screen_layout1" to "top-bottom"),
            dsOptionChanges(null, stacked),
        )
    }

    @Test
    fun `the same view changes nothing`() {
        assertEquals(emptyMap<String, String>(), dsOptionChanges(stacked, stacked))
    }

    @Test
    fun `going from stacked to the bottom screen changes the layout only`() {
        assertEquals(mapOf("melonds_screen_layout1" to "bottom"), dsOptionChanges(stacked, bottom))
    }

    @Test
    fun `switching the swap of a stacked view changes the layout only`() {
        assertEquals(mapOf("melonds_screen_layout1" to "bottom-top"), dsOptionChanges(stacked, DsView.Stacked(true)))
    }
}
