package dev.neolao.omniretro.library

import java.text.Normalizer

private const val RECENT_COUNT = 10
private val WHITESPACE = Regex("\\s+")
private val COMBINING_MARKS = Regex("\\p{Mn}+")

private fun byTitle(games: List<Game>): List<Game> = games.sortedBy { it.title.lowercase() }

/** The first of [games] for each key, in their order. */
private fun firstPerKey(games: List<Game>): Map<GameKey, Game> {
    val first = LinkedHashMap<GameKey, Game>()
    for (game in games) {
        first.putIfAbsent(game.key, game)
    }
    return first
}

/** The last launched games, newest first, one per key; a history key with no game in [games] is skipped. */
fun recentGames(
    history: List<GameKey>,
    games: List<Game>,
): List<Game> {
    val byKey = firstPerKey(games)
    return history.mapNotNull { byKey[it] }.take(RECENT_COUNT)
}

/** The games whose key is in [favorites], one per key, by title ignoring case. */
fun favoriteGames(
    favorites: Set<GameKey>,
    games: List<Game>,
): List<Game> = byTitle(firstPerKey(games).values.filter { it.key in favorites })

/** The number of games of each system, by system id. */
fun systemGameCounts(games: List<Game>): Map<String, Int> = games.groupingBy { it.system }.eachCount().toSortedMap()

/** The games of [system], by title ignoring case. */
fun gamesOfSystem(
    games: List<Game>,
    system: String,
): List<Game> = byTitle(games.filter { it.system == system })

private fun plain(text: String): String =
    Normalizer
        .normalize(
            text,
            Normalizer.Form.NFD,
        ).replace(COMBINING_MARKS, "")
        .lowercase()

/** The games whose title holds every word of [query], in any order, ignoring case and accents; none for a blank query. */
fun searchGames(
    games: List<Game>,
    query: String,
): List<Game> {
    if (query.isBlank()) {
        return emptyList()
    }
    val words = plain(query).trim().split(WHITESPACE)
    return games.filter { game ->
        val title = plain(game.title)
        words.all { it in title }
    }
}
