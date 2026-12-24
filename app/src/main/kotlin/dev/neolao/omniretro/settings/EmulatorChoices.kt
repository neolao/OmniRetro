package dev.neolao.omniretro.settings

import dev.neolao.omniretro.external.ExternalChoice
import dev.neolao.omniretro.external.ExternalEmulator
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.coresOf

/** One line of the Emulator dialog. */
sealed interface EmulatorEntry {
    /** The only core of a console, shown as "built in". */
    data class OnlyCore(
        val core: Core,
    ) : EmulatorEntry

    /** One of the several cores of a console. */
    data class BuiltIn(
        val core: Core,
        val isDefault: Boolean,
    ) : EmulatorEntry

    data class App(
        val emulator: ExternalEmulator,
    ) : EmulatorEntry
}

/** The lines of the Emulator dialog and the index of the one in force, -1 when none is. */
data class EmulatorChoices(
    val entries: List<EmulatorEntry>,
    val selected: Int,
)

/** The cores of [system] then the installed [offered] apps; [choice] and [chosenCore] say which is in force. */
fun emulatorChoicesOf(
    system: String,
    chosenCore: Core?,
    choice: ExternalChoice,
    offered: List<ExternalEmulator>,
): EmulatorChoices {
    val cores = coresOf(system)
    val entries = coreEntriesOf(cores) + offered.map { EmulatorEntry.App(it) }
    val selected =
        when (choice) {
            ExternalChoice.BuiltIn -> cores.indexOf(chosenCore)
            is ExternalChoice.Launch -> entries.indexOf(EmulatorEntry.App(choice.emulator))
            // A missing emulator is not offered: nothing is shown as in force.
            is ExternalChoice.Missing -> -1
        }
    return EmulatorChoices(entries, selected)
}

private fun coreEntriesOf(cores: List<Core>): List<EmulatorEntry> {
    if (cores.size == 1) {
        return listOf(EmulatorEntry.OnlyCore(cores.first()))
    }
    return cores.map { EmulatorEntry.BuiltIn(it, isDefault = it == cores.first()) }
}
