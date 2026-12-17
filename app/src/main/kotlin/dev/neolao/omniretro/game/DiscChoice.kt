package dev.neolao.omniretro.game

/** One disc of the game for the "Change disc" list: its 1-based [number] and, when the launch knows it, its [name]. */
data class DiscChoice(
    val number: Int,
    val name: String?,
)

/**
 * The [count] discs of the game, named from the launch's [discNames] (one entry per disc, in disc order, with its extension)
 * when exactly [count] of them are known, else by number only.
 */
fun discChoices(
    count: Int,
    discNames: List<String>,
): List<DiscChoice> {
    val known = discNames.size == count
    return List(count) { index ->
        var name: String? = null
        if (known) {
            name = discNames[index].substringBeforeLast('.')
        }
        DiscChoice(index + 1, name)
    }
}

/**
 * The disc to put in the drive before a state is restored: the [stored] one of the state, when the core has several discs
 * ([count]), has that one and holds another [current] one; null when nothing has to change.
 */
fun discToInsert(
    stored: Int?,
    count: Int,
    current: Int,
): Int? {
    if (stored == null || count < 2 || stored !in 0 until count || stored == current) {
        return null
    }
    return stored
}

/** What the core did with a state to restore: took it, refused it, or did not answer in time (its queued call may still run). */
enum class RestoreOutcome { Restored, Refused, NoAnswer }

/**
 * The disc to put back after a restore: the [previous] one when a swap to [inserted] was made and the core refused the state,
 * null otherwise; a restore with no answer queues nothing, as the core may still take the state.
 */
fun discToPutBack(
    previous: Int,
    inserted: Int?,
    outcome: RestoreOutcome,
): Int? {
    if (outcome != RestoreOutcome.Refused || inserted == null) {
        return null
    }
    return previous
}
