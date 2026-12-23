package dev.neolao.omniretro.share

import dev.neolao.omniretro.display.AspectRatio
import dev.neolao.omniretro.display.ConsoleHeld
import dev.neolao.omniretro.display.DsGap
import dev.neolao.omniretro.display.DsHybridRatio
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.display.Filter
import dev.neolao.omniretro.display.HdQuality
import dev.neolao.omniretro.display.PicturePosition
import dev.neolao.omniretro.display.clampBandWidth
import dev.neolao.omniretro.options.DisplayOverrides
import dev.neolao.omniretro.options.DsOrientationOverride
import dev.neolao.omniretro.options.DsOverrides
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.Multitap
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.options.TiltSetting
import org.json.JSONException
import org.json.JSONObject

private const val FORMAT = "omniretro-game-config"
private const val VERSION = 1
private const val EXTENSION = ".omniretro.json"
private const val FALLBACK_NAME = "game"
private const val MAX_NESTING = 8
private const val MAX_FILE_NAME_BYTES = 255

/** The phone and the app a config was made on. */
data class MadeOn(
    val model: String,
    val manufacturer: String,
    val android: String,
    val omniretro: String,
)

/**
 * What a game config file holds: the game it was made for ([gameKey] is the library game key text), the phone it was made
 * on and the game's [overrides]. The touch layout and the gamepad bindings are personal and never part of it.
 */
data class GameConfig(
    val system: String,
    val core: String,
    val gameName: String,
    val gameKey: String,
    val madeOn: MadeOn,
    val overrides: GameOverrides,
)

/** The text of [config]: a readable JSON object, display fields only when the game overrides them. */
fun encodeConfig(config: GameConfig): String {
    val game = JSONObject().put("name", config.gameName).put("key", config.gameKey)
    val made = config.madeOn
    val madeOn =
        JSONObject()
            .put("model", made.model)
            .put("manufacturer", made.manufacturer)
            .put("android", made.android)
            .put("omniretro", made.omniretro)
    val options = JSONObject()
    for ((key, value) in config.overrides.options) {
        options.put(key, value)
    }
    val root =
        JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("system", config.system)
            .put("core", config.core)
            .put("game", game)
            .put("made_on", madeOn)
            .put("core_options", options)
            .put("display", encodeDisplay(config.overrides.display))
    if (config.overrides.tilt != TiltSetting.OFF) {
        root.put("tilt", encodeTilt(config.overrides.tilt))
    }
    if (config.overrides.multitap != Multitap.NONE) {
        root.put("multitap", config.overrides.multitap.id)
    }
    return root.toString(2)
}

private fun encodeTilt(tilt: TiltSetting): JSONObject =
    JSONObject().put("control", tilt.control.id).put("angle", tilt.angle)

private fun decodeTilt(json: JSONObject?): TiltSetting {
    if (json == null) {
        return TiltSetting.OFF
    }
    return TiltSetting(
        control = TiltControl.fromId(json.opt("control") as? String),
        angle = TiltSetting.snapAngle(json.optInt("angle", TiltSetting.DEFAULT_ANGLE)),
    )
}

private fun encodeDisplay(display: DisplayOverrides): JSONObject {
    val json = JSONObject()
    display.filter?.let { json.put("filter", it.id) }
    display.hdMode?.let { json.put("hd", it) }
    display.hdQuality?.let { json.put("hdQuality", it.id) }
    display.aspect?.let { json.put("aspect", it.id) }
    display.integerScaling?.let { json.put("integer", it) }
    display.ds.portrait.layout
        ?.let { json.put("dsLayoutPortrait", it.id) }
    display.ds.landscape.layout
        ?.let { json.put("dsLayoutLandscape", it.id) }
    display.ds.portrait.swap
        ?.let { json.put("dsSwapPortrait", it) }
    display.ds.landscape.swap
        ?.let { json.put("dsSwapLandscape", it) }
    display.ds.hybridRatio?.let { json.put("dsHybrid", it.id) }
    display.ds.gap?.let { json.put("dsGap", it.id) }
    display.sideBands?.let { json.put("sideBands", it) }
    display.sideBandWidth?.let { json.put("sideBandWidth", it) }
    display.picturePosition?.let { json.put("picturePosition", it.id) }
    if (display.consoleHeld != ConsoleHeld.HORIZONTALLY) {
        json.put("consoleHeld", display.consoleHeld.id)
    }
    return json
}

/**
 * The config of [text], or null when it is not one: not JSON, another format, another version, a missing section or a
 * field of the wrong type. An unknown display id, or a side bands value of the wrong type, is ignored (it follows the system), as when the app reads its own storage.
 */
fun decodeConfig(text: String): GameConfig? {
    val root = parseObject(text)
    if (root == null) {
        return null
    }
    if (root.opt("format") != FORMAT || root.opt("version") != VERSION) {
        return null
    }
    val system = root.opt("system") as? String
    val core = root.opt("core") as? String
    val game = root.opt("game") as? JSONObject
    val made = root.opt("made_on") as? JSONObject
    val options = root.opt("core_options") as? JSONObject
    val display = root.opt("display") as? JSONObject
    if (system == null || core == null || game == null || made == null || options == null || display == null) {
        return null
    }
    val gameName = game.opt("name") as? String
    val gameKey = game.opt("key") as? String
    val madeOn = decodeMadeOn(made)
    val values = decodeOptions(options)
    val shown = decodeDisplay(display)
    if (gameName == null || gameKey == null || madeOn == null || values == null || shown == null) {
        return null
    }
    return GameConfig(
        system,
        core,
        gameName,
        gameKey,
        madeOn,
        GameOverrides(
            values,
            shown,
            decodeTilt(root.opt("tilt") as? JSONObject),
            Multitap.fromId(root.opt("multitap") as? String),
        ),
    )
}

internal fun parseObject(text: String): JSONObject? {
    if (nestingExceeds(text, MAX_NESTING)) {
        return null
    }
    try {
        return JSONObject(text)
    } catch (_: JSONException) {
        return null
    }
}

/** Whether the braces and brackets of [text] outside its JSON strings are nested deeper than [limit]. */
private fun nestingExceeds(
    text: String,
    limit: Int,
): Boolean {
    var depth = 0
    var inString = false
    var escaped = false
    for (char in text) {
        if (inString) {
            if (escaped) {
                escaped = false
            } else if (char == '\\') {
                escaped = true
            } else if (char == '"') {
                inString = false
            }
        } else if (char == '"') {
            inString = true
        } else if (char == '{' || char == '[') {
            depth++
            if (depth > limit) {
                return true
            }
        } else if (char == '}' || char == ']') {
            depth--
        }
    }
    return false
}

private fun decodeMadeOn(json: JSONObject): MadeOn? {
    val model = json.opt("model") as? String
    val manufacturer = json.opt("manufacturer") as? String
    val android = json.opt("android") as? String
    val omniretro = json.opt("omniretro") as? String
    if (model == null || manufacturer == null || android == null || omniretro == null) {
        return null
    }
    return MadeOn(model, manufacturer, android, omniretro)
}

private fun decodeOptions(json: JSONObject): Map<String, String>? {
    val values = LinkedHashMap<String, String>()
    for (key in json.keys()) {
        val value = json.opt(key) as? String
        if (value == null) {
            return null
        }
        values[key] = value
    }
    return values
}

private fun decodeDisplay(json: JSONObject): DisplayOverrides? {
    val filter = optionalText(json, "filter")
    val quality = optionalText(json, "hdQuality")
    val aspect = optionalText(json, "aspect")
    val hd = optionalFlag(json, "hd")
    val integer = optionalFlag(json, "integer")
    val ds = decodeDs(json)
    if (filter == null || quality == null || aspect == null || hd == null || integer == null || ds == null) {
        return null
    }
    return DisplayOverrides(
        filter = Filter.fromId(filter.value),
        hdMode = hd.value,
        hdQuality = HdQuality.fromId(quality.value),
        aspect = AspectRatio.fromId(aspect.value),
        integerScaling = integer.value,
        ds = ds,
        sideBands = json.opt("sideBands") as? Boolean,
        sideBandWidth = (json.opt("sideBandWidth") as? Int)?.let(::clampBandWidth),
        picturePosition = PicturePosition.fromId(json.opt("picturePosition") as? String),
        consoleHeld = ConsoleHeld.fromId(json.opt("consoleHeld") as? String),
    )
}

private fun decodeDs(json: JSONObject): DsOverrides? {
    val portraitLayout = optionalText(json, "dsLayoutPortrait")
    val landscapeLayout = optionalText(json, "dsLayoutLandscape")
    val portraitSwap = optionalFlag(json, "dsSwapPortrait")
    val landscapeSwap = optionalFlag(json, "dsSwapLandscape")
    val ratio = optionalText(json, "dsHybrid")
    val gap = optionalText(json, "dsGap")
    // Written before the layout had an orientation: read for both, never written again.
    val legacyLayout = optionalText(json, "dsLayout")
    val legacySwap = optionalFlag(json, "dsSwap")
    val fields =
        listOf(portraitLayout, landscapeLayout, portraitSwap, landscapeSwap, ratio, gap, legacyLayout, legacySwap)
    if (fields.any { it == null }) {
        return null
    }
    val legacy = DsOverrides.legacy(DsLayout.fromId(legacyLayout?.value), legacySwap?.value)
    val current =
        DsOverrides(
            portrait = DsOrientationOverride(DsLayout.fromId(portraitLayout?.value), portraitSwap?.value),
            landscape = DsOrientationOverride(DsLayout.fromId(landscapeLayout?.value), landscapeSwap?.value),
            hybridRatio = DsHybridRatio.fromId(ratio?.value),
            gap = DsGap.fromId(gap?.value),
        )
    return legacy.onTop(current)
}

/** A field that may be absent: [value] null; the whole read is null when the field is present with another type. */
private class Field<T>(
    val value: T?,
)

private fun optionalText(
    json: JSONObject,
    name: String,
): Field<String>? {
    if (!json.has(name)) {
        return Field(null)
    }
    val value = json.opt(name) as? String
    if (value == null) {
        return null
    }
    return Field(value)
}

private fun optionalFlag(
    json: JSONObject,
    name: String,
): Field<Boolean>? {
    if (!json.has(name)) {
        return Field(null)
    }
    val value = json.opt(name) as? Boolean
    if (value == null) {
        return null
    }
    return Field(value)
}

/** The file name of the config of the game called [gameName]: path characters are replaced, a blank name falls back. */
fun exportFileName(gameName: String): String {
    val name = gameName.trim().replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001f]"), "_")
    if (name.isEmpty()) {
        return FALLBACK_NAME + EXTENSION
    }
    return fitBytes(name, MAX_FILE_NAME_BYTES - EXTENSION.length) + EXTENSION
}

/** [text] cut to at most [maxBytes] UTF-8 bytes, never inside a code point. */
private fun fitBytes(
    text: String,
    maxBytes: Int,
): String {
    var bytes = 0
    var end = 0
    while (end < text.length) {
        val next = text.offsetByCodePoints(end, 1)
        bytes += text.substring(end, next).toByteArray(Charsets.UTF_8).size
        if (bytes > maxBytes) {
            break
        }
        end = next
    }
    return text.substring(0, end)
}
