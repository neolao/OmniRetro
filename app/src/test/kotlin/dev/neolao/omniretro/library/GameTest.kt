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
                        entries.associate { (name, system) ->
                            name to LibraryEntry(1, 1, 1, system, "$name.gba")
                        },
                    ),
                "B" to FolderIndex(false, mapOf("x" to LibraryEntry(1, 1, 1, "gba", "x.gba"))),
            ),
        )

    @Test
    fun `sorts titles ignoring case`() {
        val games =
            visibleGames(
                index("b" to "gba", "A" to "gba", "c" to "gba", "B2" to "gba"),
                emptyMap(),
                listOf("gba"),
            ) { _, _, _ -> false }

        assertEquals(listOf("A", "b", "B2", "c"), games.map { it.title })
    }

    @Test
    fun `counts the games visibleGames lists`() {
        val index = index("a" to "gba", "b" to "nes", "c" to null, "d" to "gba")

        assertEquals(2, countPlayable(index, listOf("gba")) { _, _, _ -> false })
        assertEquals(
            visibleGames(index, emptyMap(), listOf("gba")) { _, _, _ -> false }.size,
            countPlayable(index, listOf("gba")) { _, _, _ -> false },
        )
    }

    @Test
    fun `counts zero for no folder or no playable system`() {
        assertEquals(0, countPlayable(LibraryIndex(), listOf("gba")) { _, _, _ -> false })
        assertEquals(0, countPlayable(index("a" to "gba"), emptyList()) { _, _, _ -> false })
    }

    @Test
    fun `keys each game by its system and its own crc`() {
        val index =
            LibraryIndex(
                mapOf(
                    "A" to
                        FolderIndex(
                            true,
                            mapOf(
                                "one.gba" to LibraryEntry(1, 1, 111, "gba", "one.gba"),
                                "two.gba" to LibraryEntry(1, 1, 222, "gba", "two.gba"),
                            ),
                        ),
                ),
            )

        val keys = visibleGames(index, emptyMap(), listOf("gba")) { _, _, _ -> false }.map { it.key }

        assertEquals(listOf(GameKey("gba", 111), GameKey("gba", 222)), keys)
    }

    @Test
    fun `leaves out the files the bios predicate accepts, from the games and from the count`() {
        val index =
            LibraryIndex(
                mapOf(
                    "A" to
                        FolderIndex(
                            true,
                            mapOf(
                                "bios.gg" to LibraryEntry(1024, 1, 0xAAL, "gg", "bios.gg"),
                                "same size.gg" to LibraryEntry(1024, 1, 0xBBL, "gg", "same size.gg"),
                                "same crc.gg" to LibraryEntry(2048, 1, 0xAAL, "gg", "same crc.gg"),
                            ),
                        ),
                ),
            )
        val isBios = { _: String, size: Long, crc: Long -> size == 1024L && crc == 0xAAL }

        assertEquals(
            listOf("same crc", "same size"),
            visibleGames(index, emptyMap(), listOf("gg"), isBios).map { it.title },
        )
        assertEquals(2, countPlayable(index, listOf("gg"), isBios))
    }
}
