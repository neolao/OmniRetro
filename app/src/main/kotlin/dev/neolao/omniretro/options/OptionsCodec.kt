package dev.neolao.omniretro.options

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.display.clampBandWidth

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

/** Text of game overrides: a version line, then `o TAB key TAB value`, `d TAB field TAB id` and `t TAB field TAB value` (tilt) and `m TAB adapter TAB id` lines. */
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
    display.ds.portrait.layout
        ?.let { lines.add("d${SEPARATOR}dsLayoutPortrait$SEPARATOR${it.id}") }
    display.ds.landscape.layout
        ?.let { lines.add("d${SEPARATOR}dsLayoutLandscape$SEPARATOR${it.id}") }
    display.ds.portrait.swap
        ?.let { lines.add("d${SEPARATOR}dsSwapPortrait$SEPARATOR$it") }
    display.ds.landscape.swap
        ?.let { lines.add("d${SEPARATOR}dsSwapLandscape$SEPARATOR$it") }
    display.ds.hybridRatio?.let { lines.add("d${SEPARATOR}dsHybrid$SEPARATOR${it.id}") }
    display.ds.gap?.let { lines.add("d${SEPARATOR}dsGap$SEPARATOR${it.id}") }
    display.sideBands?.let { lines.add("d${SEPARATOR}bands$SEPARATOR$it") }
    display.sideBandWidth?.let { lines.add("d${SEPARATOR}bandWidth$SEPARATOR$it") }
    display.picturePosition?.let { lines.add("d${SEPARATOR}position$SEPARATOR${it.id}") }
    if (display.consoleHeld != ConsoleHeld.HORIZONTALLY) {
        lines.add("d${SEPARATOR}consoleHeld$SEPARATOR${display.consoleHeld.id}")
    }
    if (game.tilt.control != TiltControl.OFF) {
        lines.add("t${SEPARATOR}control$SEPARATOR${game.tilt.control.id}")
    }
    if (game.tilt.angle != TiltSetting.DEFAULT_ANGLE) {
        lines.add("t${SEPARATOR}angle$SEPARATOR${game.tilt.angle}")
    }
    if (game.multitap != Multitap.NONE) {
        lines.add("m${SEPARATOR}adapter$SEPARATOR${game.multitap.id}")
    }
    return lines.joinToString("\n")
}

/** The overrides of [text]; none when it is missing, of another version or unreadable; an unknown display id is ignored. */
fun decodeGameOverrides(text: String?): GameOverrides {
    val lines = bodyLines(text) ?: return GameOverrides.NONE
    val options = LinkedHashMap<String, String>()
    var display = DisplayOverrides.NONE
    var tilt = TiltSetting.OFF
    var multitap = Multitap.NONE
    for (line in lines) {
        val fields = line.split(SEPARATOR)
        if (fields.size != 3) {
            return GameOverrides.NONE
        }
        when (fields[0]) {
            "o" -> options[fields[1]] = fields[2]
            "d" -> display = withDisplayField(display, fields[1], fields[2])
            "t" -> tilt = withTiltField(tilt, fields[1], fields[2])
            "m" -> multitap = Multitap.fromId(fields[2])
            else -> return GameOverrides.NONE
        }
    }
    return GameOverrides(options, display, tilt, multitap)
}

private fun withTiltField(
    tilt: TiltSetting,
    field: String,
    value: String,
): TiltSetting =
    when (field) {
        "control" -> tilt.copy(control = TiltControl.fromId(value))
        "angle" -> tilt.copy(angle = TiltSetting.angleFromText(value))
        else -> tilt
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
        "dsLayoutPortrait" -> display.copy(ds = withDsLayout(display.ds, false, id))
        "dsLayoutLandscape" -> display.copy(ds = withDsLayout(display.ds, true, id))
        "dsSwapPortrait" -> display.copy(ds = withDsSwap(display.ds, false, id))
        "dsSwapLandscape" -> display.copy(ds = withDsSwap(display.ds, true, id))
        "dsHybrid" -> display.copy(ds = display.ds.copy(hybridRatio = DsHybridRatio.fromId(id)))
        "dsGap" -> display.copy(ds = display.ds.copy(gap = DsGap.fromId(id)))
        "bands" -> display.copy(sideBands = id.toBooleanStrictOrNull())
        "position" -> display.copy(picturePosition = PicturePosition.fromId(id))
        "consoleHeld" -> display.copy(consoleHeld = ConsoleHeld.fromId(id))
        "bandWidth" -> display.copy(sideBandWidth = id.toIntOrNull()?.let(::clampBandWidth))
        // Written before the layout had an orientation: read for both, never written again.
        "dsLayout" -> display.copy(ds = display.ds.onTop(DsOverrides.legacy(DsLayout.fromId(id), null)))
        "dsSwap" -> display.copy(ds = display.ds.onTop(DsOverrides.legacy(null, id.toBooleanStrictOrNull())))
        else -> display
    }

private fun withDsLayout(
    ds: DsOverrides,
    landscape: Boolean,
    id: String,
): DsOverrides = ds.withHalf(landscape, ds.half(landscape).copy(layout = DsLayout.fromId(id)))

private fun withDsSwap(
    ds: DsOverrides,
    landscape: Boolean,
    id: String,
): DsOverrides = ds.withHalf(landscape, ds.half(landscape).copy(swap = id.toBooleanStrictOrNull()))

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
