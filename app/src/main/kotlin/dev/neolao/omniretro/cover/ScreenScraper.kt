package dev.neolao.omniretro.cover

import dev.neolao.omniretro.AppInfo
import dev.neolao.omniretro.library.crcText
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import kotlin.io.encoding.Base64

private const val LOOKUP_ADDRESS = "https://www.screenscraper.fr/api2/jeuInfos.php"
private const val SEARCH_ADDRESS = "https://www.screenscraper.fr/api2/jeuRecherche.php"
private const val COVER_TYPE = "box-2D"
private val PREFERRED_REGIONS = listOf("wor", "eu", "us")

// The service documents up to 30 games in an answer.
private const val MAX_GAMES = 30
private val NAME_REGIONS = PREFERRED_REGIONS + "ss"
private const val HTTP_OK = 200
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val WEBP_MARK_OFFSET = 8
private val IMAGE_STARTS =
    listOf(
        0 to byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47),
        0 to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        WEBP_MARK_OFFSET to "WEBP".toByteArray(),
    )

// 430 is the quota of the day spent, 431 too many unknown games asked today.
private val DAILY_LIMIT_STATUSES = setOf(430, 431)

// 401 and 423 are the API closed: it can pass, unlike a refused developer pair (403) or software (426).
private val API_CLOSED_STATUSES = setOf(401, 423)
private val REFUSED_STATUSES = setOf(403, 426)

/** The player's own ScreenScraper account, optional: both texts are empty when there is none. */
data class ScreenScraperAccount(
    val login: String,
    val password: String,
) {
    val isWholeOrAbsent: Boolean
        get() = login.isEmpty() == password.isEmpty()

    /** Never the password, wherever this ends up printed. */
    override fun toString(): String = "ScreenScraperAccount"
}

/** The developer access every call carries: the one of OmniRetro, built into the app (ADR 053). */
data class ScreenScraperDeveloper(
    val id: String,
    val password: String,
) {
    /** Never the password, wherever this ends up printed. */
    override fun toString(): String = "ScreenScraperDeveloper"
}

/**
 * The developer access from the two texts the build wrote in Base64, so that no character of them is read as resource
 * syntax; null in a build made without one, which writes them empty.
 */
fun developerOfBuild(
    encodedId: String,
    encodedPassword: String,
): ScreenScraperDeveloper? {
    if (encodedId.isEmpty() || encodedPassword.isEmpty()) {
        return null
    }
    return ScreenScraperDeveloper(
        Base64.decode(encodedId).decodeToString(),
        Base64.decode(encodedPassword).decodeToString(),
    )
}

/** What a call to ScreenScraper carries. */
data class ScreenScraperAccess(
    val developer: ScreenScraperDeveloper,
    val account: ScreenScraperAccount,
)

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
 * The address asking ScreenScraper for the game of [system] with content CRC [crc]; null for an unknown system.
 * It carries the passwords in its query string: never log it.
 */
fun lookupAddress(
    access: ScreenScraperAccess,
    system: String,
    crc: Long,
): String? {
    val systemId = screenScraperSystemId(system)
    if (systemId == null) {
        return null
    }
    val ownParameters =
        listOf(
            "crc" to crcText(crc).uppercase(),
            "systemeid" to systemId.toString(),
            "romtype" to "rom",
        )
    return addressOf(LOOKUP_ADDRESS, access, ownParameters)
}

/**
 * The address asking ScreenScraper for the games called [text], on [system] unless it has no id (arcade).
 * It carries the passwords in its query string: never log it.
 */
fun searchAddress(
    access: ScreenScraperAccess,
    system: String,
    text: String,
): String {
    val ownParameters = mutableListOf("recherche" to text)
    val systemId = screenScraperSystemId(system)
    if (systemId != null) {
        ownParameters.add("systemeid" to systemId.toString())
    }
    return addressOf(SEARCH_ADDRESS, access, ownParameters)
}

private fun addressOf(
    base: String,
    access: ScreenScraperAccess,
    ownParameters: List<Pair<String, String>>,
): String {
    val parameters =
        mutableListOf(
            "devid" to access.developer.id,
            "devpassword" to access.developer.password,
            "softname" to AppInfo.NAME,
            "output" to "json",
        )
    parameters.addAll(ownParameters)
    if (access.account.login.isNotEmpty()) {
        parameters.add("ssid" to access.account.login)
        parameters.add("sspassword" to access.account.password)
    }
    val query = parameters.joinToString("&") { (name, value) -> "$name=${encoded(value)}" }
    return "$base?$query"
}

private fun encoded(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

/** The game object of an answer; null when [json] is garbled or holds none. */
private fun gameOf(json: String): JSONObject? = responseOf(json)?.optJSONObject("jeu")

/** The "response" object of an answer; null when [json] is garbled or holds none. */
private fun responseOf(json: String): JSONObject? {
    try {
        return JSONObject(json).optJSONObject("response")
    } catch (_: JSONException) {
        return null
    }
}

/** The address of the front cover of [game], from the world, Europe, United States, then any region, spaces escaped; null if none. */
private fun coverAddressOf(game: JSONObject): String? {
    val medias = game.optJSONArray("medias") ?: JSONArray()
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
    return preferredByRegion(covers, PREFERRED_REGIONS)
}

/** The value of the first of [order] that has one, else any; null when there is none. */
private fun preferredByRegion(
    byRegion: Map<String, String>,
    order: List<String>,
): String? {
    for (region in order) {
        val preferred = byRegion[region]
        if (preferred != null) {
            return preferred
        }
    }
    return byRegion.values.firstOrNull()
}

/** The name of [game] in the world, Europe, United States, then ScreenScraper's own, then any region; null if none. */
private fun nameOf(game: JSONObject): String? {
    val names = game.optJSONArray("noms") ?: JSONArray()
    val byRegion = mutableMapOf<String, String>()
    for (index in 0 until names.length()) {
        val name = names.optJSONObject(index)
        if (name != null) {
            val text = name.optString("text")
            if (text.isNotEmpty()) {
                byRegion.putIfAbsent(name.optString("region"), text)
            }
        }
    }
    return preferredByRegion(byRegion, NAME_REGIONS)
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
 * The access to ask covers with: null when covers are off, ScreenScraper is off or the build has no [developer] access.
 */
fun wantedAccess(
    downloadCovers: Boolean,
    screenScraperEnabled: Boolean,
    developer: ScreenScraperDeveloper?,
    account: ScreenScraperAccount,
): ScreenScraperAccess? {
    if (!downloadCovers || !screenScraperEnabled || developer == null) {
        return null
    }
    return ScreenScraperAccess(developer, account)
}

/** What asking ScreenScraper for the cover of a game gave. */
sealed interface ScreenScraperResult {
    data class Found(
        val coverAddress: String,
    ) : ScreenScraperResult

    /** The service does not know the game, or answers a game with no front cover. */
    data object NoCover : ScreenScraperResult

    /** The service asks to slow down: the per-minute rate is exceeded. */
    data object TooFast : ScreenScraperResult

    /** The quota of the day is spent, or too many unknown games were asked today. */
    data object DailyLimit : ScreenScraperResult

    /** The service refuses the developer pair, the account or the software. */
    data object Refused : ScreenScraperResult

    /** The service was reached but gave no usable answer for this game: read timeout, unreadable or unexpected answer. */
    data object NoAnswer : ScreenScraperResult

    /** No connection, another network failure, or the API closed (401, 423). */
    data object Unreachable : ScreenScraperResult
}

/** A read timeout after the connection was made is [ScreenScraperResult.NoAnswer]; any other failure is no connection. */
fun resultOfReadFailure(failure: IOException): ScreenScraperResult {
    if (failure is SocketTimeoutException) {
        return ScreenScraperResult.NoAnswer
    }
    return ScreenScraperResult.Unreachable
}

/** The result of a non-200 [status]; null for a 200, whose body tells. */
private fun resultOfStatus(status: Int): ScreenScraperResult? {
    if (status == HTTP_NOT_FOUND) {
        return ScreenScraperResult.NoCover
    }
    if (status == HTTP_TOO_MANY_REQUESTS) {
        return ScreenScraperResult.TooFast
    }
    if (status in DAILY_LIMIT_STATUSES) {
        return ScreenScraperResult.DailyLimit
    }
    if (status in REFUSED_STATUSES) {
        return ScreenScraperResult.Refused
    }
    if (status in API_CLOSED_STATUSES) {
        return ScreenScraperResult.Unreachable
    }
    if (status != HTTP_OK) {
        return ScreenScraperResult.NoAnswer
    }
    return null
}

/** [parse] of the text of a 200 answer; [ended] of the result of any other status or of a failed read. */
internal fun <T> answerOf(
    status: Int,
    body: () -> String,
    ended: (ScreenScraperResult) -> T,
    parse: (String) -> T,
): T {
    val byStatus = resultOfStatus(status)
    if (byStatus != null) {
        return ended(byStatus)
    }
    val text: String
    try {
        text = body()
    } catch (failure: IOException) {
        return ended(resultOfReadFailure(failure))
    }
    return parse(text)
}

/** Maps the HTTP [status] of a lookup to its result; [body] is only read on a 200. */
fun resultOfLookup(
    status: Int,
    body: () -> String,
): ScreenScraperResult = answerOf(status, body, { it }, ::lookupResultOf)

internal fun lookupResultOf(text: String): ScreenScraperResult {
    val game = gameOf(text)
    if (game == null) {
        return ScreenScraperResult.NoAnswer
    }
    val address = coverAddressOf(game)
    if (address == null) {
        return ScreenScraperResult.NoCover
    }
    return ScreenScraperResult.Found(address)
}

data class FoundGame(
    val name: String,
    val console: String,
    val coverAddress: String,
)

sealed interface SearchResult {
    /** The games found, most likely first; none when the service knows no such game. */
    data class Games(
        val games: List<FoundGame>,
    ) : SearchResult

    data class Problem(
        val kind: FetchProblem,
    ) : SearchResult
}

/** Maps the HTTP [status] of a search to its result; [body] is only read on a 200. */
fun resultOfSearch(
    status: Int,
    body: () -> String,
): SearchResult = answerOf(status, body, ::searchEnded, ::searchResultOf)

internal fun searchEnded(result: ScreenScraperResult): SearchResult {
    val problem = problemOf(result)
    if (problem == null) {
        return SearchResult.Games(emptyList())
    }
    return SearchResult.Problem(problem)
}

/** The problem a result stands for; null when it is not one (a cover found, or none for the game). */
fun problemOf(result: ScreenScraperResult): FetchProblem? =
    when (result) {
        is ScreenScraperResult.Found, ScreenScraperResult.NoCover -> null
        ScreenScraperResult.TooFast -> FetchProblem.TooFast
        ScreenScraperResult.DailyLimit -> FetchProblem.DailyLimit
        ScreenScraperResult.Refused -> FetchProblem.Refused
        ScreenScraperResult.NoAnswer, ScreenScraperResult.Unreachable -> FetchProblem.Unreachable
    }

internal fun searchResultOf(text: String): SearchResult {
    val answer = responseOf(text)
    if (answer == null) {
        return SearchResult.Problem(FetchProblem.Unreachable)
    }
    val entries = answer.optJSONArray("jeux") ?: JSONArray()
    val games = mutableListOf<FoundGame>()
    for (index in 0 until entries.length()) {
        val game = foundGameOf(entries.optJSONObject(index))
        if (game != null) {
            games.add(game)
        }
    }
    return SearchResult.Games(games.take(MAX_GAMES))
}

private fun foundGameOf(entry: JSONObject?): FoundGame? {
    if (entry == null) {
        return null
    }
    val name = nameOf(entry)
    val address = coverAddressOf(entry)
    if (name == null || address == null) {
        return null
    }
    val console = entry.optJSONObject("systeme")?.optString("text").orEmpty()
    return FoundGame(name, console, address)
}

/** What downloading the image at a cover address gave. */
sealed interface ImageResult {
    class Image(
        val bytes: ByteArray,
    ) : ImageResult

    /** The address answers "not found" or something that is not an image. */
    data object NoImage : ImageResult

    data object TooFast : ImageResult

    data object DailyLimit : ImageResult

    /** Anything that may pass: network, other status, too large, too slow, address not HTTPS. */
    data object Failed : ImageResult
}

/** Maps the HTTP [status] of an image download to its result; [body] is only read on a 200. */
fun resultOfImage(
    status: Int,
    body: () -> ByteArray,
): ImageResult {
    if (status == HTTP_NOT_FOUND) {
        return ImageResult.NoImage
    }
    if (status == HTTP_TOO_MANY_REQUESTS) {
        return ImageResult.TooFast
    }
    if (status in DAILY_LIMIT_STATUSES) {
        return ImageResult.DailyLimit
    }
    if (status != HTTP_OK) {
        return ImageResult.Failed
    }
    val bytes: ByteArray
    try {
        bytes = body()
    } catch (_: IOException) {
        return ImageResult.Failed
    }
    if (!isImage(bytes)) {
        return ImageResult.NoImage
    }
    return ImageResult.Image(bytes)
}
