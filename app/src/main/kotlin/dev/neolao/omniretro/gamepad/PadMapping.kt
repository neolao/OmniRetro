package dev.neolao.omniretro.gamepad

import dev.neolao.omniretro.touch.PadButton

/** What a physical input can do: drive a console button or run a shortcut. */
sealed interface Role {
    data class Game(
        val button: PadButton,
    ) : Role

    data object Pause : Role

    data object FastForward : Role

    data object Rewind : Role

    data object DsScreen : Role
}

/** Only the shortcuts other than Pause can be left without an input. */
fun Role.mayBeNone(): Boolean = this !is Role.Game && this != Role.Pause

/**
 * The physical input (an Android key code) of each role of one console on one pad model; null is a shortcut with
 * no input. The keys are the roles the console has, and no input serves two roles. [pauseChord] is the two inputs
 * that open the pause menu when held together (null: none). They may be keys of game buttons, but never of a shortcut
 * role, Pause excepted: Pause opens the menu either way.
 */
data class PadMapping(
    val inputs: Map<Role, Int?>,
    val pauseChord: Pair<Int, Int>? = null,
)

/** The pause combination of [a] and [b], the greater key code first so the same two keys are always the same pair. */
fun chordOf(
    a: Int,
    b: Int,
): Pair<Int, Int> = maxOf(a, b) to minOf(a, b)

/** The shortcut other than Pause that holds [input]; a game button does not count. */
fun PadMapping.shortcutHolding(input: Int): Role? =
    inputs.entries
        .firstOrNull { it.value == input && it.key.mayBeNone() }
        ?.key

/** True when [input] is one of the two keys of the pause combination. */
fun PadMapping.inChord(input: Int): Boolean = pauseChord?.toList()?.contains(input) == true

/** A shortcut may not sit on a key of the pause combination, which would run it on every pause; a game button and Pause may. */
fun PadMapping.shortcutOnChord(
    role: Role,
    input: Int?,
): Boolean = role.mayBeNone() && input != null && inChord(input)

/**
 * This mapping with [chord] as its pause combination. Every shortcut on one of its keys is left without input, the
 * rest is kept; Pause, which can never be empty, stays where it is.
 */
fun PadMapping.withChord(chord: Pair<Int, Int>): PadMapping {
    val chorded = copy(pauseChord = chord)
    val cleared =
        inputs.mapValues { (role, input) ->
            clearedOnChord(chorded, role, input)
        }
    return chorded.copy(inputs = cleared)
}

private fun clearedOnChord(
    chorded: PadMapping,
    role: Role,
    input: Int?,
): Int? {
    if (chorded.shortcutOnChord(role, input)) {
        return null
    }
    return input
}

sealed interface Assignment {
    data class Done(
        val mapping: PadMapping,
    ) : Assignment

    /** The input already serves [role]; nothing changed. */
    data class Taken(
        val role: Role,
    ) : Assignment

    /** The role to assign is a shortcut and the input a key of the pause combination; nothing changed. */
    data object InChord : Assignment
}

private fun PadMapping.holderOf(
    input: Int,
    except: Role,
): Role? = inputs.entries.firstOrNull { it.key != except && it.value == input }?.key

/** [role] on [input], unless another role holds it or a shortcut would sit on the pause combination. A role the mapping does not have is left alone. */
fun assign(
    mapping: PadMapping,
    role: Role,
    input: Int,
): Assignment {
    if (role !in mapping.inputs || mapping.inputs[role] == input) {
        return Assignment.Done(mapping)
    }
    if (mapping.shortcutOnChord(role, input)) {
        return Assignment.InChord
    }
    val holder = mapping.holderOf(input, role)
    if (holder != null) {
        return Assignment.Taken(holder)
    }
    return Assignment.Done(mapping.copy(inputs = mapping.inputs + (role to input)))
}

/** Whether a swap can go through, else why not. */
sealed interface SwapCheck {
    data object Possible : SwapCheck

    /** The role to move has no input to give its holder, which needs one. */
    data object NeedsInput : SwapCheck

    /** A shortcut would end on a key of the pause combination. */
    data object InChord : SwapCheck
}

/**
 * Whether [role] can take [input] from its holder, who takes the former input of [role]: no shortcut may end on a key
 * of the pause combination, and the holder needs a former input unless it may be none.
 */
fun canSwap(
    mapping: PadMapping,
    role: Role,
    input: Int,
): SwapCheck {
    val former = mapping.inputs[role]
    val holder = mapping.holderOf(input, role)
    if (mapping.shortcutOnChord(role, input)) {
        return SwapCheck.InChord
    }
    if (holder == null) {
        return SwapCheck.Possible
    }
    if (mapping.shortcutOnChord(holder, former)) {
        return SwapCheck.InChord
    }
    if (former == null && !holder.mayBeNone()) {
        return SwapCheck.NeedsInput
    }
    return SwapCheck.Possible
}

/**
 * [role] on [input], the role that held it taking [role]'s former input. Unchanged when that would leave a game
 * button or Pause without input, or would put a shortcut on the pause combination.
 */
fun swap(
    mapping: PadMapping,
    role: Role,
    input: Int,
): PadMapping {
    val holder = mapping.holderOf(input, role)
    if (holder == null) {
        val outcome = assign(mapping, role, input)
        if (outcome is Assignment.Done) {
            return outcome.mapping
        }
        return mapping
    }
    if (canSwap(mapping, role, input) != SwapCheck.Possible) {
        return mapping
    }
    val former = mapping.inputs[role]
    return mapping.copy(inputs = mapping.inputs + (role to input) + (holder to former))
}

/** [role] with no input; unchanged for a role that must keep one. */
fun clear(
    mapping: PadMapping,
    role: Role,
): PadMapping {
    if (!role.mayBeNone() || role !in mapping.inputs) {
        return mapping
    }
    return mapping.copy(inputs = mapping.inputs + (role to null))
}

/** What the game does with a physical input. */
sealed interface Route {
    data class Game(
        val button: PadButton,
    ) : Route

    data object Pause : Route

    data object FastForward : Route

    data object Rewind : Route

    data object DsScreen : Route

    data object Unmapped : Route
}

/** The route of the input [keyCode] (an analog trigger already turned into its key by [AnalogTriggers]). */
fun routeOf(
    mapping: PadMapping,
    keyCode: Int,
): Route {
    val role =
        mapping.inputs.entries
            .firstOrNull { it.value == keyCode }
            ?.key
    return when (role) {
        is Role.Game -> Route.Game(role.button)
        Role.Pause -> Route.Pause
        Role.FastForward -> Route.FastForward
        Role.Rewind -> Route.Rewind
        Role.DsScreen -> Route.DsScreen
        null -> Route.Unmapped
    }
}
