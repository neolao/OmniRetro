package dev.neolao.omniretro.settings

import dev.neolao.omniretro.touch.ControlSpot
import dev.neolao.omniretro.touch.CustomLayout
import dev.neolao.omniretro.touch.DeleteResult
import dev.neolao.omniretro.touch.GBA_PAD
import dev.neolao.omniretro.touch.encode
import dev.neolao.omniretro.touch.padOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private val OLD = CustomLayout(GBA_PAD.associateWith { ControlSpot(0.3f, 0.4f, 1f) })

private fun profileName(number: Int): String = "Profile $number"

class TouchProfilesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun file() = SettingsFile(tmp.root.resolve("s.properties")) { emptyMap() }

    @Test
    fun `no stored profile gives one Default profile with no layout`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val list = profiles.list("gba", true)
        assertEquals(listOf("Default"), list.map { it.name })
        assertNull(profiles.resolve("gba", "k", true).layout)
    }

    @Test
    fun `the default profile takes the name given by the caller`() {
        val profiles = TouchProfiles(file(), "Par défaut", ::profileName)
        assertEquals(listOf("Par défaut"), profiles.list("gba", true).map { it.name })
    }

    @Test
    fun `a blank name takes the profile name given by the caller`() {
        val profiles = TouchProfiles(file(), "Default") { "Profil $it" }
        assertEquals("Profil 2", profiles.create("gba", true, " ", null).name)
    }

    @Test
    fun `an existing stored layout becomes the Default profile layout`() {
        val file = file()
        file.set("touch_layout_v1_gba_landscape", OLD.encode())
        val profiles = TouchProfiles(file, "Default", ::profileName)
        assertEquals(OLD, profiles.resolve("gba", "k", true).layout)
        assertNull(profiles.resolve("gba", "k", false).layout)
        assertNull(profiles.resolve("nes", "k", true).layout)
    }

    @Test
    fun `an old v1 layout text is migrated too`() {
        val file = file()
        val v1 =
            "v1;Dpad:0.3:0.4:1;A:0.3:0.4:1;B:0.3:0.4:1;L:0.3:0.4:1;R:0.3:0.4:1;Start:0.3:0.4:1;Select:0.3:0.4:1"
        file.set("touch_layout_v1_gba_portrait", v1)
        assertEquals(OLD, TouchProfiles(file, "Default", ::profileName).resolve("gba", "k", false).layout)
    }

    @Test
    fun `once profiles are saved the old layout is no longer read`() {
        val file = file()
        file.set("touch_layout_v1_gba_landscape", OLD.encode())
        val profiles = TouchProfiles(file, "Default", ::profileName)
        val id = profiles.list("gba", true).single().id
        profiles.updateLayout("gba", true, id, null)
        assertNull(TouchProfiles(file, "Default", ::profileName).resolve("gba", "k", true).layout)
    }

    @Test
    fun `operations are stored and read back by another instance`() {
        val file = file()
        val profiles = TouchProfiles(file, "Default", ::profileName)
        val fight = profiles.create("gba", true, "Fight", null)
        profiles.assign("gba", true, "gba:0001", "Zelda", fight.id)

        val other = TouchProfiles(file, "Default", ::profileName)
        assertEquals(fight, other.resolve("gba", "gba:0001", true))
        assertEquals("Default", other.resolve("gba", "gba:0002", true).name)
        assertEquals("Default", other.resolve("gba", "gba:0001", false).name)

        other.unassign("gba", true, "gba:0001")
        assertEquals("Default", profiles.resolve("gba", "gba:0001", true).name)
    }

    @Test
    fun `delete is refused for the default and returns the games otherwise`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val default = profiles.list("gba", true).single()
        assertEquals(DeleteResult.Refused, profiles.delete("gba", true, default.id))

        val fight = profiles.create("gba", true, "Fight", default)
        profiles.assign("gba", true, "k", "Zelda", fight.id)
        val result = profiles.delete("gba", true, fight.id)

        assertEquals(listOf("Zelda"), (result as DeleteResult.Deleted).games)
        assertEquals(default, profiles.resolve("gba", "k", true))
    }

    @Test
    fun `rename and default choice are kept`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val fight = profiles.create("gba", true, "Fight", null)
        profiles.rename("gba", true, fight.id, "Combat")
        profiles.setDefault("gba", true, fight.id)
        assertEquals("Combat", profiles.resolve("gba", "any", true).name)
        assertTrue(profiles.list("gba", true).size == 2)
    }

    @Test
    fun `corrupt stored profiles read as the defaults`() {
        val file = file()
        file.set("touch_profiles_v1_gba_landscape", "garbage")
        val profiles = TouchProfiles(file, "Default", ::profileName)
        assertEquals(listOf("Default"), profiles.list("gba", true).map { it.name })
    }

    @Test
    fun `createAssigned creates the profile and gives it to the game`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val fight = profiles.createAssigned("gba", true, "Fight", null, "k", "Zelda")
        assertEquals(fight, TouchProfiles(file(), "Default", ::profileName).resolve("gba", "k", true))
    }

    @Test
    fun `updateLayout of a deleted profile changes nothing`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val default = profiles.list("gba", true).single()
        val fight = profiles.create("gba", true, "Fight", null)
        profiles.delete("gba", true, fight.id)
        profiles.updateLayout("gba", true, fight.id, null)
        assertEquals(listOf(default), profiles.list("gba", true))
    }

    @Test
    fun `a layout is stored and resolved for SNES`() {
        val pad = padOf("snes")!!
        val layout = CustomLayout(pad.associateWith { ControlSpot(0.2f, 0.6f, 1f) })
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val id = profiles.list("snes", true).single().id
        profiles.updateLayout("snes", true, id, layout)
        assertEquals(layout, TouchProfiles(file(), "Default", ::profileName).resolve("snes", "k", true).layout)
    }

    @Test
    fun `a system without a pad resolves to one Default profile with no layout`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        assertEquals(listOf("Default"), profiles.list("n64", true).map { it.name })
        assertNull(profiles.resolve("n64", "k", true).layout)
    }

    @Test
    fun `opacity is stored per orientation and per profile`() {
        val file = file()
        val profiles = TouchProfiles(file, "Default", ::profileName)
        val id = profiles.list("gba", true).single().id
        val other = profiles.create("gba", true, "Fight", null)
        profiles.updateOpacity("gba", true, id, 0.4f)

        val read = TouchProfiles(file, "Default", ::profileName)
        assertEquals(0.4f, read.resolve("gba", "k", true).opacity)
        assertNull(read.resolve("gba", "k", false).opacity)
        assertNull(read.list("gba", true).first { it.id == other.id }.opacity)
    }

    @Test
    fun `a vertical WonderSwan layout is stored apart from the horizontal one`() {
        val vertical = padOf("ws_vertical")!!
        val layout = CustomLayout(vertical.associateWith { ControlSpot(0.2f, 0.6f, 1f) })
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val id = profiles.list("ws_vertical", true).single().id
        profiles.updateLayout("ws_vertical", true, id, layout)

        val read = TouchProfiles(file(), "Default", ::profileName)
        assertEquals(layout, read.resolve("ws_vertical", "k", true).layout)
        assertNull(read.resolve("ws", "k", true).layout)
        assertNull(read.resolve("ws_vertical", "k", false).layout)
    }

    @Test
    fun `a vertical layout stored under the horizontal pad id is not read`() {
        val layout = CustomLayout(padOf("ws_vertical")!!.associateWith { ControlSpot(0.2f, 0.6f, 1f) })
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        val id = profiles.list("ws", true).single().id
        profiles.updateLayout("ws", true, id, layout)

        assertNull(TouchProfiles(file(), "Default", ::profileName).resolve("ws", "k", true).layout)
    }

    @Test
    fun `an unknown pad id has no layout`() {
        val profiles = TouchProfiles(file(), "Default", ::profileName)
        assertNull(profiles.resolve("ws_sideways", "k", true).layout)
        assertEquals(listOf("Default"), profiles.list("ws_sideways", true).map { it.name })
    }
}
