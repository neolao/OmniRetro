package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality

private const val VERSION = "v1"
private const val SEPARATOR = '\t'
private const val VALUE_SEPARATOR = "|"

/** Text of the catalog: a version line, then `key TAB label TAB default TAB value|value` per option. */
fun encodeCatalog(catalog: List<CoreOption>): String {
    val lines = mutableListOf(VERSION)
    for (option in catalog) {
        val fields = listOf(option.key, flat(option.label), option.default, option.values.joinToString(VALUE_SEPARATOR))
        lines.add(fields.joinToString(SEPARATOR.toString()))
    }
    return lines.joinToString("\n")
}

/** The catalog of [text]; empty when it is missing, of another version or unreadable. */
fun decodeCatalog(text: String?): List<CoreOption> {
    val lines = bodyLines(text) ?: return emptyList()
    val catalog = mutableListOf<CoreOption>()
    for (line in lines) {
        val fields = line.split(SEPARATOR)
        if (fields.size != 4) {
            return emptyList()
        }
        val values = fields[3].split(VALUE_SEPARATOR).filter { it.isNotEmpty() }
        catalog.add(CoreOption(fields[0], fields[1], values, fields[2]))
    }
    return catalog
}

/** Text of option values: a version line, then `key TAB value` per entry. */
fun encodeValues(values: Map<String, String>): String {
    val lines = mutableListOf(VERSION)
    for ((key, value) in values) {
        lines.add("${flat(key)}$SEPARATOR${flat(value)}")
    }
    return lines.joinToString("\n")
}

/** The values of [text]; empty when it is missing, of another version or unreadable. */
fun decodeValues(text: String?): Map<String, String> {
    val lines = bodyLines(text) ?: return emptyMap()
    val values = LinkedHashMap<String, String>()
    for (line in lines) {
        val fields = line.split(SEPARATOR)
        if (fields.size != 2) {
            return emptyMap()
        }
        values[fields[0]] = fields[1]
    }
    return values
}

/** Text of game overrides: a version line, then `o TAB key TAB value` and `d TAB field TAB id` lines. */
fun encodeGameOverrides(game: GameOverrides): String {
    val lines = mutableListOf(VERSION)
    for ((key, value) in game.options) {
        lines.add("o$SEPARATOR${flat(key)}$SEPARATOR${flat(value)}")
    }
    val display = game.display
    display.filter?.let { lines.add("d${SEPARATOR}filter$SEPARATOR${it.id}") }
    display.hdMode?.let { lines.add("d${SEPARATOR}hd$SEPARATOR$it") }
    display.hdQuality?.let { lines.add("d${SEPARATOR}quality$SEPARATOR${it.id}") }
    display.aspect?.let { lines.add("d${SEPARATOR}aspect$SEPARATOR${it.id}") }
    display.integerScaling?.let { lines.add("d${SEPARATOR}integer$SEPARATOR$it") }
    display.dsLayout?.let { lines.add("d${SEPARATOR}dsLayout$SEPARATOR${it.id}") }
    display.dsSwap?.let { lines.add("d${SEPARATOR}dsSwap$SEPARATOR$it") }
    return lines.joinToString("\n")
}

/** The overrides of [text]; none when it is missing, of another version or unreadable; an unknown display id is ignored. */
fun decodeGameOverrides(text: String?): GameOverrides {
    val lines = bodyLines(text) ?: return GameOverrides.NONE
    val options = LinkedHashMap<String, String>()
    var display = DisplayOverrides.NONE
    for (line in lines) {
        val fields = line.split(SEPARATOR)
        if (fields.size != 3) {
            return GameOverrides.NONE
        }
        when (fields[0]) {
            "o" -> options[fields[1]] = fields[2]
            "d" -> display = withDisplayField(display, fields[1], fields[2])
            else -> return GameOverrides.NONE
        }
    }
    return GameOverrides(options, display)
}

private fun withDisplayField(
    display: DisplayOverrides,
    field: String,
    id: String,
): DisplayOverrides =
    when (field) {
        "filter" -> display.copy(filter = Filter.fromId(id))
        "hd" -> display.copy(hdMode = id.toBooleanStrictOrNull())
        "quality" -> display.copy(hdQuality = HdQuality.fromId(id))
        "aspect" -> display.copy(aspect = AspectRatio.fromId(id))
        "integer" -> display.copy(integerScaling = id.toBooleanStrictOrNull())
        "dsLayout" -> display.copy(dsLayout = DsLayout.fromId(id))
        "dsSwap" -> display.copy(dsSwap = id.toBooleanStrictOrNull())
        else -> display
    }

/** The lines after the version line, or null when the text is missing or not of this version. */
private fun bodyLines(text: String?): List<String>? {
    if (text == null) {
        return null
    }
    val lines = text.split("\n")
    if (lines.first() != VERSION) {
        return null
    }
    return lines.drop(1).filter { it.isNotEmpty() }
}

/** The text on one line without the separators, so it cannot break the format. */
private fun flat(text: String): String = text.replace(Regex("[\t\n\r]"), " ")
