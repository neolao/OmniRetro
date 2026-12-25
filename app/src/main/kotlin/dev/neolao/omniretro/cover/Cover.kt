package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.rom.thumbnailsOf
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

private const val THUMBNAILS_URL = "https://raw.githubusercontent.com/libretro-thumbnails/"
private const val INITIALS_MAX = 3
private const val HUES = 360
private const val URL_SAFE = "-._~()"
private val FORBIDDEN_IN_NAME = "&*/:`<>?\\|".toSet()
private val PARENTHESISED = Regex("\\(.*\\)")

/** The box art of the game called [title] on [system], named as libretro names its files; null for an unknown system. */
fun coverUrl(
    system: String,
    title: String,
): String? {
    val repository = thumbnailsOf(system)
    if (repository == null) {
        return null
    }
    val name = title.map { if (it in FORBIDDEN_IN_NAME) '_' else it }.joinToString("")
    return "$THUMBNAILS_URL$repository/master/Named_Boxarts/${percentEncode(name)}.png"
}

/** The box art of the game, named after its [Game.coverTitle]; null for a system without thumbnails. */
fun Game.coverUrl(): String? = coverUrl(system, coverTitle)

private fun percentEncode(text: String): String {
    val encoded = StringBuilder()
    for (byte in text.toByteArray(Charsets.UTF_8)) {
        val char = (byte.toInt() and 0xFF).toChar()
        if (char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' || char in URL_SAFE) {
            encoded.append(char)
        } else {
            encoded.append('%').append("%02X".format(byte.toInt() and 0xFF))
        }
    }
    return encoded.toString()
}

/**
 * Up to three capitals, digits or '&' of [title] outside parentheses; the first non-blank character in capital
 * when there is none; empty for a blank title.
 */
fun coverInitials(title: String): String {
    val initials =
        title
            .replace(PARENTHESISED, "")
            .filter { it.isDigit() || it.isUpperCase() || it == '&' }
            .take(INITIALS_MAX)
    if (initials.isNotEmpty()) {
        return initials
    }
    val first = title.firstOrNull { !it.isWhitespace() }
    if (first == null) {
        return ""
    }
    return first.uppercase()
}

/** A hue in degrees, stable for a title, for the placeholder colour. */
fun coverHue(title: String): Int = Math.floorMod(title.hashCode(), HUES)

/** The cover to show for a game: the player's own, else the fetched one unless covers are off. */
fun keptCoverOf(
    custom: KeptCover?,
    fetched: KeptCover?,
    download: Boolean,
): KeptCover? {
    if (custom != null || !download) {
        return custom
    }
    return fetched
}

/** The urls the server answered "not found" for in this process, so they are not requested again. */
class MissingCovers {
    private val urls = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    fun add(url: String) {
        urls.add(url)
    }

    operator fun contains(url: String): Boolean = url in urls
}

/** [url] when the box art may exist; null when there is no address or the server answered "not found" for it. */
fun MissingCovers.possibleAddress(url: String?): String? {
    if (url == null || url in this) {
        return null
    }
    return url
}
