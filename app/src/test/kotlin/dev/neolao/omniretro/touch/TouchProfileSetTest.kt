package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun layoutAt(x: Float): CustomLayout =
    CustomLayout(
        GBA_PAD.associateWith {
            ControlSpot(x, 0.5f, 1f)
        },
    )

private fun profileName(number: Int): String = "P$number"

class TouchProfileSetTest {
    private val start = TouchProfileSet.initial(layoutAt(0.1f), "Default")

    @Test
    fun `the initial set has one Default profile holding the given layout`() {
        val profile = start.profiles.single()
        assertEquals("Default", profile.name)
        assertEquals(layoutAt(0.1f), profile.layout)
        assertEquals(profile.id, start.defaultId)
    }

    @Test
    fun `a game resolves to its assignment, else the default`() {
        val (created, fight) = start.create("Fight", null, ::profileName)
        val assigned = created.assign("nes:0001", "Zelda", fight.id)
        assertEquals(fight, assigned.resolve("nes:0001"))
        assertEquals(start.profiles.single(), assigned.resolve("nes:0002"))
    }

    @Test
    fun `an assignment to a profile that is gone resolves to the default`() {
        val broken = start.copy(assignments = mapOf("k" to GameAssignment(99, "G")))
        assertEquals(start.profiles.single(), broken.resolve("k"))
    }

    @Test
    fun `assigning to an unknown profile changes nothing`() {
        assertEquals(start, start.assign("k", "G", 99))
    }

    @Test
    fun `create makes an empty profile or a copy of another layout`() {
        val (withEmpty, empty) = start.create("Empty", null, ::profileName)
        assertNull(empty.layout)
        val (_, copy) = withEmpty.create("Copy", start.profiles.single(), ::profileName)
        assertEquals(layoutAt(0.1f), copy.layout)
        assertTrue(copy.id !in listOf(start.defaultId, empty.id))
    }

    @Test
    fun `a blank name becomes Profile N and names are trimmed`() {
        val (once, trimmed) = start.create("  Fight  ", null, ::profileName)
        assertEquals("Fight", trimmed.name)
        val (_, blank) = once.create("   ", null, ::profileName)
        assertEquals("P3", blank.name)
    }

    @Test
    fun `rename trims and falls back for a blank name`() {
        val id = start.defaultId
        assertEquals(
            "New",
            start
                .rename(id, " New ", ::profileName)
                .profiles
                .single()
                .name,
        )
        assertEquals(
            "P1",
            start
                .rename(id, "", ::profileName)
                .profiles
                .single()
                .name,
        )
    }

    @Test
    fun `the default profile cannot be deleted`() {
        assertEquals(DeleteResult.Refused, start.delete(start.defaultId))
    }

    @Test
    fun `deleting a profile returns its games which fall back to the default`() {
        val (created, fight) = start.create("Fight", null, ::profileName)
        val assigned =
            created
                .assign("a", "Alpha", fight.id)
                .assign("b", "Beta", fight.id)
                .assign("c", "Gamma", start.defaultId)

        val result = assigned.delete(fight.id) as DeleteResult.Deleted

        assertEquals(listOf(start.profiles.single()), result.set.profiles)
        assertEquals(start.profiles.single(), result.set.resolve("a"))
        assertEquals(setOf("c"), result.set.assignments.keys)
    }

    @Test
    fun `another profile can become the default and then the first can be deleted`() {
        val (created, fight) = start.create("Fight", null, ::profileName)
        val moved = created.setDefault(fight.id)
        assertEquals(fight, moved.resolve("any"))
        assertTrue(moved.delete(start.defaultId) is DeleteResult.Deleted)
    }

    @Test
    fun `unassign returns the game to the default`() {
        val (created, fight) = start.create("Fight", null, ::profileName)
        val assigned = created.assign("a", "Alpha", fight.id)
        assertEquals(start.profiles.single(), assigned.unassign("a").resolve("a"))
    }

    @Test
    fun `updating a layout changes it for every game using the profile`() {
        val (created, fight) = start.create("Fight", null, ::profileName)
        val assigned = created.assign("a", "Alpha", fight.id).assign("b", "Beta", fight.id)
        val updated = assigned.updateLayout(fight.id, layoutAt(0.9f))
        assertEquals(layoutAt(0.9f), updated.resolve("a").layout)
        assertEquals(layoutAt(0.9f), updated.resolve("b").layout)
        assertEquals(layoutAt(0.1f), updated.resolve("other").layout)
    }

    @Test
    fun `a set is read back unchanged for the NES and SNES pads`() {
        for (system in listOf("nes", "snes")) {
            val pad = padOf(system)!!
            val layout = CustomLayout(pad.associateWith { ControlSpot(0.2f, 0.6f, 1f) })
            val (created, fight) = TouchProfileSet.initial(layout, "Default").create("Fight", null, ::profileName)
            val full = created.assign("$system:00ab", "Game", fight.id)
            assertEquals(full, decodeTouchProfileSet(full.encode(), pad))
        }
    }

    @Test
    fun `a set holding L and R is rejected with the NES pad`() {
        assertNull(decodeTouchProfileSet(start.encode(), padOf("nes")!!))
    }

    @Test
    fun `a set is read back unchanged, names with special characters included`() {
        val (created, odd) = start.create("A;b:c,d\ttab\nline %é\\ \"q\"", null, ::profileName)
        val full = created.assign("nes:00ab", "Zelda: the; \"game\"\n2", odd.id).setDefault(odd.id)
        assertEquals(full, decodeTouchProfileSet(full.encode(), GBA_PAD))
    }

    @Test
    fun `corrupt text decodes to nothing`() {
        assertNull(decodeTouchProfileSet(null, GBA_PAD))
        assertNull(decodeTouchProfileSet("", GBA_PAD))
        assertNull(decodeTouchProfileSet("garbage", GBA_PAD))
        assertNull(decodeTouchProfileSet("v9\ndefault\t1\nprofile\t1\tD\t", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\t2\nprofile\t1\tD\t", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\tnot-a-layout", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\tx\nprofile\t1\tD\t", GBA_PAD))
    }

    @Test
    fun `a malformed escape in a profile or game name decodes to nothing`() {
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD%\t", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD%zz\t", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t\ngame\tnes%\t1\tD", GBA_PAD))
    }

    @Test
    fun `a malformed escape in a layout or a game title decodes to nothing`() {
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t%zz", GBA_PAD))
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t\ngame\tnes\t1\tD%", GBA_PAD))
    }

    @Test
    fun `a profile opacity is read back and the others stay unset`() {
        val (two, fight) = start.create("Fight", null, ::profileName)
        val set = two.updateOpacity(fight.id, 0.4f)
        val back = decodeTouchProfileSet(set.encode(), GBA_PAD)!!
        assertEquals(0.4f, back.profiles.first { it.id == fight.id }.opacity)
        assertNull(back.profiles.first { it.id == start.defaultId }.opacity)
        assertEquals(set, back)
    }

    @Test
    fun `a profile text written before opacity decodes with no opacity`() {
        val back = decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t", GBA_PAD)!!
        assertNull(back.profiles.single().opacity)
    }

    @Test
    fun `a malformed opacity decodes to none and keeps the profile and its layout`() {
        val layout = escapedLayoutText()
        val back = decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t$layout\tabc", GBA_PAD)!!
        assertNull(back.profiles.single().opacity)
        assertEquals(layoutAt(0.1f), back.profiles.single().layout)
        assertNull(decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t\tNaN", GBA_PAD)!!.profiles.single().opacity)
    }

    @Test
    fun `an out of range opacity is clamped`() {
        val low = decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t\t0.01", GBA_PAD)!!
        val high = decodeTouchProfileSet("v1\ndefault\t1\nprofile\t1\tD\t\t7", GBA_PAD)!!
        assertEquals(0.1f, low.profiles.single().opacity)
        assertEquals(1f, high.profiles.single().opacity)
    }

    @Test
    fun `create copies the opacity of the source and a blank profile has none`() {
        val source = start.updateOpacity(start.defaultId, 0.3f)
        val (withCopy, copy) = source.create("Copy", source.profiles.single(), ::profileName)
        assertEquals(0.3f, copy.opacity)
        val (_, blank) = withCopy.create("Blank", null, ::profileName)
        assertNull(blank.opacity)
    }

    @Test
    fun `updating the opacity of one profile leaves the others and the layout unchanged`() {
        val (two, fight) = start.create("Fight", null, ::profileName)
        val updated = two.updateOpacity(start.defaultId, 0.5f)
        assertEquals(0.5f, updated.profiles.first { it.id == start.defaultId }.opacity)
        assertEquals(layoutAt(0.1f), updated.profiles.first { it.id == start.defaultId }.layout)
        assertEquals(fight, updated.profiles.first { it.id == fight.id })
    }

    @Test
    fun `the own opacity wins and a profile without one uses the legacy value`() {
        assertEquals(0.3f, TouchProfile(1, "D", null, 0.3f).opacityOr(0.8f))
        assertEquals(0.8f, TouchProfile(1, "D", null, null).opacityOr(0.8f))
    }

    private fun escapedLayoutText(): String = java.net.URLEncoder.encode(layoutAt(0.1f).encode(), "UTF-8")

    @Test
    fun `keeping some layouts blanks the others and keeps the rest of the set`() {
        val screen = TouchControl.Action(1, TouchAction.Screen)
        val withScreen = CustomLayout((GBA_PAD + screen).associateWith { ControlSpot(0.5f, 0.5f, 1f) })
        val (two, second) = start.create("Fight", TouchProfile(9, "x", withScreen), ::profileName)
        val set = two.setDefault(second.id)
        val kept = set.keepingLayouts { it == withScreen }
        assertEquals(listOf(null, withScreen), kept.profiles.map { it.layout })
        assertEquals(listOf("Default", "Fight"), kept.profiles.map { it.name })
        assertEquals(second.id, kept.defaultId)
    }
}
