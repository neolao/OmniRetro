package dev.neolao.omniretro.display

import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOrientationOverride
import dev.neolao.omniretro.options.DsOverrides
import dev.neolao.omniretro.rom.GameSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

private fun half(
    layout: DsLayout,
    swap: Boolean = false,
) = DsOrientationSetting(layout, swap)

private fun setting(
    portrait: DsOrientationSetting,
    landscape: DsOrientationSetting = half(DsLayout.SIDE_BY_SIDE),
    ratio: DsHybridRatio = DsHybridRatio.HALF,
    gap: DsGap = DsGap.NONE,
) = DsScreensSetting(portrait, landscape, ratio, gap)

private fun options(
    layout: String,
    gap: String = "0",
    ratio: String = "2",
) = mapOf(
    "melonds_number_of_screen_layouts" to "1",
    "melonds_screen_layout1" to layout,
    "melonds_screen_gap" to gap,
    "melonds_hybrid_ratio" to ratio,
    "melonds_hybrid_small_screen" to "one",
)

private const val DELTA = 0.0001f

private fun assertArea(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    actual: PictureArea?,
) {
    assertNotNull(actual)
    assertEquals(left, actual!!.left, DELTA)
    assertEquals(top, actual.top, DELTA)
    assertEquals(right, actual.right, DELTA)
    assertEquals(bottom, actual.bottom, DELTA)
}

class DsScreensTest {
    @Test
    fun `layout ids are the stored words`() {
        assertEquals(
            listOf("stacked", "side-by-side", "hybrid", "one-screen"),
            DsLayout.entries.map { it.id },
        )
        assertEquals(DsLayout.HYBRID, DsLayout.fromId("hybrid"))
        assertEquals(listOf("2", "3"), DsHybridRatio.entries.map { it.id })
        assertEquals(listOf("0", "16", "32", "64"), DsGap.entries.map { it.id })
    }

    @Test
    fun `an unknown or missing layout id is not a layout, automatic included`() {
        assertNull(DsLayout.fromId("grid"))
        assertNull(DsLayout.fromId("automatic"))
        assertNull(DsLayout.fromId(null))
        assertNull(DsHybridRatio.fromId("4"))
        assertNull(DsGap.fromId("8"))
    }

    @Test
    fun `the default is stacked in portrait and side by side in landscape`() {
        assertEquals(DsView.Stacked(false, DsGap.NONE), resolve(DsScreensSetting.DEFAULT, false, DsScreen.TOP))
        assertEquals(DsView.SideBySide(false), resolve(DsScreensSetting.DEFAULT, true, DsScreen.TOP))
    }

    @Test
    fun `each orientation resolves its own layout and swap`() {
        val both = setting(half(DsLayout.STACKED, true), half(DsLayout.HYBRID, false))
        assertEquals(DsView.Stacked(true, DsGap.NONE), resolve(both, landscape = false, shown = DsScreen.TOP))
        assertEquals(
            DsView.Hybrid(DsScreen.TOP, DsHybridRatio.HALF),
            resolve(both, landscape = true, shown = DsScreen.TOP),
        )
    }

    @Test
    fun `the swap puts the lower screen big on a big and small layout`() {
        val swapped = setting(half(DsLayout.HYBRID, true), ratio = DsHybridRatio.THIRD)
        assertEquals(DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.THIRD), resolve(swapped, false, DsScreen.TOP))
    }

    @Test
    fun `the gap goes to the stacked view`() {
        val gapped = setting(half(DsLayout.STACKED), gap = DsGap.LARGE)
        assertEquals(DsView.Stacked(false, DsGap.LARGE), resolve(gapped, false, DsScreen.TOP))
    }

    @Test
    fun `one screen shows the screen asked for`() {
        val one = setting(half(DsLayout.ONE_SCREEN, true), half(DsLayout.ONE_SCREEN))
        assertEquals(DsView.OneScreen(DsScreen.BOTTOM), resolve(one, false, DsScreen.BOTTOM))
        assertEquals(DsView.OneScreen(DsScreen.TOP), resolve(one, true, DsScreen.TOP))
    }

    @Test
    fun `each view tells the core every option it owns`() {
        assertEquals(options("top-bottom"), coreOptions(DsView.Stacked(false, DsGap.NONE)))
        assertEquals(options("bottom-top", gap = "32"), coreOptions(DsView.Stacked(true, DsGap.MEDIUM)))
        assertEquals(options("left-right"), coreOptions(DsView.SideBySide(false)))
        assertEquals(options("right-left"), coreOptions(DsView.SideBySide(true)))
        assertEquals(options("top"), coreOptions(DsView.OneScreen(DsScreen.TOP)))
        assertEquals(options("bottom"), coreOptions(DsView.OneScreen(DsScreen.BOTTOM)))
        assertEquals(options("hybrid-top"), coreOptions(DsView.Hybrid(DsScreen.TOP, DsHybridRatio.HALF)))
        assertEquals(
            options("hybrid-bottom", ratio = "3"),
            coreOptions(DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.THIRD)),
        )
    }

    @Test
    fun `each view has the native size of its picture`() {
        assertEquals(GameSize(256, 384), gameSize(DsView.Stacked(true, DsGap.NONE)))
        assertEquals(GameSize(256, 416), gameSize(DsView.Stacked(false, DsGap.MEDIUM)))
        assertEquals(GameSize(256, 448), gameSize(DsView.Stacked(false, DsGap.LARGE)))
        assertEquals(GameSize(512, 192), gameSize(DsView.SideBySide(true)))
        assertEquals(GameSize(256, 192), gameSize(DsView.OneScreen(DsScreen.BOTTOM)))
        assertEquals(GameSize(768, 384), gameSize(DsView.Hybrid(DsScreen.TOP, DsHybridRatio.HALF)))
        assertEquals(GameSize(1024, 576), gameSize(DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.THIRD)))
    }

    @Test
    fun `the touch area is the lower screen and swap moves it`() {
        assertArea(0f, 0.5f, 1f, 1f, touchArea(DsView.Stacked(false, DsGap.NONE)))
        assertArea(0f, 0f, 1f, 0.5f, touchArea(DsView.Stacked(true, DsGap.NONE)))
        assertArea(0.5f, 0f, 1f, 1f, touchArea(DsView.SideBySide(false)))
        assertArea(0f, 0f, 0.5f, 1f, touchArea(DsView.SideBySide(true)))
    }

    @Test
    fun `the gap pushes the lower stacked screen down and shrinks the top one's share`() {
        // 416 rows: the top screen 0..192, the gap 192..224, the lower screen 224..416.
        assertArea(0f, 224f / 416f, 1f, 1f, touchArea(DsView.Stacked(false, DsGap.MEDIUM)))
        assertArea(0f, 0f, 1f, 192f / 416f, touchArea(DsView.Stacked(true, DsGap.MEDIUM)))
    }

    @Test
    fun `a big and small layout touches the small slot when the top screen is big, the big slot otherwise`() {
        // Half: 768x384 frame, big slot 512x384, small slot at (512, 192).
        assertArea(2f / 3f, 0.5f, 1f, 1f, touchArea(DsView.Hybrid(DsScreen.TOP, DsHybridRatio.HALF)))
        assertArea(0f, 0f, 2f / 3f, 1f, touchArea(DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.HALF)))
        // A third: 1024x576 frame, big slot 768x576, small slot at (768, 384).
        assertArea(0.75f, 2f / 3f, 1f, 1f, touchArea(DsView.Hybrid(DsScreen.TOP, DsHybridRatio.THIRD)))
        assertArea(0f, 0f, 0.75f, 1f, touchArea(DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.THIRD)))
    }

    @Test
    fun `one screen has a touch area only when the bottom screen is shown`() {
        assertArea(0f, 0f, 1f, 1f, touchArea(DsView.OneScreen(DsScreen.BOTTOM)))
        assertNull(touchArea(DsView.OneScreen(DsScreen.TOP)))
    }

    @Test
    fun `the game layout wins over the console one, field by field, and null follows the console`() {
        val console = setting(half(DsLayout.STACKED, true), half(DsLayout.HYBRID), DsHybridRatio.THIRD, DsGap.SMALL)
        val none = DisplayOverrides.NONE
        assertEquals(console, none.over(DisplaySettings.DEFAULT.copy(dsScreens = console)).dsScreens)
        val own =
            none.copy(
                ds =
                    DsOverrides(
                        portrait = DsOrientationOverride(DsLayout.ONE_SCREEN, null),
                        landscape = DsOrientationOverride(null, true),
                        hybridRatio = DsHybridRatio.HALF,
                        gap = null,
                    ),
            )
        val shown = own.over(DisplaySettings.DEFAULT.copy(dsScreens = console)).dsScreens
        assertEquals(half(DsLayout.ONE_SCREEN, true), shown.portrait)
        assertEquals(half(DsLayout.HYBRID, true), shown.landscape)
        assertEquals(DsHybridRatio.HALF, shown.hybridRatio)
        assertEquals(DsGap.SMALL, shown.gap)
    }

    @Test
    fun `stored ids give back the setting and an unknown id falls back to its default`() {
        val ids = DsStoredIds("hybrid", "one-screen", "true", "false", "3", "64", null, null)
        assertEquals(
            DsScreensSetting(half(DsLayout.HYBRID, true), half(DsLayout.ONE_SCREEN), DsHybridRatio.THIRD, DsGap.LARGE),
            dsScreensOf(ids),
        )
        val unknown = DsStoredIds("grid", "automatic", "yes", null, "5", "wide", null, null)
        assertEquals(DsScreensSetting.DEFAULT, dsScreensOf(unknown))
    }

    @Test
    fun `a legacy automatic layout is stacked in portrait and side by side in landscape, the swap kept`() {
        val automatic = dsScreensOf(DsStoredIds(null, null, null, null, null, null, "automatic", "true"))
        assertEquals(half(DsLayout.STACKED, true), automatic.portrait)
        assertEquals(half(DsLayout.SIDE_BY_SIDE, true), automatic.landscape)
        assertEquals(DsScreensSetting.DEFAULT, dsScreensOf(DsStoredIds(null, null, null, null, null, null, null, null)))
    }

    @Test
    fun `a legacy fixed layout and swap are copied to both orientations`() {
        val stacked = dsScreensOf(DsStoredIds(null, null, null, null, null, null, "stacked", "true"))
        assertEquals(half(DsLayout.STACKED, true), stacked.portrait)
        assertEquals(half(DsLayout.STACKED, true), stacked.landscape)
        val one = dsScreensOf(DsStoredIds(null, null, null, null, null, null, "one-screen", "false"))
        assertEquals(half(DsLayout.ONE_SCREEN), one.portrait)
        assertEquals(half(DsLayout.ONE_SCREEN), one.landscape)
    }

    @Test
    fun `a new field wins over the legacy one`() {
        val mixed = dsScreensOf(DsStoredIds("hybrid", null, "false", null, null, null, "one-screen", "true"))
        assertEquals(half(DsLayout.HYBRID, false), mixed.portrait)
        assertEquals(half(DsLayout.ONE_SCREEN, true), mixed.landscape)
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
        val one = setting(half(DsLayout.ONE_SCREEN))
        val top = resolve(one, landscape = false, shown = DsScreen.TOP)
        val bottom = resolve(one, landscape = false, shown = DsScreen.TOP.other())

        assertEquals("top", coreOptions(top)["melonds_screen_layout1"])
        assertEquals("bottom", coreOptions(bottom)["melonds_screen_layout1"])
        assertNull(touchArea(top))
        assertArea(0f, 0f, 1f, 1f, touchArea(bottom))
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
    private val stacked = DsView.Stacked(swap = false, gap = DsGap.NONE)
    private val bottom = DsView.OneScreen(DsScreen.BOTTOM)

    @Test
    fun `a first view changes every option`() {
        assertEquals(options("top-bottom"), dsOptionChanges(null, stacked))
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
        assertEquals(
            mapOf("melonds_screen_layout1" to "bottom-top"),
            dsOptionChanges(stacked, DsView.Stacked(true, DsGap.NONE)),
        )
    }

    @Test
    fun `leaving a gapped stacked view resets the gap so it never stays stale`() {
        val gapped = DsView.Stacked(false, DsGap.LARGE)
        assertEquals(
            mapOf("melonds_screen_layout1" to "left-right", "melonds_screen_gap" to "0"),
            dsOptionChanges(gapped, DsView.SideBySide(false)),
        )
    }

    @Test
    fun `going to a big and small view changes the layout and the size of the small screen`() {
        val third = DsView.Hybrid(DsScreen.BOTTOM, DsHybridRatio.THIRD)
        assertEquals(
            mapOf("melonds_screen_layout1" to "hybrid-bottom", "melonds_hybrid_ratio" to "3"),
            dsOptionChanges(stacked, third),
        )
    }

    @Test
    fun `each view tells its screen layout`() {
        assertEquals(DsLayout.STACKED, DsView.Stacked(true, DsGap.NONE).layout)
        assertEquals(DsLayout.SIDE_BY_SIDE, DsView.SideBySide(false).layout)
        assertEquals(DsLayout.HYBRID, DsView.Hybrid(DsScreen.TOP, DsHybridRatio.HALF).layout)
        assertEquals(DsLayout.ONE_SCREEN, DsView.OneScreen(DsScreen.BOTTOM).layout)
    }
}
