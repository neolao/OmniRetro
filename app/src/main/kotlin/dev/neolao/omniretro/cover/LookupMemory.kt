package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import java.io.File
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder

private const val NO_COVER_KIND = "no-cover"
private const val DAILY_LIMIT_KIND = "daily-limit"
private const val FIELD_SEPARATOR = "\t"
private const val FIELD_COUNT = 3
private const val NO_COVER_MILLIS = 30L * 24 * 60 * 60 * 1000

// Also written in the text settings_screenscraper_daily_limit.
private const val DAILY_LIMIT_MILLIS = 24L * 60 * 60 * 1000
private const val TEMPORARY_SUFFIX = ".tmp"

/**
 * What ScreenScraper answered that is not worth asking again, kept in [file] so that it outlives the process: the
 * games it has no usable cover for (unknown, no front cover, or an image address that gives no image), for 30 days,
 * and the logins whose daily limit was met, for 24 hours. Only a game key, a login and a time are written, never a
 * password. A date after [now] counts as expired. Calls block on the file: run them on the IO dispatcher.
 */
class LookupMemory(
    private val file: File,
    private val now: () -> Long,
) {
    private val lock = Any()
    private val noCoverTimes by lazy { loadTimes(NO_COVER_KIND, NO_COVER_MILLIS) }
    private val dailyLimitTimes by lazy { loadTimes(DAILY_LIMIT_KIND, DAILY_LIMIT_MILLIS) }

    fun hasNoCover(key: GameKey): Boolean = synchronized(lock) { isValid(noCoverTimes[key.text], NO_COVER_MILLIS) }

    fun rememberNoCover(key: GameKey) =
        synchronized(lock) {
            noCoverTimes[key.text] = now()
            save()
        }

    /** Whether the daily limit was met with [login] (empty for no account) less than 24 hours ago. */
    fun isDailyLimited(login: String): Boolean =
        synchronized(lock) { isValid(dailyLimitTimes[login], DAILY_LIMIT_MILLIS) }

    fun rememberDailyLimit(login: String) =
        synchronized(lock) {
            dailyLimitTimes[login] = now()
            save()
        }

    private fun isValid(
        time: Long?,
        lifetime: Long,
    ): Boolean {
        if (time == null) {
            return false
        }
        val age = now() - time
        return age in 0 until lifetime
    }

    private fun loadTimes(
        kind: String,
        lifetime: Long,
    ): MutableMap<String, Long> {
        val times = mutableMapOf<String, Long>()
        for (line in readLines()) {
            val fields = line.split(FIELD_SEPARATOR)
            val time = fields.getOrNull(2)?.toLongOrNull()
            val key = decodedKey(fields, kind)
            if (key != null && time != null && isValid(time, lifetime)) {
                times[key] = time
            }
        }
        return times
    }

    private fun decodedKey(
        fields: List<String>,
        kind: String,
    ): String? {
        if (fields.size != FIELD_COUNT || fields[0] != kind) {
            return null
        }
        try {
            return URLDecoder.decode(fields[1], "UTF-8")
        } catch (_: IllegalArgumentException) {
            return null
        }
    }

    private fun readLines(): List<String> {
        try {
            return file.readLines()
        } catch (_: IOException) {
            return emptyList()
        }
    }

    /** Writes the unexpired entries aside then renames over [file]; a failure keeps the memory in the process only. */
    private fun save() {
        val lines = mutableListOf<String>()
        for ((key, time) in noCoverTimes) {
            if (isValid(time, NO_COVER_MILLIS)) {
                lines.add(line(NO_COVER_KIND, key, time))
            }
        }
        for ((login, time) in dailyLimitTimes) {
            if (isValid(time, DAILY_LIMIT_MILLIS)) {
                lines.add(line(DAILY_LIMIT_KIND, login, time))
            }
        }
        val temporary = File(file.parentFile, file.name + TEMPORARY_SUFFIX)
        try {
            temporary.writeText(lines.joinToString("\n", postfix = "\n"))
        } catch (_: IOException) {
            temporary.delete()
            return
        }
        if (!temporary.renameTo(file)) {
            temporary.delete()
        }
    }

    private fun line(
        kind: String,
        key: String,
        time: Long,
    ): String = listOf(kind, URLEncoder.encode(key, "UTF-8"), time.toString()).joinToString(FIELD_SEPARATOR)
}
