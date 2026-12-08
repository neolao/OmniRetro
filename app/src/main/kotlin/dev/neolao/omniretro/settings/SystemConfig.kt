package dev.neolao.omniretro.settings

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.defaultDisplayOf
import dev.neolao.omniretro.display.displaySettingsOf
import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.SCRATCH_PREFIX
import dev.neolao.omniretro.share.parseObject
import org.json.JSONObject

private const val FORMAT = "omniretro-system-config"
private const val VERSION = 1
private const val EXTENSION = ".json"

/** What a system file holds: the core option values the user set, and the picture settings when they were set. */
data class SystemConfig(
    val values: Map<String, String>,
    val display: DisplaySettings?,
) {
    val isEmpty: Boolean get() = values.isEmpty() && display == null

    companion object {
        val EMPTY = SystemConfig(emptyMap(), null)
    }
}

/** The readable JSON text of [config] for [system]. */
fun encodeSystemConfig(
    system: String,
    config: SystemConfig,
): String {
    val options = JSONObject()
    for ((key, value) in config.values) {
        options.put(key, value)
    }
    val root =
        JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("system", system)
            .put("core_options", options)
    val display = config.display
    if (display != null) {
        root.put(
            "display",
            JSONObject()
                .put("filter", display.filter.id)
                .put("hd", display.hdMode)
                .put("hdQuality", display.hdQuality.id)
                .put("aspect", display.aspect.id)
                .put("integer", display.integerScaling)
                .put("dsLayout", display.dsScreens.layout.id)
                .put("dsSwap", display.dsScreens.swap),
        )
    }
    return root.toString(2)
}

/** The config of [text], or null when it is not one: not JSON, another format or version, a field of the wrong type. */
fun decodeSystemConfig(
    system: String,
    text: String,
): SystemConfig? {
    val root = parseObject(text)
    if (root == null) {
        return null
    }
    if (root.opt("format") != FORMAT || root.opt("version") != VERSION) {
        return null
    }
    val options = root.opt("core_options") as? JSONObject
    if (options == null) {
        return null
    }
    val values = LinkedHashMap<String, String>()
    for (key in options.keys()) {
        val value = options.opt(key) as? String
        if (value == null) {
            return null
        }
        values[key] = value
    }
    if (!root.has("display")) {
        return SystemConfig(values, null)
    }
    val display = decodeDisplay(system, root.opt("display") as? JSONObject)
    if (display == null) {
        return null
    }
    return SystemConfig(values, display)
}

private fun decodeDisplay(
    system: String,
    json: JSONObject?,
): DisplaySettings? {
    if (json == null) {
        return null
    }
    val default = defaultDisplayOf(system)
    val hd = json.opt("hd") ?: default.hdMode
    val integer = json.opt("integer") ?: default.integerScaling
    val dsSwap = json.opt("dsSwap") ?: default.dsScreens.swap
    if (hd !is Boolean || integer !is Boolean || dsSwap !is Boolean) {
        return null
    }
    return displaySettingsOf(
        system = system,
        filterId = json.opt("filter") as? String,
        hdMode = hd,
        qualityId = json.opt("hdQuality") as? String,
        aspectId = json.opt("aspect") as? String,
        integerScaling = integer,
        dsLayoutId = json.opt("dsLayout") as? String,
        dsSwap = dsSwap,
    )
}

/** The file name of a config named [base]. */
internal fun configFileName(base: String): String = base + EXTENSION

/** Whether [name] is a config file: not a Syncthing conflict copy nor a scratch file. */
internal fun isConfigName(name: String): Boolean =
    name.endsWith(EXTENSION) && !name.contains(CONFLICT_MARK) && !name.startsWith(SCRATCH_PREFIX)
