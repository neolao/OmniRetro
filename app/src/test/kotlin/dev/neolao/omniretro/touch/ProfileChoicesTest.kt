package dev.neolao.omniretro.touch

import dev.neolao.omniretro.library.GameKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun profileName(number: Int): String = "P$number"

private fun andMore(
    shown: String,
    left: Int,
): String = "$shown +$left"

class ProfileChoicesTest {
    private val start = TouchProfileSet.initial(null, "Default")
    private val withFight = start.create("Fight", null, ::profileName)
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
        assertEquals("P2", newProfileName(start.profiles, ::profileName))
        assertEquals("P3", newProfileName(set.profiles, ::profileName))
    }

    @Test
    fun `a new profile name skips a number already taken`() {
        val taken = start.create("P2", null, ::profileName).first
        assertEquals("P3", newProfileName(taken.profiles, ::profileName))
    }

    @Test
    fun `the games of a profile are listed sorted and without repeats`() {
        assertEquals("Metroid, Zelda", gamesText(listOf("Zelda", "Metroid", "Zelda"), limit = 5, ::andMore))
    }

    @Test
    fun `a long list of games is cut with the number left out`() {
        assertEquals("A, B +2", gamesText(listOf("D", "C", "B", "A"), limit = 2, ::andMore))
    }

    @Test
    fun `a list exactly at the limit has no more text`() {
        assertEquals("A, B", gamesText(listOf("B", "A"), limit = 2, ::andMore))
    }

    @Test
    fun `no game gives an empty text`() {
        assertEquals("", gamesText(emptyList(), limit = 5, ::andMore))
    }

    @Test
    fun `the games using a profile are the ones assigned to it`() {
        val assigned = set.assign("a", "Zelda", fight.id).assign("b", "Metroid", default.id)

        assertEquals(listOf("Zelda"), assigned.gamesUsing(fight.id, emptyMap()))
    }

    @Test
    fun `a game is listed under its library title, else under the name stored at assignment`() {
        val assigned = set.assign("gba:00000001", "gridlee", fight.id).assign("gba:00000002", "Old", fight.id)
        val titles = mapOf(GameKey("gba", 1) to "Gridlee")

        assertEquals(listOf("Gridlee", "Old"), assigned.gamesUsing(fight.id, titles))
    }

    @Test
    fun `a game whose stored key cannot be decoded keeps its stored name`() {
        val assigned = set.assign("garbage", "Kept", fight.id)

        assertEquals(listOf("Kept"), assigned.gamesUsing(fight.id, mapOf(GameKey("gba", 1) to "Other")))
    }
}
