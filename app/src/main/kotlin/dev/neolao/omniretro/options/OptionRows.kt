package dev.neolao.omniretro.options

private const val RESTART_MARK = "(Restart)"

/** Where an option's effective value comes from. */
enum class OptionSource { Default, System, Game }

/** One editable option with the value in force for a game and where that value comes from. */
data class OptionRow(
    val option: CoreOption,
    val value: String,
    val source: OptionSource,
)

/** An option whose label says "(Restart)" only takes effect after the game restarts. */
val CoreOption.needsRestart: Boolean get() = label.contains(RESTART_MARK)

/** The rows of the editable options of [catalog] for a game; an option without listed values is not edited. */
fun optionRows(
    catalog: List<CoreOption>,
    system: Map<String, String>,
    game: GameOverrides,
): List<OptionRow> {
    val rows = mutableListOf<OptionRow>()
    for (option in catalog) {
        if (!option.editable) {
            continue
        }
        rows.add(rowOf(option, system, game))
    }
    return rows
}

/** The rows of the editable options of [catalog] as the system sets them, ignoring a stored value that is not allowed. */
fun systemRows(
    catalog: List<CoreOption>,
    system: Map<String, String>,
): List<OptionRow> = optionRows(catalog, system, GameOverrides.NONE)

private fun rowOf(
    option: CoreOption,
    system: Map<String, String>,
    game: GameOverrides,
): OptionRow {
    val gameValue = game.options[option.key]
    if (gameValue != null && option.allows(gameValue)) {
        return OptionRow(option, gameValue, OptionSource.Game)
    }
    val systemValue = system[option.key]
    if (systemValue != null && option.allows(systemValue)) {
        return OptionRow(option, systemValue, OptionSource.System)
    }
    return OptionRow(option, option.default, OptionSource.Default)
}

/** One entry of an option's choice list; a null [value] is "Use system value". */
data class ValueChoice(
    val value: String?,
    val isDefault: Boolean,
)

/** The system choice list: every allowed value, the core default marked. */
fun systemChoices(option: CoreOption): List<ValueChoice> = option.values.map { ValueChoice(it, it == option.default) }

/** The game choice list: "Use system value" first, then the system choices. */
fun gameChoices(option: CoreOption): List<ValueChoice> = listOf(ValueChoice(null, false)) + systemChoices(option)

/** What to store as the system value when [chosen] is picked: nothing for the core default. */
fun systemValueToStore(
    option: CoreOption,
    chosen: String,
): String? {
    if (chosen == option.default) {
        return null
    }
    return chosen
}

/** The game's overrides with [key] set to [value], or cleared when [value] is null. */
fun withOption(
    game: GameOverrides,
    key: String,
    value: String?,
): GameOverrides {
    val options = LinkedHashMap(game.options)
    if (value == null) {
        options.remove(key)
    } else {
        options[key] = value
    }
    return game.copy(options = options)
}

/** The effective values that differ between the game as it was and as it becomes: what the running core must be told. */
fun changedValues(
    catalog: List<CoreOption>,
    system: Map<String, String>,
    before: GameOverrides,
    after: GameOverrides,
): Map<String, String> {
    val old = effectiveOptions(catalog, system, before)
    val new = effectiveOptions(catalog, system, after)
    val changed = LinkedHashMap<String, String>()
    for ((key, value) in new) {
        if (old[key] != value) {
            changed[key] = value
        }
    }
    return changed
}

/** One entry of a display override list; a null [value] follows the system. */
data class OverrideChoice<T>(
    val value: T?,
    val selected: Boolean,
)

/** "System" first, then each of [values]; the entry equal to [current] is selected (null selects "System"). */
fun <T> overrideChoices(
    values: List<T>,
    current: T?,
): List<OverrideChoice<T>> {
    val choices = mutableListOf(OverrideChoice<T>(null, current == null))
    for (value in values) {
        choices.add(OverrideChoice(value, value == current))
    }
    return choices
}
