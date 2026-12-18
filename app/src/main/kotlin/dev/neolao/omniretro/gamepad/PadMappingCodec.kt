package dev.neolao.omniretro.gamepad

import java.net.URLDecoder
import java.net.URLEncoder

private const val VERSION = "pad-mappings-v1"
private const val LINE = "\n"
private const val FIELD = "\t"
private const val NONE = "none"
private const val CHORD = "PauseChord"
private const val CHORD_JOIN = "+"

private fun Role.id(): String =
    when (this) {
        is Role.Game -> button.name
        Role.Pause -> "Pause"
        Role.FastForward -> "FastForward"
        Role.Rewind -> "Rewind"
        Role.DsScreen -> "DsScreen"
    }

/** Every pad model's mapping of one console as text: one line per pad, its escaped name then `role=input` fields. */
fun encodeMappings(mappings: Map<String, PadMapping>): String {
    val lines = mutableListOf(VERSION)
    for ((padName, mapping) in mappings) {
        val fields = mutableListOf(escape(padName))
        for ((role, input) in mapping.inputs) {
            fields += "${role.id()}=${input ?: NONE}"
        }
        mapping.pauseChord?.let { fields += "$CHORD=${it.first}$CHORD_JOIN${it.second}" }
        lines += fields.joinToString(FIELD)
    }
    return lines.joinToString(LINE)
}

/**
 * The tables [encodeMappings] wrote, each repaired against [default] (the mapping of a pad never edited, which gives
 * the roles the console has): an entry that is missing, unreadable, none for a role that needs an input, or on an
 * input another role has taken falls back to the default's. Nothing readable gives no table.
 */
fun decodeMappings(
    text: String?,
    default: PadMapping,
): Map<String, PadMapping> {
    if (text.isNullOrEmpty()) {
        return emptyMap()
    }
    val lines = text.split(LINE)
    if (lines.first() != VERSION) {
        return emptyMap()
    }
    val result = linkedMapOf<String, PadMapping>()
    for (line in lines.drop(1)) {
        val fields = line.split(FIELD)
        val padName = unescapeOrNull(fields.first())
        if (padName != null) {
            result[padName] = repair(fields.drop(1), default)
        }
    }
    return result
}

private fun repair(
    entries: List<String>,
    default: PadMapping,
): PadMapping {
    val stored = entries.associate { it.substringBefore('=') to it.substringAfter('=', "") }
    val taken = mutableSetOf<Int>()
    val kept = linkedMapOf<Role, Int?>()
    for (role in default.inputs.keys) {
        val value = stored[role.id()]
        val input = value?.toIntOrNull()
        val readable = input != null || (value == NONE && role.mayBeNone())
        if (readable && (input == null || taken.add(input))) {
            kept[role] = input
        }
    }
    val inputs = linkedMapOf<Role, Int?>()
    for ((role, defaultInput) in default.inputs) {
        inputs[role] = if (role in kept) kept[role] else defaultInput
    }
    val used = inputs.values.filterNotNull()
    if (used.size != used.toSet().size) {
        return default
    }
    val chord = chordFrom(stored[CHORD], default.pauseChord)
    if (chord == null) {
        return PadMapping(inputs)
    }
    return PadMapping(inputs).withChord(chord)
}

/** The chord written as `a+b`; [default] when it is missing, unreadable or the same key twice. */
private fun chordFrom(
    text: String?,
    default: Pair<Int, Int>?,
): Pair<Int, Int>? {
    val first = text?.substringBefore(CHORD_JOIN)?.toIntOrNull()
    val second = text?.substringAfter(CHORD_JOIN, "")?.toIntOrNull()
    if (first == null || second == null || first == second) {
        return default
    }
    return chordOf(first, second)
}

private fun escape(text: String): String = URLEncoder.encode(text, Charsets.UTF_8.name())

private fun unescapeOrNull(text: String): String? =
    try {
        URLDecoder.decode(text, Charsets.UTF_8.name())
    } catch (_: IllegalArgumentException) {
        null
    }
