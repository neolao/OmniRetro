package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.Filter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val COLOR = CoreOption("color", "Color Correction", listOf("OFF", "GBA", "GBC"), "OFF")
private val BIOS = CoreOption("bios", "Skip BIOS Intro (Restart)", listOf("OFF", "ON"), "OFF")
private val FREE = CoreOption("free", "Free text", emptyList(), "x")
private val CATALOG = listOf(COLOR, BIOS, FREE)

class OptionRowsTest {
    @Test
    fun `a row shows the effective value and where it comes from`() {
        val game = GameOverrides(mapOf("color" to "GBC"), DisplayOverrides.NONE)
        val rows = optionRows(CATALOG, mapOf("bios" to "ON"), game)
        assertEquals(
            listOf(
                OptionRow(COLOR, "GBC", OptionSource.Game),
                OptionRow(BIOS, "ON", OptionSource.System),
            ),
            rows,
        )
    }

    @Test
    fun `an option at the core default comes from the default and an option without values is not listed`() {
        val rows = optionRows(CATALOG, emptyMap(), GameOverrides.NONE)
        assertEquals(listOf(OptionSource.Default, OptionSource.Default), rows.map { it.source })
        assertTrue(rows.none { it.option == FREE })
    }

    @Test
    fun `a stored value the option does not allow is ignored in its row`() {
        val game = GameOverrides(mapOf("bios" to "nope"), DisplayOverrides.NONE)
        val rows = optionRows(CATALOG, mapOf("color" to "nope"), game)
        assertEquals(listOf("OFF", "OFF"), rows.map { it.value })
        assertEquals(listOf(OptionSource.Default, OptionSource.Default), rows.map { it.source })
    }

    @Test
    fun `a label ending with Restart needs a restart`() {
        assertTrue(BIOS.needsRestart)
        assertFalse(COLOR.needsRestart)
    }

    @Test
    fun `the game choices start with use system value and mark the core default`() {
        val choices = gameChoices(COLOR)
        assertEquals(listOf(null, "OFF", "GBA", "GBC"), choices.map { it.value })
        assertEquals(listOf(false, true, false, false), choices.map { it.isDefault })
    }

    @Test
    fun `the system choices are the values with the core default marked`() {
        val choices = systemChoices(COLOR)
        assertEquals(listOf("OFF", "GBA", "GBC"), choices.map { it.value })
        assertEquals(listOf(true, false, false), choices.map { it.isDefault })
    }

    @Test
    fun `choosing the core default as a system value stores nothing`() {
        assertNull(systemValueToStore(COLOR, "OFF"))
        assertEquals("GBA", systemValueToStore(COLOR, "GBA"))
    }

    @Test
    fun `a game choice sets or clears the override`() {
        val game = GameOverrides(mapOf("color" to "GBA"), DisplayOverrides.NONE)
        assertEquals(mapOf("color" to "GBC"), withOption(game, "color", "GBC").options)
        assertEquals(emptyMap<String, String>(), withOption(game, "color", null).options)
    }

    @Test
    fun `the values to push after an edit are the options whose effective value changed`() {
        val before = GameOverrides(mapOf("color" to "GBC", "bios" to "ON"), DisplayOverrides.NONE)
        val system = mapOf("bios" to "ON")
        assertEquals(mapOf("color" to "OFF"), changedValues(CATALOG, system, before, GameOverrides.NONE))
    }

    @Test
    fun `nothing is pushed when no effective value changed`() {
        val none = GameOverrides.NONE
        assertEquals(emptyMap<String, String>(), changedValues(CATALOG, emptyMap(), none, none))
    }

    @Test
    fun `a display override choice list starts with the system and selects the current one`() {
        val choices = overrideChoices(listOf(Filter.Sharp, Filter.Crt), Filter.Crt)
        assertEquals(listOf(null, Filter.Sharp, Filter.Crt), choices.map { it.value })
        assertEquals(listOf(false, false, true), choices.map { it.selected })
        assertTrue(overrideChoices(listOf(true, false), null).first().selected)
    }

    @Test
    fun `setting one display field leaves the others and a null clears it`() {
        val set = DisplayOverrides.NONE.copy(aspect = AspectRatio.Stretch)
        assertEquals(Filter.Lcd, set.copy(filter = Filter.Lcd).filter)
        assertEquals(DisplayOverrides.NONE, set.copy(aspect = null))
    }

    @Test
    fun `a reset game shows the system display`() {
        val system = DisplaySettings.DEFAULT.copy(filter = Filter.Lcd)
        assertEquals(system, GameOverrides.NONE.display.over(system))
    }
}

class SystemRowsTest {
    @Test
    fun `a system row shows the default when the stored value is not allowed`() {
        val rows = systemRows(listOf(COLOR), mapOf("color" to "PURPLE"))
        assertEquals(listOf(OptionRow(COLOR, "OFF", OptionSource.Default)), rows)
    }

    @Test
    fun `a system row shows the stored value when it is allowed`() {
        val rows = systemRows(listOf(COLOR), mapOf("color" to "GBA"))
        assertEquals(listOf(OptionRow(COLOR, "GBA", OptionSource.System)), rows)
    }
}
