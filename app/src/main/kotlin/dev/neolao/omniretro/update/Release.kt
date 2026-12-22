package dev.neolao.omniretro.update

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val HEADING_MARKER = Regex("^#{1,3} ")

/** A final release with its APK: [notes] are plain text, [apkSize] is in bytes. */
data class Release(
    val version: Version,
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
)

/** The release of a GitHub `releases/latest` body with the APK for [abi], or null when it is malformed, not final or has no such APK. */
fun parseLatestRelease(
    json: String,
    abi: DeviceAbi,
): Release? {
    val root = parseObject(json)
    if (root == null) {
        return null
    }
    if (root.opt("draft") == true || root.opt("prerelease") == true) {
        return null
    }
    val tag = root.opt("tag_name") as? String
    if (tag == null) {
        return null
    }
    val version = Version.parse(tag)
    val assets = root.opt("assets") as? JSONArray
    if (version == null || assets == null) {
        return null
    }
    val name = apkName(tag, abi)
    for (index in 0 until assets.length()) {
        val asset = assets.optJSONObject(index)
        if (asset != null && asset.opt("name") == name) {
            return releaseOf(version, root.opt("body") as? String, asset)
        }
    }
    return null
}

// The names .github/workflows/build-apk.yml publishes.
private fun apkName(
    tag: String,
    abi: DeviceAbi,
): String {
    if (abi == DeviceAbi.Only32Bit) {
        return "OmniRetro-$tag-32bit.apk"
    }
    return "OmniRetro-$tag.apk"
}

private fun releaseOf(
    version: Version,
    body: String?,
    asset: JSONObject,
): Release? {
    val url = asset.opt("browser_download_url") as? String
    val size = (asset.opt("size") as? Number)?.toLong()
    if (url == null || !url.startsWith("https://") || size == null || size <= 0) {
        return null
    }
    return Release(version, plainNotes(body.orEmpty()), url, size)
}

private fun plainNotes(markdown: String): String =
    markdown
        .lines()
        .joinToString("\n") { it.replace(HEADING_MARKER, "") }
        .trim()

/** The text of [release], to remember it in one value. */
fun encode(release: Release): String =
    JSONObject()
        .put("version", release.version.toString())
        .put("notes", release.notes)
        .put("apkUrl", release.apkUrl)
        .put("apkSize", release.apkSize)
        .toString()

/** The release [text] holds, or null when it is absent or not what [encode] wrote. */
fun decodeRelease(text: String?): Release? {
    if (text == null) {
        return null
    }
    val root = parseObject(text)
    if (root == null) {
        return null
    }
    val version = (root.opt("version") as? String)?.let { Version.parse(it) }
    val notes = root.opt("notes") as? String
    val url = root.opt("apkUrl") as? String
    val size = (root.opt("apkSize") as? Number)?.toLong()
    if (version == null || notes == null) {
        return null
    }
    if (url == null || !url.startsWith("https://") || size == null || size <= 0) {
        return null
    }
    return Release(version, notes, url, size)
}

private fun parseObject(text: String): JSONObject? {
    try {
        return JSONObject(text)
    } catch (_: JSONException) {
        return null
    }
}
