package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileChoicesTest {
    private val start = TouchProfileSet.initial(null)
    private val withFight = start.create("Fight", null)
    private val set = withFight.first
    private val fight = withFight.second
    private val default = start.profiles.single()

    @Test
    fun `the profile in use is checked and the system default is marked`() {
        val options = profileOptions(set.profiles, set.defaultId, fight.id)

        assertEquals(listOf("Default", "Fight"), options.map { it.name })
        assertEquals(listOf(false, true), options.map { it.checked })
        assertEquals(listOf(true, false), options.map { it.isDefault })
    }

    @Test
    fun `the default profile in use is checked and cannot be deleted`() {
        val options = profileOptions(set.profiles, set.defaultId, default.id)

        assertTrue(options.first().checked)
        assertFalse(options.first().deletable)
        assertTrue(options.last().deletable)
    }

    @Test
    fun `a new profile is named after the next free number`() {
        assertEquals("Profile 2", newProfileName(start.profiles))
        assertEquals("Profile 3", newProfileName(set.profiles))
    }

    @Test
    fun `a new profile name skips a number already taken`() {
        val taken = start.create("Profile 2", null).first
        assertEquals("Profile 3", newProfileName(taken.profiles))
    }

    @Test
    fun `the games of a profile are listed sorted and without repeats`() {
        assertEquals("Metroid, Zelda", gamesText(listOf("Zelda", "Metroid", "Zelda"), limit = 5))
    }

    @Test
    fun `a long list of games is cut with the number left out`() {
        assertEquals("A, B and 2 more", gamesText(listOf("D", "C", "B", "A"), limit = 2))
    }

    @Test
    fun `no game gives an empty text`() {
        assertEquals("", gamesText(emptyList(), limit = 5))
    }

    @Test
    fun `the games using a profile are the ones assigned to it`() {
        val assigned = set.assign("a", "Zelda", fight.id).assign("b", "Metroid", default.id)

        assertEquals(listOf("Zelda"), assigned.gamesUsing(fight.id))
    }
}
