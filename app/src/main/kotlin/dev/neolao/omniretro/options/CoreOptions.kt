package dev.neolao.omniretro.options

/**
 * One option a core declares. [values] are the allowed values, the first being the core's default; empty when the core
 * did not list them, which makes the option free text that is not edited. [default] is what the core starts with.
 */
data class CoreOption(
    val key: String,
    val label: String,
    val values: List<String>,
    val default: String,
) {
    val editable: Boolean get() = values.isNotEmpty()

    fun allows(value: String): Boolean = values.isEmpty() || value in values
}

/**
 * The option declared as [key] with the [current] value and the libretro description "Label; value1|value2": the
 * first value is the default. Without values, the default is the current value.
 */
fun parseOption(
    key: String,
    current: String,
    description: String,
): CoreOption {
    val separator = description.indexOf(';')
    if (separator < 0) {
        return CoreOption(key, labelOr(description, key), emptyList(), current)
    }
    val label = labelOr(description.substring(0, separator), key)
    val values =
        description
            .substring(separator + 1)
            .split('|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    if (values.isEmpty()) {
        return CoreOption(key, label, emptyList(), current)
    }
    return CoreOption(key, label, values, values.first())
}

private fun labelOr(
    text: String,
    key: String,
): String {
    val label = text.trim()
    if (label.isEmpty()) {
        return key
    }
    return label
}

/**
 * The value of every catalog option: the core default, replaced by the system value, replaced by the game value. A key
 * outside the catalog and a value the option does not allow are ignored.
 */
fun effectiveOptions(
    catalog: List<CoreOption>,
    system: Map<String, String>,
    game: GameOverrides,
): Map<String, String> {
    val effective = LinkedHashMap<String, String>()
    for (option in catalog) {
        var value = option.default
        for (layer in listOf(system, game.options)) {
            val chosen = layer[option.key]
            if (chosen != null && option.allows(chosen)) {
                value = chosen
            }
        }
        effective[option.key] = value
    }
    return effective
}

/** The [effective] values that differ from the core default: all the core needs to be told. */
fun valuesToApply(
    catalog: List<CoreOption>,
    effective: Map<String, String>,
): Map<String, String> {
    val changed = LinkedHashMap<String, String>()
    for (option in catalog) {
        val value = effective[option.key]
        if (value != null && value != option.default) {
            changed[option.key] = value
        }
    }
    return changed
}
