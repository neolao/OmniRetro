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
    fun `titles each game by its key text, from the database else the file name`() {
        val index =
            LibraryIndex(
                mapOf(
                    "A" to
                        FolderIndex(
                            true,
                            mapOf(
                                "one.gba" to LibraryEntry(1, 1, 0x1ab, "gba", "one.gba"),
                                "two.gba" to LibraryEntry(1, 1, 0x2cd, "gba", "two.gba"),
                            ),
                        ),
                ),
            )
        val gba = GameDatabase(mapOf(0x1abL to "One Title"))

        val titles = titlesByKey(index, mapOf("gba" to gba), listOf("gba"))

        assertEquals(mapOf(GameKey("gba", 0x1ab) to "One Title", GameKey("gba", 0x2cd) to "two"), titles)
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

    private fun discIndex() =
        LibraryIndex(
            mapOf(
                "A" to
                    FolderIndex(
                        true,
                        mapOf(
                            "d/Game (Disc 1).chd" to LibraryEntry(1, 1, 11, "psx", "Game (Disc 1).chd"),
                            "d/Game (Disc 2).chd" to LibraryEntry(1, 1, 22, "psx", "Game (Disc 2).chd"),
                            "e/Game (Disc 2).chd" to LibraryEntry(1, 1, 33, "psx", "Game (Disc 2).chd"),
                        ),
                    ),
            ),
        )

    private fun pbpIndex(system: String) =
        LibraryIndex(
            mapOf(
                "A" to
                    FolderIndex(
                        true,
                        mapOf(
                            "G (Disc 1).pbp" to LibraryEntry(1, 1, 11, system, "G (Disc 1).pbp"),
                            "G (Disc 2).pbp" to LibraryEntry(1, 1, 22, system, "G (Disc 2).pbp"),
                        ),
                    ),
            ),
        )

    @Test
    fun `keeps Disc N pbp files of a PSP folder as two games`() {
        val games = visibleGames(pbpIndex("psp"), emptyMap(), listOf("psp")) { _, _, _ -> false }

        assertEquals(listOf("G (Disc 1)", "G (Disc 2)"), games.map { it.title })
    }

    @Test
    fun `groups Disc N pbp files of a PlayStation folder into one game`() {
        val games = visibleGames(pbpIndex("psx"), emptyMap(), listOf("psx")) { _, _, _ -> false }

        assertEquals(listOf("G"), games.map { it.title })
    }

    @Test
    fun `shows a disc set once under disc 1 key, named by the set or by the database`() {
        val games = visibleGames(discIndex(), emptyMap(), listOf("psx")) { _, _, _ -> false }

        assertEquals(listOf("Game", "Game (Disc 2)"), games.map { it.title })
        assertEquals(listOf(11L, 33L), games.map { it.crc })

        val named =
            visibleGames(
                discIndex(),
                mapOf("psx" to GameDatabase(mapOf(11L to "Game (USA)"))),
                listOf("psx"),
            ) { _, _, _ -> false }
        assertEquals(listOf("Game (Disc 2)", "Game (USA)"), named.map { it.title })
    }

    @Test
    fun `counts a disc set once`() {
        assertEquals(2, countPlayable(discIndex(), listOf("psx")) { _, _, _ -> false })
    }

    @Test
    fun `names the save of a disc set after the set, not its database title, and of a file after itself`() {
        val named =
            visibleGames(
                discIndex(),
                mapOf("psx" to GameDatabase(mapOf(11L to "Game (USA)"))),
                listOf("psx"),
            ) { _, _, _ -> false }
        val set = named.first { it.title == "Game (USA)" }
        val single = named.first { it.title == "Game (Disc 2)" }

        assertEquals("Game", set.saveBaseName())
        assertEquals("Game (Disc 2)", single.saveBaseName())
    }

    @Test
    fun `names the save of a game started by an m3u after the m3u`() {
        val index =
            LibraryIndex(
                mapOf(
                    "A" to
                        FolderIndex(
                            true,
                            mapOf(
                                "Saga.m3u" to LibraryEntry(1, 1, 5, "psx", "Saga.m3u", listOf("First.chd")),
                                "First.chd" to LibraryEntry(1, 1, 6, "psx", "First.chd"),
                            ),
                        ),
                ),
            )

        val game = visibleGames(index, emptyMap(), listOf("psx")) { _, _, _ -> false }.single()

        assertEquals("First.chd", game.fileName)
        assertEquals("Saga", game.saveBaseName())
    }
}
