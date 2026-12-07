package dev.neolao.omniretro.touch

private const val V1 = "v1"
private const val V2 = "v2"
private const val SEPARATOR = ";"
private const val FIELD_SEPARATOR = ":"
private const val LIST_SEPARATOR = ","
private const val HIDE = "hide"
private const val HIDE_PREFIX = "$HIDE$FIELD_SEPARATOR"
private const val COMBO = "combo"
private const val ACTION = "action"
private const val SPOT_FIELD_COUNT = 4
private const val HIDE_FIELD_COUNT = 2
private const val ADDED_FIELD_COUNT = 6

/**
 * The layout as text: the version, then one `control:x:y:size` entry per shown default control, one `hide:control`
 * entry per hidden one, and one `combo:id:button,button:x:y:size` or `action:id:action:x:y:size` entry per added button.
 */
fun CustomLayout.encode(): String {
    val entries = mutableListOf(V2)
    for ((control, spot) in spots) {
        entries += entryOf(control, spot)
    }
    for (control in hidden) {
        entries += listOf(HIDE, control.name).joinToString(FIELD_SEPARATOR)
    }
    return entries.joinToString(SEPARATOR)
}

private fun entryOf(
    control: TouchControl,
    spot: ControlSpot,
): String {
    val spotFields = listOf(spot.x, spot.y, spot.size)
    return when (control) {
        is TouchControl.Default -> listOf(control.name) + spotFields
        is TouchControl.Combo ->
            listOf(COMBO, control.id, control.buttons.sorted().joinToString(LIST_SEPARATOR)) + spotFields
        is TouchControl.Action -> listOf(ACTION, control.id, control.action.name) + spotFields
    }.joinToString(FIELD_SEPARATOR)
}

/**
 * The layout [encode] wrote for a console with [pad], or null for anything else: no text, another version, a control
 * the pad has not or a missing one, a bad value.
 */
fun decodeCustomLayout(
    text: String?,
    pad: List<TouchControl.Default>,
): CustomLayout? {
    if (text == null) {
        return null
    }
    val parts = text.split(SEPARATOR)
    val version = parts.first()
    if (version != V1 && version != V2) {
        return null
    }
    val entries = parts.drop(1)
    if (version == V1) {
        return decodeEntries(emptyList(), entries, pad)?.takeIf { it.added.isEmpty() }
    }
    val isHide = { entry: String -> entry.startsWith(HIDE_PREFIX) }
    return decodeEntries(entries.filter(isHide), entries.filterNot(isHide), pad)
}

private fun decodeEntries(
    hideEntries: List<String>,
    spotEntries: List<String>,
    pad: List<TouchControl.Default>,
): CustomLayout? {
    val hidden = hideEntries.map { decodeHidden(it, pad) }
    val decoded = spotEntries.map { decodeEntry(it, pad) }
    if (hidden.any { it == null } || decoded.any { it == null }) {
        return null
    }
    val hiddenSet = hidden.filterNotNull().toSet()
    val spots = decoded.filterNotNull().toMap()
    val layout = CustomLayout(spots, hiddenSet)
    if (!isValid(layout, hidden.size, decoded.size, pad)) {
        return null
    }
    return layout
}

private fun isValid(
    layout: CustomLayout,
    hideCount: Int,
    spotCount: Int,
    pad: List<TouchControl.Default>,
): Boolean {
    val shownDefaults =
        layout.spots.keys
            .filterIsInstance<TouchControl.Default>()
            .toSet()
    val ids = layout.added.map { idOf(it) }
    return layout.hidden.size == hideCount &&
        layout.spots.size == spotCount &&
        shownDefaults + layout.hidden == pad.toSet() &&
        shownDefaults.intersect(layout.hidden).isEmpty() &&
        layout.added.size <= MAX_ADDED_BUTTONS &&
        ids.toSet().size == ids.size
}

private fun decodeHidden(
    entry: String,
    pad: List<TouchControl.Default>,
): TouchControl.Default? {
    val fields = entry.split(FIELD_SEPARATOR)
    if (fields.size != HIDE_FIELD_COUNT) {
        return null
    }
    return pad.firstOrNull { it.name == fields[1] }
}

private fun decodeEntry(
    entry: String,
    pad: List<TouchControl.Default>,
): Pair<TouchControl, ControlSpot>? {
    val fields = entry.split(FIELD_SEPARATOR)
    val control = controlOf(fields, pad)
    if (control == null) {
        return null
    }
    val spot = spotOf(fields.takeLast(SPOT_FIELD_COUNT - 1))
    if (spot == null) {
        return null
    }
    return control to spot
}

/** The control an entry's leading fields name, or null when they name none or the entry has the wrong length. */
private fun controlOf(
    fields: List<String>,
    pad: List<TouchControl.Default>,
): TouchControl? {
    if (fields.size == SPOT_FIELD_COUNT) {
        return pad.firstOrNull { it.name == fields[0] }
    }
    if (fields.size != ADDED_FIELD_COUNT) {
        return null
    }
    val id = fields[1].toIntOrNull()
    if (id == null) {
        return null
    }
    if (fields[0] == COMBO) {
        return comboOf(id, fields[2], pad)
    }
    if (fields[0] == ACTION) {
        return TouchAction.entries.firstOrNull { it.name == fields[2] }?.let { TouchControl.Action(id, it) }
    }
    return null
}

private fun comboOf(
    id: Int,
    names: String,
    pad: List<TouchControl.Default>,
): TouchControl.Combo? {
    val buttons = names.split(LIST_SEPARATOR).map { name -> PadButton.entries.firstOrNull { it.name == name } }
    if (buttons.any { it == null }) {
        return null
    }
    val set = buttons.filterNotNull().toSet()
    if (set.size != buttons.size || set.size < 2 || !comboButtonsOf(pad).containsAll(set)) {
        return null
    }
    return TouchControl.Combo(id, set)
}

private fun spotOf(fields: List<String>): ControlSpot? {
    val x = fields[0].toFloatOrNull()
    val y = fields[1].toFloatOrNull()
    val size = fields[2].toFloatOrNull()
    if (x == null || y == null || size == null) {
        return null
    }
    if (x !in 0f..1f || y !in 0f..1f || size !in MIN_SIZE_FACTOR..MAX_SIZE_FACTOR) {
        return null
    }
    return ControlSpot(x, y, size)
}
