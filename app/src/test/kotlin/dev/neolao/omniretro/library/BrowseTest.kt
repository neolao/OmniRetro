package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowseTest {
    private fun game(
        title: String,
        crc: Long,
        system: String = "gba",
        path: String = "$title.gba",
    ) = Game(title, "A", path, path, system, crc)

    private val zelda = game("Zelda", 1)
    private val alpha = game("alpha", 2)
    private val mario = game("Mario", 3, "nes")
    private val games = listOf(alpha, mario, zelda)

    @Test
    fun `recent games follow the history order`() {
        val history = listOf(zelda.key, alpha.key, mario.key)
        assertEquals(listOf(zelda, alpha, mario), recentGames(history, games))
    }

    @Test
    fun `recent games skip absent keys and the next one fills`() {
        val history = (100L..111L).map { GameKey("gba", it) } + listOf(zelda.key)
        val present = (100L..108L).map { game("g$it", it) }
        val shown = recentGames(history.take(2) + history.drop(2) + listOf(alpha.key), present + games)
        assertEquals((100L..108L).map { "g$it" } + "Zelda", shown.map { it.title })
    }

    @Test
    fun `recent games hold at most ten`() {
        val many = (1L..12L).map { game("g$it", it) }
        assertEquals(many.take(10), recentGames(many.map { it.key }, many))
    }

    @Test
    fun `recent games list one row per key with the first copy`() {
        val copy = game("Zelda", 1, path = "copy/Zelda.gba")
        assertEquals(listOf(zelda), recentGames(listOf(zelda.key), listOf(zelda, copy)))
    }

    @Test
    fun `recent games are empty without history`() {
        assertEquals(emptyList<Game>(), recentGames(emptyList(), games))
    }

    @Test
    fun `favorite games are alphabetical ignoring case, one per key`() {
        val copy = game("Zelda", 1, path = "copy/Zelda.gba")
        val shown = favoriteGames(setOf(zelda.key, alpha.key), listOf(zelda, copy, mario, alpha))
        assertEquals(listOf(alpha, zelda), shown)
    }

    @Test
    fun `a favorite with no game is hidden`() {
        assertEquals(emptyList<Game>(), favoriteGames(setOf(GameKey("gba", 99)), games))
    }

    @Test
    fun `counts the games of each system sorted by system id`() {
        val counted = systemGameCounts(games + game("Zelda", 1, path = "copy/Zelda.gba"))
        assertEquals(listOf("gba" to 3, "nes" to 1), counted.toList())
    }

    @Test
    fun `counts no system for no game`() {
        assertEquals(emptyMap<String, Int>(), systemGameCounts(emptyList()))
    }

    @Test
    fun `lists the games of a system alphabetically ignoring case`() {
        val b = game("Beta", 4)
        assertEquals(listOf(alpha, b, zelda), gamesOfSystem(listOf(zelda, b, mario, alpha), "gba"))
    }

    @Test
    fun `search matches every word in any order`() {
        val g = game("Super Mario Land", 5)
        assertEquals(listOf(g), searchGames(listOf(g, zelda), "land  super"))
        assertEquals(emptyList<Game>(), searchGames(listOf(g), "mario zelda"))
    }

    @Test
    fun `search ignores case and accents in title and query`() {
        val g = game("Pokémon Émeraude", 6)
        assertEquals(listOf(g), searchGames(listOf(g), "pokemon EMERAUDE"))
        assertEquals(listOf(g), searchGames(listOf(g), "pokémon"))
    }

    @Test
    fun `search is empty for a blank query`() {
        assertEquals(emptyList<Game>(), searchGames(games, ""))
        assertEquals(emptyList<Game>(), searchGames(games, "   "))
    }
}
