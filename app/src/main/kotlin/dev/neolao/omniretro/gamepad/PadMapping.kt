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
 * no input. The keys are the roles the console has, and no input serves two roles.
 */
data class PadMapping(
    val inputs: Map<Role, Int?>,
)

sealed interface Assignment {
    data class Done(
        val mapping: PadMapping,
    ) : Assignment

    /** The input already serves [role]; nothing changed. */
    data class Taken(
        val role: Role,
    ) : Assignment
}

private fun PadMapping.holderOf(
    input: Int,
    except: Role,
): Role? = inputs.entries.firstOrNull { it.key != except && it.value == input }?.key

/** [role] on [input], unless another role holds it. A role the mapping does not have is left alone. */
fun assign(
    mapping: PadMapping,
    role: Role,
    input: Int,
): Assignment {
    if (role !in mapping.inputs || mapping.inputs[role] == input) {
        return Assignment.Done(mapping)
    }
    val holder = mapping.holderOf(input, role)
    if (holder != null) {
        return Assignment.Taken(holder)
    }
    return Assignment.Done(PadMapping(mapping.inputs + (role to input)))
}

/** A swap gives [holder] the former input of [role], so it needs one unless [holder] may be none. */
fun canSwap(
    mapping: PadMapping,
    role: Role,
    holder: Role,
): Boolean = mapping.inputs[role] != null || holder.mayBeNone()

/**
 * [role] on [input], the role that held it taking [role]'s former input. Unchanged when that would leave a game
 * button or Pause without input.
 */
fun swap(
    mapping: PadMapping,
    role: Role,
    input: Int,
): PadMapping {
    val holder = mapping.holderOf(input, role)
    if (holder == null) {
        return (assign(mapping, role, input) as Assignment.Done).mapping
    }
    if (!canSwap(mapping, role, holder)) {
        return mapping
    }
    val former = mapping.inputs[role]
    return PadMapping(mapping.inputs + (role to input) + (holder to former))
}

/** [role] with no input; unchanged for a role that must keep one. */
fun clear(
    mapping: PadMapping,
    role: Role,
): PadMapping {
    if (!role.mayBeNone() || role !in mapping.inputs) {
        return mapping
    }
    return PadMapping(mapping.inputs + (role to null))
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
