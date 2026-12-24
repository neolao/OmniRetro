package dev.neolao.omniretro.cover

import dev.neolao.omniretro.AppInfo
import dev.neolao.omniretro.library.crcText
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

private const val LOOKUP_ADDRESS = "https://www.screenscraper.fr/api2/jeuInfos.php"
private const val COVER_TYPE = "box-2D"
private val PREFERRED_REGIONS = listOf("wor", "eu", "us")
private const val HTTP_OK = 200
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_DAILY_QUOTA = 430
private const val WEBP_MARK_OFFSET = 8
private val IMAGE_STARTS =
    listOf(
        0 to byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47),
        0 to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        WEBP_MARK_OFFSET to "WEBP".toByteArray(),
    )

// 401 is the API closed to non-members: it can pass, unlike a refused developer pair (403) or software (426).
private val REFUSED_STATUSES = setOf(403, 426)

/**
 * What ScreenScraper needs to answer: the developer [devId] and [devPassword] (every call carries them) and,
 * optionally, the player's own account ([userId], [userPassword]), which raises the quotas.
 */
data class ScreenScraperAccess(
    val devId: String,
    val devPassword: String,
    val userId: String,
    val userPassword: String,
) {
    /** The developer pair is there and the account is either whole or absent. */
    val isComplete: Boolean
        get() = devId.isNotEmpty() && devPassword.isNotEmpty() && userId.isEmpty() == userPassword.isEmpty()

    val isEmpty: Boolean
        get() = devId.isEmpty() && devPassword.isEmpty() && userId.isEmpty() && userPassword.isEmpty()

    /** Never the passwords, wherever this ends up printed. */
    override fun toString(): String = "ScreenScraperAccess"
}

/**
 * The ScreenScraper id of each system, the same as in ES-DE's scraper. Arcade has none: the key of an arcade game comes
 * from its file name (ADR 033), so the service cannot find it by content.
 */
private val SYSTEM_IDS =
    mapOf(
        "nes" to 3,
        "snes" to 4,
        "md" to 1,
        "sms" to 2,
        "gg" to 21,
        "gb" to 9,
        "gbc" to 10,
        "gba" to 12,
        "nds" to 15,
        "n64" to 14,
        "atari2600" to 26,
        "atari7800" to 41,
        "lynx" to 28,
        "pce" to 31,
        "pcecd" to 114,
        "ngp" to 25,
        "ngc" to 82,
        "ws" to 45,
        "wsc" to 46,
        "psx" to 57,
        "psp" to 61,
        "segacd" to 20,
    )

fun screenScraperSystemId(system: String): Int? = SYSTEM_IDS[system]

/**
 * The address asking ScreenScraper for the game of [system] with content CRC [crc]; null for an unknown system or an
 * incomplete [access]. It carries the passwords in its query string: never log it.
 */
fun lookupAddress(
    access: ScreenScraperAccess,
    system: String,
    crc: Long,
): String? {
    val systemId = screenScraperSystemId(system)
    if (systemId == null || !access.isComplete) {
        return null
    }
    val parameters =
        mutableListOf(
            "devid" to access.devId,
            "devpassword" to access.devPassword,
            "softname" to AppInfo.NAME,
            "output" to "json",
            "crc" to crcText(crc).uppercase(),
            "systemeid" to systemId.toString(),
            "romtype" to "rom",
        )
    if (access.userId.isNotEmpty()) {
        parameters.add("ssid" to access.userId)
        parameters.add("sspassword" to access.userPassword)
    }
    val query = parameters.joinToString("&") { (name, value) -> "$name=${encoded(value)}" }
    return "$LOOKUP_ADDRESS?$query"
}

private fun encoded(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

/** The address of the front cover in [json], from the world, Europe, United States, then any region, spaces escaped; null if none. */
fun parseCoverAddress(json: String): String? {
    val medias = mediasOf(json)
    val covers = mutableMapOf<String, String>()
    for (index in 0 until medias.length()) {
        val media = medias.optJSONObject(index)
        if (media != null && media.optString("type") == COVER_TYPE) {
            val url = media.optString("url").replace(" ", "%20")
            if (url.isNotEmpty()) {
                covers.putIfAbsent(media.optString("region"), url)
            }
        }
    }
    for (region in PREFERRED_REGIONS) {
        val preferred = covers[region]
        if (preferred != null) {
            return preferred
        }
    }
    return covers.values.firstOrNull()
}

private fun mediasOf(json: String): JSONArray {
    try {
        val medias =
            JSONObject(json)
                .optJSONObject("response")
                ?.optJSONObject("jeu")
                ?.optJSONArray("medias")
        return medias ?: JSONArray()
    } catch (_: JSONException) {
        return JSONArray()
    }
}

/**
 * Whether [bytes] start like a PNG, JPEG or WebP image: the service can answer a missing image with a text and a
 * success status.
 */
fun isImage(bytes: ByteArray): Boolean = IMAGE_STARTS.any { (offset, start) -> bytes.hasAt(offset, start) }

private fun ByteArray.hasAt(
    offset: Int,
    expected: ByteArray,
): Boolean = size >= offset + expected.size && expected.indices.all { this[offset + it] == expected[it] }

/**
 * The access to ask covers with: null when covers are off, ScreenScraper is off or [access] is incomplete.
 */
fun wantedAccess(
    downloadCovers: Boolean,
    screenScraperEnabled: Boolean,
    access: ScreenScraperAccess,
): ScreenScraperAccess? {
    if (!downloadCovers || !screenScraperEnabled || !access.isComplete) {
        return null
    }
    return access
}

/** What asking ScreenScraper for the cover of a game gave. */
sealed interface ScreenScraperResult {
    data class Found(
        val coverAddress: String,
    ) : ScreenScraperResult

    /** The game is unknown to the service or has no front cover. */
    data object NoCover : ScreenScraperResult

    /** The per-minute or daily quota is spent. */
    data object OverQuota : ScreenScraperResult

    /** The service refuses the developer pair, the account or the software. */
    data object Refused : ScreenScraperResult

    data object Unreachable : ScreenScraperResult
}

/** Maps the HTTP [status] of a lookup to its result; [body] is only read on a 200. */
fun resultOfLookup(
    status: Int,
    body: () -> String,
): ScreenScraperResult {
    if (status == HTTP_NOT_FOUND) {
        return ScreenScraperResult.NoCover
    }
    if (status == HTTP_TOO_MANY_REQUESTS || status == HTTP_DAILY_QUOTA) {
        return ScreenScraperResult.OverQuota
    }
    if (status in REFUSED_STATUSES) {
        return ScreenScraperResult.Refused
    }
    if (status != HTTP_OK) {
        return ScreenScraperResult.Unreachable
    }
    val text: String
    try {
        text = body()
    } catch (_: IOException) {
        return ScreenScraperResult.Unreachable
    }
    val address = parseCoverAddress(text)
    if (address == null) {
        return ScreenScraperResult.NoCover
    }
    return ScreenScraperResult.Found(address)
}
