package dev.neolao.omniretro.touch

private const val VERSION = "v1"
private const val SEPARATOR = ";"
private const val FIELD_SEPARATOR = ":"
private const val FIELD_COUNT = 4

/** The layout as text: the version, then one `control:x:y:size` entry per control. */
fun CustomLayout.encode(): String {
    val entries =
        spots.map {
                (control, spot) ->
            listOf(control.name, spot.x, spot.y, spot.size).joinToString(FIELD_SEPARATOR)
        }
    return (listOf(VERSION) + entries).joinToString(SEPARATOR)
}

/** The layout [encode] wrote, or null for anything else: no text, another version, a missing control, a bad value. */
fun decodeCustomLayout(text: String?): CustomLayout? {
    if (text == null) {
        return null
    }
    val parts = text.split(SEPARATOR)
    if (parts.first() != VERSION) {
        return null
    }
    val entries = parts.drop(1).map { decodeEntry(it) }
    if (entries.any { it == null }) {
        return null
    }
    val spots = entries.filterNotNull().toMap()
    if (spots.keys != TouchControl.entries.toSet() || spots.size != entries.size) {
        return null
    }
    return CustomLayout(spots)
}

private fun decodeEntry(entry: String): Pair<TouchControl, ControlSpot>? {
    val fields = entry.split(FIELD_SEPARATOR)
    if (fields.size != FIELD_COUNT) {
        return null
    }
    val control = TouchControl.entries.firstOrNull { it.name == fields[0] }
    val x = fields[1].toFloatOrNull()
    val y = fields[2].toFloatOrNull()
    val size = fields[3].toFloatOrNull()
    if (control == null || x == null || y == null || size == null) {
        return null
    }
    if (x !in 0f..1f || y !in 0f..1f || size !in MIN_SIZE_FACTOR..MAX_SIZE_FACTOR) {
        return null
    }
    return control to ControlSpot(x, y, size)
}
