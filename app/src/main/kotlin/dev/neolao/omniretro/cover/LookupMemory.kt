package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import java.io.File
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder

private const val FIELD_SEPARATOR = "\t"
private const val FIELD_COUNT = 3
private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val TEMPORARY_SUFFIX = ".tmp"

/** [label] names the kind in the file. */
private enum class Kind(
    val label: String,
    val lifetimeMillis: Long,
) {
    NoCover("no-cover", 30 * DAY_MILLIS),
    NoAnswer("no-answer", DAY_MILLIS),

    // Its lifetime is also written in the text settings_screenscraper_daily_limit.
    DailyLimit("daily-limit", DAY_MILLIS),
}

private data class Entry(
    val kind: Kind,
    val subject: String,
)

/**
 * What is not worth asking ScreenScraper again, kept in [file] so that it outlives the process: for 30 days the games
 * it has no usable cover for (unknown, no front cover, or an image address that gives no image), and for 24 hours the
 * games it gave no answer for and the logins whose daily limit was met. Only a game key, a login and a time are
 * written, never a password. A date after [now] counts as expired. Calls block on the file: run them on the IO
 * dispatcher.
 */
class LookupMemory(
    private val file: File,
    private val now: () -> Long,
) {
    private val lock = Any()
    private val times by lazy { load() }

    fun hasNoCover(key: GameKey): Boolean = holds(Entry(Kind.NoCover, key.text))

    fun rememberNoCover(key: GameKey) = remember(Entry(Kind.NoCover, key.text))

    fun hasNoAnswer(key: GameKey): Boolean = holds(Entry(Kind.NoAnswer, key.text))

    fun rememberNoAnswer(key: GameKey) = remember(Entry(Kind.NoAnswer, key.text))

    /** Whether the daily limit was met with [login] (empty for no account) less than 24 hours ago. */
    fun isDailyLimited(login: String): Boolean = holds(Entry(Kind.DailyLimit, login))

    fun rememberDailyLimit(login: String) = remember(Entry(Kind.DailyLimit, login))

    private fun holds(entry: Entry): Boolean =
        synchronized(lock) {
            val time = times[entry]
            time != null && isValid(entry, time)
        }

    private fun remember(entry: Entry) =
        synchronized(lock) {
            times[entry] = now()
            save()
        }

    private fun isValid(
        entry: Entry,
        time: Long,
    ): Boolean {
        val age = now() - time
        return age in 0 until entry.kind.lifetimeMillis
    }

    private fun load(): MutableMap<Entry, Long> {
        val loaded = mutableMapOf<Entry, Long>()
        for (line in readLines()) {
            val fields = line.split(FIELD_SEPARATOR)
            val entry = entryOf(fields)
            val time = fields.last().toLongOrNull()
            if (entry != null && time != null) {
                loaded[entry] = time
            }
        }
        return loaded
    }

    private fun entryOf(fields: List<String>): Entry? {
        val kind = Kind.entries.firstOrNull { it.label == fields[0] }
        if (kind == null || fields.size != FIELD_COUNT) {
            return null
        }
        try {
            return Entry(kind, URLDecoder.decode(fields[1], "UTF-8"))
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
        val lines = times.filter { (entry, time) -> isValid(entry, time) }.map { (entry, time) -> lineOf(entry, time) }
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

    private fun lineOf(
        entry: Entry,
        time: Long,
    ): String =
        listOf(entry.kind.label, URLEncoder.encode(entry.subject, "UTF-8"), time.toString())
            .joinToString(FIELD_SEPARATOR)
}
