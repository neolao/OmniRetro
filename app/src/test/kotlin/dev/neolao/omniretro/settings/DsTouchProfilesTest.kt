package dev.neolao.omniretro.settings

import dev.neolao.omniretro.touch.ControlSpot
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.TouchAction
import dev.neolao.omniretro.touch.TouchControl
import dev.neolao.omniretro.touch.encode
import dev.neolao.omniretro.touch.padOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val STACKED = "nds_stacked"
private const val SIDE = "nds_side"
private const val HYBRID = "nds_hybrid"
private const val ONE = "nds_one"
private val SCREEN_BUTTON = TouchControl.Action(1, TouchAction.Screen)
private val NDS_PAD = padOf("nds")!!

private fun layoutAt(
    x: Float,
    extra: List<TouchControl> = emptyList(),
): CustomLayout = CustomLayout((NDS_PAD + extra).associateWith { ControlSpot(x, 0.5f, 1f) })

private fun profileName(number: Int): String = "Profile $number"

class DsTouchProfilesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val file by lazy { SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() } }
    private val profiles by lazy { TouchProfiles(file, "Default", ::profileName) }

    private fun storeOld(
        landscape: Boolean,
        layout: CustomLayout,
    ) {
        file.set("touch_layout_v1_nds_${if (landscape) "landscape" else "portrait"}", layout.encode())
    }

    private fun layoutOf(
        padId: String,
        landscape: Boolean,
    ): CustomLayout? = profiles.resolve(padId, "k", landscape).layout

    @Test
    fun `the old portrait layout reaches Stacked and not Side by side`() {
        storeOld(landscape = false, layout = layoutAt(0.3f))
        assertEquals(layoutAt(0.3f), layoutOf(STACKED, landscape = false))
        assertNull(layoutOf(SIDE, landscape = false))
    }

    @Test
    fun `the old landscape layout reaches Side by side and not Stacked`() {
        storeOld(landscape = true, layout = layoutAt(0.7f))
        assertEquals(layoutAt(0.7f), layoutOf(SIDE, landscape = true))
        assertNull(layoutOf(STACKED, landscape = true))
    }

    @Test
    fun `Big plus small starts from the default placement`() {
        storeOld(landscape = false, layout = layoutAt(0.3f))
        storeOld(landscape = true, layout = layoutAt(0.7f))
        assertNull(layoutOf(HYBRID, landscape = false))
        assertNull(layoutOf(HYBRID, landscape = true))
    }

    @Test
    fun `an old layout holding the Switch screen button reaches One large screen with it`() {
        val withScreen = layoutAt(0.4f, listOf(SCREEN_BUTTON))
        storeOld(landscape = true, layout = withScreen)
        assertEquals(withScreen, layoutOf(ONE, landscape = true))
    }

    @Test
    fun `an old layout without the Switch screen button does not reach One large screen`() {
        storeOld(landscape = true, layout = layoutAt(0.4f))
        assertNull(layoutOf(ONE, landscape = true))
    }

    @Test
    fun `a portrait layout with the Switch screen button belongs to One large screen only`() {
        val withScreen = layoutAt(0.4f, listOf(SCREEN_BUTTON))
        storeOld(landscape = false, layout = withScreen)
        assertNull(layoutOf(STACKED, landscape = false))
        assertEquals(withScreen, layoutOf(ONE, landscape = false))
    }

    @Test
    fun `a set mixing both kinds of layout is split with names, default and games kept in both`() {
        val plain = layoutAt(0.2f)
        val withScreen = layoutAt(0.8f, listOf(SCREEN_BUTTON))
        val fight = profiles.create("nds", false, "Fight", null)
        profiles.updateLayout("nds", false, fight.id, withScreen)
        profiles.updateLayout("nds", false, profiles.list("nds", false).first().id, plain)
        profiles.setDefault("nds", false, fight.id)
        profiles.assign("nds", false, "k", "Game", fight.id)
        for (padId in listOf(STACKED, ONE)) {
            assertEquals(listOf("Default", "Fight"), profiles.list(padId, false).map { it.name })
            assertEquals(fight.id, profiles.defaultId(padId, false))
            assertTrue(profiles.isAssigned(padId, "k", false))
        }
        assertEquals(listOf(plain, null), profiles.list(STACKED, false).map { it.layout })
        assertEquals(listOf(null, withScreen), profiles.list(ONE, false).map { it.layout })
    }

    @Test
    fun `the first change writes the new key and stops the derivation, the old key stays`() {
        storeOld(landscape = false, layout = layoutAt(0.3f))
        val oldText = file.get("touch_layout_v1_nds_portrait")
        val id = profiles.list(STACKED, false).single().id
        profiles.updateLayout(STACKED, false, id, null)
        assertNotNull(file.get("touch_profiles_v1_nds_stacked_portrait"))
        assertNull(layoutOf(STACKED, landscape = false))
        assertEquals(oldText, file.get("touch_layout_v1_nds_portrait"))
        assertNull(file.get("touch_profiles_v1_nds_portrait"))
    }

    @Test
    fun `a stored layout of a screen layout is never overridden by the old one`() {
        storeOld(landscape = false, layout = layoutAt(0.3f))
        profiles.updateLayout(STACKED, false, profiles.list(STACKED, false).single().id, layoutAt(0.9f))
        assertEquals(layoutAt(0.9f), layoutOf(STACKED, landscape = false))
    }

    @Test
    fun `the profiles stored under the former Nintendo DS id carry over like a layout`() {
        profiles.create("nds", false, "Fight", null)
        assertEquals(listOf("Default", "Fight"), profiles.list(STACKED, false).map { it.name })
        assertEquals(listOf("Default"), profiles.list(SIDE, false).map { it.name })
    }

    @Test
    fun `a corrupt old layout gives the default placement`() {
        file.set("touch_layout_v1_nds_portrait", "garbage")
        file.set("touch_profiles_v1_nds_landscape", "garbage")
        assertNull(layoutOf(STACKED, landscape = false))
        assertNull(layoutOf(SIDE, landscape = true))
    }

    @Test
    fun `two screen layouts do not share a default or assignments`() {
        val fight = profiles.create(STACKED, false, "Fight", null)
        profiles.setDefault(STACKED, false, fight.id)
        profiles.assign(STACKED, false, "k", "Game", fight.id)
        assertEquals(fight.id, profiles.defaultId(STACKED, false))
        assertNotEquals(fight.id, profiles.defaultId(SIDE, false))
        assertFalse(profiles.isAssigned(SIDE, "k", false))
        assertTrue(profiles.isAssigned(STACKED, "k", false))
    }

    @Test
    fun `another console keeps its own keys`() {
        profiles.create("gba", false, "Fight", null)
        assertEquals(listOf("Default", "Fight"), profiles.list("gba", false).map { it.name })
        assertNotNull(file.get("touch_profiles_v1_gba_portrait"))
    }
}
