package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Test

class GameTest {
    private fun index(vararg entries: Pair<String, String?>) =
        LibraryIndex(
            mapOf(
                "A" to
                    FolderIndex(
                        true,
                        entries.associate {
                                (name, system) ->
                            name to LibraryEntry(1, 1, 1, system, "$name.gba")
                        },
                    ),
                "B" to FolderIndex(false, mapOf("x" to LibraryEntry(1, 1, 1, "gba", "x.gba"))),
            ),
        )

    @Test
    fun `sorts titles ignoring case`() {
        val games =
            visibleGames(index("b" to "gba", "A" to "gba", "c" to "gba", "B2" to "gba"), emptyMap(), listOf("gba"))

        assertEquals(listOf("A", "b", "B2", "c"), games.map { it.title })
    }

    @Test
    fun `counts the games visibleGames lists`() {
        val index = index("a" to "gba", "b" to "nes", "c" to null, "d" to "gba")

        assertEquals(2, countPlayable(index, listOf("gba")))
        assertEquals(visibleGames(index, emptyMap(), listOf("gba")).size, countPlayable(index, listOf("gba")))
    }

    @Test
    fun `counts zero for no folder or no playable system`() {
        assertEquals(0, countPlayable(LibraryIndex(), listOf("gba")))
        assertEquals(0, countPlayable(index("a" to "gba"), emptyList()))
    }
}
