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

        val titles = titlesByKey(index, mapOf("gba" to gba), emptyMap(), listOf("gba"))

        assertEquals(mapOf(GameKey("gba", 0x1ab) to "One Title", GameKey("gba", 0x2cd) to "two"), titles)
    }

    @Test
    fun `counts the games visibleGames lists`() {
        val index = index("a" to "gba", "b" to "nes", "c" to null, "d" to "gba")

        assertEquals(2, countPlayable(index, listOf("gba")) { _, _, _ -> false })
        assertEquals(
            visibleGames(index, emptyMap(), emptyMap(), listOf("gba")) { _, _, _ -> false }.size,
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

        val keys = visibleGames(index, emptyMap(), emptyMap(), listOf("gba")) { _, _, _ -> false }.map { it.key }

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
            visibleGames(index, emptyMap(), emptyMap(), listOf("gg"), isBios).map { it.title },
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
        val games = visibleGames(pbpIndex("psp"), emptyMap(), emptyMap(), listOf("psp")) { _, _, _ -> false }

        assertEquals(listOf("G (Disc 1)", "G (Disc 2)"), games.map { it.title })
    }

    @Test
    fun `groups Disc N pbp files of a PlayStation folder into one game`() {
        val games = visibleGames(pbpIndex("psx"), emptyMap(), emptyMap(), listOf("psx")) { _, _, _ -> false }

        assertEquals(listOf("G"), games.map { it.title })
    }

    @Test
    fun `shows a disc set once under disc 1 key, named by the set or by the database`() {
        val games = visibleGames(discIndex(), emptyMap(), emptyMap(), listOf("psx")) { _, _, _ -> false }

        assertEquals(listOf("Game", "Game (Disc 2)"), games.map { it.title })
        assertEquals(listOf(11L, 33L), games.map { it.crc })

        val named =
            visibleGames(
                discIndex(),
                mapOf("psx" to GameDatabase(mapOf(11L to "Game (USA)"))),
                emptyMap(),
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
                emptyMap(),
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

        val game = visibleGames(index, emptyMap(), emptyMap(), listOf("psx")) { _, _, _ -> false }.single()

        assertEquals("First.chd", game.fileName)
        assertEquals("Saga", game.saveBaseName())
    }

    private val psxSerials =
        mapOf(
            "psx" to
                SerialDatabase(
                    mapOf(
                        "SLPS-01204" to "Koushien (Japan)",
                        "SLUS-00001" to "Saga (USA) (Disc 1)",
                        "SLUS-00002" to "Other (USA) (Disc 1)",
                        "SLUS-00003" to "Triple (USA) (disc 1 of 3)",
                        "SLUS-00004" to "Tight (USA) (Disc1)",
                        "SLUS-00005" to "Ace Combat 3 - Electrosphere (Japan, Asia) (Disc 1) (Rev 1)",
                        "SLUS-00006" to "Final Fantasy VII (USA)",
                    ),
                ),
        )

    private fun serialIndex(vararg entries: Pair<String, LibraryEntry>) =
        LibraryIndex(mapOf("A" to FolderIndex(true, entries.toMap())))

    private fun titlesOf(
        index: LibraryIndex,
        databases: Map<String, GameDatabase> = emptyMap(),
        vararg systems: String,
    ) = visibleGames(index, databases, psxSerials, systems.toList()) { _, _, _ -> false }.map { it.title }

    @Test
    fun `titles a disc game by its serial whatever its file name`() {
        val index =
            serialIndex(
                "weird name.chd" to LibraryEntry(1, 1, 5, "psx", "weird name.chd", serial = "SLPS-01204"),
            )

        assertEquals(listOf("Koushien (Japan)"), titlesOf(index, systems = arrayOf("psx")))
    }

    @Test
    fun `keeps the file name of a disc game whose serial is unknown or missing`() {
        val index =
            serialIndex(
                "a.chd" to LibraryEntry(1, 1, 5, "psx", "a.chd", serial = "SLXX-99999"),
                "b.chd" to LibraryEntry(1, 1, 6, "psx", "b.chd"),
            )

        assertEquals(listOf("a", "b"), titlesOf(index, systems = arrayOf("psx")))
    }

    @Test
    fun `removes the disc mark from the serial title of a disc set`() {
        val index =
            serialIndex(
                "Saga (Disc 1).chd" to LibraryEntry(1, 1, 5, "psx", "Saga (Disc 1).chd", serial = "SLUS-00001"),
                "Saga (Disc 2).chd" to LibraryEntry(1, 1, 6, "psx", "Saga (Disc 2).chd", serial = "SLUS-00009"),
                "Triple (Disc 1).chd" to LibraryEntry(1, 1, 7, "psx", "Triple (Disc 1).chd", serial = "SLUS-00003"),
                "Triple (Disc 2).chd" to LibraryEntry(1, 1, 8, "psx", "Triple (Disc 2).chd"),
                "Tight (Disc 1).chd" to LibraryEntry(1, 1, 9, "psx", "Tight (Disc 1).chd", serial = "SLUS-00004"),
                "Tight (Disc 2).chd" to LibraryEntry(1, 1, 10, "psx", "Tight (Disc 2).chd"),
            )

        assertEquals(
            listOf("Saga (USA)", "Tight (USA)", "Triple (USA)"),
            titlesOf(index, systems = arrayOf("psx")),
        )
    }

    @Test
    fun `keeps a trailing disc mark in the serial title of a game that is not a set`() {
        val index = serialIndex("other.chd" to LibraryEntry(1, 1, 5, "psx", "other.chd", serial = "SLUS-00002"))

        assertEquals(listOf("Other (USA) (Disc 1)"), titlesOf(index, systems = arrayOf("psx")))
    }

    @Test
    fun `leaves the title of a cartridge game to its crc database`() {
        val index = serialIndex("a.gba" to LibraryEntry(1, 1, 0x1abL, "gba", "a.gba", serial = "SLPS-01204"))

        assertEquals(
            listOf("One Title"),
            titlesOf(index, mapOf("gba" to GameDatabase(mapOf(0x1abL to "One Title"))), "gba"),
        )
    }

    @Test
    fun `keeps the save name, the key and the file name of a game titled by serial`() {
        val index =
            serialIndex(
                "weird name.chd" to LibraryEntry(1, 1, 5, "psx", "weird name.chd", serial = "SLPS-01204"),
            )

        val game = visibleGames(index, emptyMap(), psxSerials, listOf("psx")) { _, _, _ -> false }.single()

        assertEquals("Koushien (Japan)", game.title)
        assertEquals("weird name", game.saveBaseName())
        assertEquals("weird name.chd", game.fileName)
        assertEquals(GameKey("psx", 5), game.key)
    }

    @Test
    fun `the cover of a game on several discs is the one of its first disc, any other cover follows the title`() {
        val entries =
            mapOf(
                "Saga (Disc 1).chd" to LibraryEntry(1, 1, 5, "psx", "Saga (Disc 1).chd"),
                "Saga (Disc 2).chd" to LibraryEntry(1, 1, 6, "psx", "Saga (Disc 2).chd"),
                "Solo.cue" to LibraryEntry(1, 1, 7, "psx", "Solo.cue", listOf("Solo.bin")),
                "Lone.chd" to LibraryEntry(1, 1, 8, "psx", "Lone.chd"),
            )
        val index = LibraryIndex(mapOf("f" to FolderIndex(true, entries)))

        val games = visibleGames(index, emptyMap(), emptyMap(), listOf("psx")) { _, _, _ -> false }

        assertEquals(listOf("Lone", "Saga", "Solo"), games.map { it.title })
        assertEquals(listOf("Lone", "Saga (Disc 1)", "Solo"), games.map { it.coverTitle })
    }

    private fun gamesOf(vararg entries: Pair<String, LibraryEntry>) =
        visibleGames(serialIndex(*entries), emptyMap(), psxSerials, listOf("psx")) { _, _, _ -> false }

    @Test
    fun `removes the disc mark of a set whose serial title has tags after it, the cover keeping the listed title`() {
        val game =
            gamesOf(
                "Ace (Disc 1).chd" to LibraryEntry(1, 1, 5, "psx", "Ace (Disc 1).chd", serial = "SLUS-00005"),
                "Ace (Disc 2).chd" to LibraryEntry(1, 1, 6, "psx", "Ace (Disc 2).chd"),
            ).single()

        assertEquals("Ace Combat 3 - Electrosphere (Japan, Asia) (Rev 1)", game.title)
        assertEquals("Ace Combat 3 - Electrosphere (Japan, Asia) (Disc 1) (Rev 1)", game.coverTitle)
    }

    @Test
    fun `adds the disc 1 mark to the cover of a set whose serial title has none`() {
        val game =
            gamesOf(
                "FF (Disc 1).chd" to LibraryEntry(1, 1, 5, "psx", "FF (Disc 1).chd", serial = "SLUS-00006"),
                "FF (Disc 2).chd" to LibraryEntry(1, 1, 6, "psx", "FF (Disc 2).chd"),
            ).single()

        assertEquals("Final Fantasy VII (USA)", game.title)
        assertEquals("Final Fantasy VII (USA) (Disc 1)", game.coverTitle)
    }

    @Test
    fun `keeps the serial title of a lone cue, which is a set of one disc, with its mark`() {
        val game =
            gamesOf(
                "Lone.cue" to LibraryEntry(1, 1, 5, "psx", "Lone.cue", listOf("Lone.bin"), "SLUS-00002"),
            ).single()

        assertEquals("Other (USA) (Disc 1)", game.title)
        assertEquals("Other (USA) (Disc 1)", game.coverTitle)
    }
}
