package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.game.rewinds
import dev.neolao.omniretro.gamepad.Assignment
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Role
import dev.neolao.omniretro.gamepad.assign
import dev.neolao.omniretro.gamepad.clear
import dev.neolao.omniretro.gamepad.decodeMappings
import dev.neolao.omniretro.gamepad.defaultMapping
import dev.neolao.omniretro.gamepad.encodeMappings
import dev.neolao.omniretro.gamepad.swap
import dev.neolao.omniretro.gamepad.withChord

private const val MAPPINGS_KEY = "gamepad_mapping_v1_"

/** What a pad never edited does on [system]: the default the game and the gamepad screen both start from. */
fun defaultPadMapping(
    settings: Settings,
    system: String,
): PadMapping =
    defaultMapping(
        system = system,
        fastForward = settings.fastForwardButton.keyCode,
        rewind = settings.rewindButton.keyCode,
        dsScreen = settings.dsScreenButton.keyCode,
        rewindEnabled = settings.rewindEnabled,
        rewinds = rewinds(system),
        isDs = system == DS_SYSTEM,
    )

/**
 * The gamepad mappings of every console, one settings key each holding every pad model the player edited, read fresh
 * at every call. A pad is named by its device name, trimmed. A pad never edited has the default mapping the caller
 * computes from the legacy shortcut settings; the first edit stores the whole table, so a later change of those
 * settings never moves a button the player set. The legacy settings are never written here.
 */
class PadMappings(
    private val store: SettingsFile,
) {
    /** The pad's stored mapping, else [default]. */
    fun mapping(
        system: String,
        padName: String,
        default: PadMapping,
    ): PadMapping = load(system, default)[padName.trim()] ?: default

    /** The pad models with a stored mapping for the console. */
    fun padNames(
        system: String,
        default: PadMapping,
    ): List<String> = load(system, default).keys.toList()

    /** Puts [role] on [input] unless another role holds it, and says which one does. */
    fun assign(
        system: String,
        padName: String,
        default: PadMapping,
        role: Role,
        input: Int,
    ): Assignment {
        var result: Assignment = Assignment.Done(default)
        change(system, default) { tables ->
            val outcome = assign(tables[padName.trim()] ?: default, role, input)
            result = outcome
            when (outcome) {
                is Assignment.Done -> tables + (padName.trim() to outcome.mapping)
                is Assignment.Taken, Assignment.InChord -> tables
            }
        }
        return result
    }

    /** Puts [role] on [input], the role that held it taking the former input of [role]. */
    fun swap(
        system: String,
        padName: String,
        default: PadMapping,
        role: Role,
        input: Int,
    ) = change(system, default) { tables ->
        tables + (padName.trim() to swap(tables[padName.trim()] ?: default, role, input))
    }

    /** Leaves the shortcut [role] without input. */
    fun clear(
        system: String,
        padName: String,
        default: PadMapping,
        role: Role,
    ) = change(system, default) { tables ->
        tables + (padName.trim() to clear(tables[padName.trim()] ?: default, role))
    }

    /** Opens pause on [chord] for the pad; a shortcut on one of its keys is left without input, the rest stays. */
    fun setPauseChord(
        system: String,
        padName: String,
        default: PadMapping,
        chord: Pair<Int, Int>,
    ) = change(system, default) { tables ->
        tables + (padName.trim() to (tables[padName.trim()] ?: default).withChord(chord))
    }

    /** Forgets the pad's stored mapping: it goes back to the default. */
    fun reset(
        system: String,
        padName: String,
        default: PadMapping,
    ) = change(system, default) { tables -> tables - padName.trim() }

    private fun change(
        system: String,
        default: PadMapping,
        edit: (Map<String, PadMapping>) -> Map<String, PadMapping>,
    ) {
        store.update(key(system)) { stored ->
            val tables = edit(decodeMappings(stored, default))
            if (tables.isEmpty()) {
                null
            } else {
                encodeMappings(tables)
            }
        }
    }

    private fun load(
        system: String,
        default: PadMapping,
    ): Map<String, PadMapping> = decodeMappings(store.get(key(system)), default)

    private fun key(system: String): String = "$MAPPINGS_KEY$system"
}
