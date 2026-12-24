package dev.neolao.omniretro.settings

import dev.neolao.omniretro.external.ExternalChoice
import dev.neolao.omniretro.external.emulatorsFor
import dev.neolao.omniretro.rom.Core
import org.junit.Assert.assertEquals
import org.junit.Test

class EmulatorChoicesTest {
    private val gbApps = emulatorsFor("gb")
    private val app = gbApps[0]
    private val second = gbApps[1]

    @Test
    fun `a console with one core keeps a single built in entry before the apps`() {
        val nesApps = emulatorsFor("nes")
        val choices = emulatorChoicesOf("nes", Core.FCEUMM, ExternalChoice.BuiltIn, nesApps)
        assertEquals(
            listOf(EmulatorEntry.OnlyCore(Core.FCEUMM)) + nesApps.map { EmulatorEntry.App(it) },
            choices.entries,
        )
        assertEquals(0, choices.selected)
    }

    @Test
    fun `a console with two cores lists them default first before the apps`() {
        val choices = emulatorChoicesOf("gb", Core.GAMBATTE, ExternalChoice.BuiltIn, gbApps)
        val expected =
            listOf(EmulatorEntry.BuiltIn(Core.GAMBATTE, true), EmulatorEntry.BuiltIn(Core.MGBA, false)) +
                gbApps.map { EmulatorEntry.App(it) }
        assertEquals(expected, choices.entries)
    }

    @Test
    fun `the default core is selected when it is the chosen one`() {
        assertEquals(0, emulatorChoicesOf("gb", Core.GAMBATTE, ExternalChoice.BuiltIn, gbApps).selected)
    }

    @Test
    fun `the other core is selected when chosen`() {
        assertEquals(1, emulatorChoicesOf("gb", Core.MGBA, ExternalChoice.BuiltIn, gbApps).selected)
    }

    @Test
    fun `an external app is selected after the cores whatever core is chosen`() {
        val launch = ExternalChoice.Launch(app, app.apps.first())
        assertEquals(2, emulatorChoicesOf("gb", Core.MGBA, launch, gbApps).selected)
        assertEquals(2, emulatorChoicesOf("gb", Core.GAMBATTE, launch, gbApps).selected)
        assertEquals(1, emulatorChoicesOf("nes", Core.FCEUMM, launch, listOf(app)).selected)
    }

    @Test
    fun `the second offered app is selected two places further`() {
        val launch = ExternalChoice.Launch(second, second.apps.first())
        assertEquals(3, emulatorChoicesOf("gb", Core.GAMBATTE, launch, listOf(app, second)).selected)
    }

    @Test
    fun `a missing app selects nothing`() {
        assertEquals(-1, emulatorChoicesOf("gb", Core.MGBA, ExternalChoice.Missing(app), gbApps).selected)
    }

    @Test
    fun `an app that is not offered selects nothing`() {
        val launch = ExternalChoice.Launch(second, second.apps.first())
        assertEquals(-1, emulatorChoicesOf("gb", Core.MGBA, launch, listOf(app)).selected)
    }

    @Test
    fun `an unknown console offers nothing`() {
        val choices = emulatorChoicesOf("unknown", null, ExternalChoice.BuiltIn, emptyList())
        assertEquals(EmulatorChoices(emptyList(), -1), choices)
    }
}
