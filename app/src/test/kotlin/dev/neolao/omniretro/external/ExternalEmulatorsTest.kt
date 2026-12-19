package dev.neolao.omniretro.external

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalEmulatorsTest {
    private fun emulator(id: String) = EXTERNAL_EMULATORS.first { it.id == id }

    private fun launchOf(
        id: String,
        packageName: String,
        documentUri: String = "content://tree/doc",
    ): ExternalLaunch {
        val row = emulator(id)
        val choice = ExternalChoice.Launch(row, row.apps.first { it.packageName == packageName })
        return externalLaunchOf(choice, documentUri)
    }

    @Test
    fun `describes a data link launch of PPSSPP with its own activity`() {
        assertEquals(
            ExternalLaunch(
                packageName = "org.ppsspp.ppssppgold",
                activityClass = "org.ppsspp.ppsspp.PpssppActivity",
                action = "android.intent.action.VIEW",
                documentUri = "content://tree/doc",
                link = GameLink.Data,
                booleanExtras = emptyMap(),
            ),
            launchOf("ppsspp", "org.ppsspp.ppssppgold"),
        )
    }

    @Test
    fun `describes an extra link launch of DuckStation with resume off`() {
        assertEquals(
            ExternalLaunch(
                packageName = "com.github.stenzek.duckstation",
                activityClass = "com.github.stenzek.duckstation.EmulationActivity",
                action = null,
                documentUri = "content://tree/doc",
                link = GameLink.Extra("bootPath"),
                booleanExtras = mapOf("resumeState" to false),
            ),
            launchOf("duckstation", "com.github.stenzek.duckstation"),
        )
    }

    @Test
    fun `describes an extra link launch of melonDS with its own action`() {
        assertEquals(
            ExternalLaunch(
                packageName = "me.magnum.melonds",
                activityClass = "me.magnum.melonds.ui.emulator.EmulatorActivity",
                action = "me.magnum.melonds.LAUNCH_ROM",
                documentUri = "content://tree/doc",
                link = GameLink.Extra("uri"),
                booleanExtras = emptyMap(),
            ),
            launchOf("melonds", "me.magnum.melonds"),
        )
    }

    @Test
    fun `describes an extra link launch of Pizza Boy GBC with the main activity of its package`() {
        assertEquals(
            ExternalLaunch(
                packageName = "it.dbtecno.pizzaboypro",
                activityClass = "it.dbtecno.pizzaboypro.MainActivity",
                action = null,
                documentUri = "content://tree/doc",
                link = GameLink.Extra("rom_uri"),
                booleanExtras = emptyMap(),
            ),
            launchOf("pizzaboygbc", "it.dbtecno.pizzaboypro"),
        )
    }

    @Test
    fun `uses the main activity of each Pizza Boy package`() {
        assertEquals("it.dbtecno.pizzaboy.MainActivity", launchOf("pizzaboygbc", "it.dbtecno.pizzaboy").activityClass)
    }

    @Test
    fun `offers the known emulators of a system that are installed`() {
        val installed = setOf("org.ppsspp.ppsspp", "com.dsemu.drastic", "com.unknown.app")
        assertEquals(listOf("ppsspp"), offeredEmulators("psp", installed).map { it.id })
        assertEquals(listOf("drastic"), offeredEmulators("nds", installed).map { it.id })
        assertTrue(offeredEmulators("snes", installed).isEmpty())
    }

    @Test
    fun `offers an emulator installed under any of its packages`() {
        val offered = offeredEmulators("n64", setOf("org.mupen64plusae.v3.fzurita.amazon"))
        assertEquals(listOf("m64plusfz"), offered.map { it.id })
    }

    @Test
    fun `chooses the built in core without a stored id`() {
        assertEquals(ExternalChoice.BuiltIn, externalChoiceOf("psp", null, setOf("org.ppsspp.ppsspp")))
    }

    @Test
    fun `chooses the built in core for an unknown stored id`() {
        assertEquals(ExternalChoice.BuiltIn, externalChoiceOf("psp", "nope", setOf("org.ppsspp.ppsspp")))
    }

    @Test
    fun `chooses the built in core for an emulator of another system`() {
        assertEquals(ExternalChoice.BuiltIn, externalChoiceOf("psx", "ppsspp", setOf("org.ppsspp.ppsspp")))
    }

    @Test
    fun `launches the installed package of the chosen emulator`() {
        val choice = externalChoiceOf("psp", "ppsspp", setOf("org.ppsspp.ppssppgold"))
        choice as ExternalChoice.Launch
        assertEquals("ppsspp", choice.emulator.id)
        assertEquals("org.ppsspp.ppssppgold", choice.app.packageName)
    }

    @Test
    fun `reports the chosen emulator missing once uninstalled`() {
        val choice = externalChoiceOf("psp", "ppsspp", setOf("com.dsemu.drastic"))
        choice as ExternalChoice.Missing
        assertEquals("PPSSPP", choice.emulator.label)
    }

    @Test
    fun `the table lists only known systems with unique ids and packages`() {
        val ids = EXTERNAL_EMULATORS.map { it.id }
        assertEquals(ids.distinct(), ids)
        val packages = EXTERNAL_EMULATORS.flatMap { row -> row.apps.map { it.packageName } }
        assertEquals(packages.distinct(), packages)
        for (row in EXTERNAL_EMULATORS) {
            assertTrue("${row.id} has no app", row.apps.isNotEmpty())
            assertTrue("${row.id} has no system", row.systems.isNotEmpty())
            assertTrue("${row.id} lists an unknown system", KNOWN_SYSTEMS.containsAll(row.systems))
        }
        assertTrue("ids must be lowercase", ids.all { it == it.lowercase() })
    }

    @Test
    fun `the manifest queries every package of the table`() {
        val manifest = java.io.File("src/main/AndroidManifest.xml").readText()
        val queried = Regex("<package android:name=\"([^\"]+)\"").findAll(manifest).map { it.groupValues[1] }.toSet()
        val packages = EXTERNAL_EMULATORS.flatMap { row -> row.apps.map { it.packageName } }.toSet()
        assertEquals(packages, queried)
    }
}
