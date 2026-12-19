package dev.neolao.omniretro.library

private const val MAX_HISTORY = 50
private const val KEY_SEPARATOR = ':'
private const val LINE_SEPARATOR = '\n'

/** A game by its system and the CRC32 of its content, so a moved or renamed file keeps its records. */
data class GameKey(
    val system: String,
    val crc: Long,
) {
    /** The stored form "system:crc8hex". */
    val text: String get() = "$system$KEY_SEPARATOR${crcText(crc)}"
}

val Game.key: GameKey get() = GameKey(system, crc)

/** What is kept per game besides the files: the favorites and the launch [history], newest first. */
data class GameRecords(
    val favorites: Set<GameKey> = emptySet(),
    val history: List<GameKey> = emptyList(),
) {
    fun toggleFavorite(key: GameKey): GameRecords {
        if (key in favorites) {
            return copy(favorites = favorites - key)
        }
        return copy(favorites = favorites + key)
    }

    /** Puts [key] first in the history, once, keeping the [MAX_HISTORY] latest. */
    fun recordLaunch(key: GameKey): GameRecords = copy(history = (listOf(key) + (history - key)).take(MAX_HISTORY))
}

/** The two texts a [GameRecords] is stored as, one key per line. */
data class StoredRecords(
    val favorites: String,
    val history: String,
)

fun encodeRecords(records: GameRecords): StoredRecords =
    StoredRecords(
        records.favorites.joinToString("$LINE_SEPARATOR") { it.text },
        records.history.joinToString("$LINE_SEPARATOR") { it.text },
    )

/** The records of [stored]; each garbled line is passed to [onSkipped] and dropped, the valid ones are kept. */
fun decodeRecords(
    stored: StoredRecords,
    onSkipped: (String) -> Unit,
): GameRecords {
    val favorites = decodeKeys(stored.favorites, onSkipped)
    val history = decodeKeys(stored.history, onSkipped).distinct().take(MAX_HISTORY)
    return GameRecords(favorites.toSet(), history)
}

private fun decodeKeys(
    text: String,
    onSkipped: (String) -> Unit,
): List<GameKey> {
    val keys = ArrayList<GameKey>()
    for (line in text.split(LINE_SEPARATOR)) {
        if (line.isEmpty()) {
            continue
        }
        val key = gameKeyOf(line)
        if (key == null) {
            onSkipped(line)
        } else {
            keys += key
        }
    }
    return keys
}

/** The key stored as [line] ("system:crc8hex"), or null when it is not one. */
fun gameKeyOf(line: String): GameKey? {
    val at = line.lastIndexOf(KEY_SEPARATOR)
    if (at <= 0) {
        return null
    }
    val crc = parseCrc(line.substring(at + 1))
    if (crc == null) {
        return null
    }
    return GameKey(line.substring(0, at), crc)
}
