package dev.neolao.omniretro.rom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscSetTest {
    @Test
    fun `reads the file names of the FILE lines of a cue`() {
        val cue =
            "FILE \"Game (Track 1).bin\" BINARY\n  TRACK 01 MODE2/2352\n    INDEX 01 00:00:00\n" +
                "FILE \"Game (Track 2).bin\" BINARY\n  TRACK 02 AUDIO\n"

        assertEquals(listOf("Game (Track 1).bin", "Game (Track 2).bin"), cueFileNames(cue))
    }

    @Test
    fun `reads a cue with CRLF, a byte order mark, lowercase keywords and unquoted names`() {
        val cue = "\uFEFFfile \"A B.bin\" binary\r\nREM comment\r\nFILE track2.bin BINARY\r\n"

        assertEquals(listOf("A B.bin", "track2.bin"), cueFileNames(cue))
    }

    @Test
    fun `reads no file name from an empty or garbage cue`() {
        assertEquals(emptyList<String>(), cueFileNames(""))
        assertEquals(emptyList<String>(), cueFileNames("\u0000\u0001 not a sheet\nFILES x\nFILE"))
    }

    @Test
    fun `reads the disc names of an m3u in order, skipping comments and blank lines`() {
        val m3u = "\uFEFF#EXTM3U\r\n\r\nDisc A.chd\r\n  # note\n Disc B.chd \n"

        assertEquals(listOf("Disc A.chd", "Disc B.chd"), m3uDiscNames(m3u))
    }

    @Test
    fun `groups a cue with its bins into one set named after the cue`() {
        val sets =
            discSetsOf(
                listOf("Bushido Blade 2.cue", "Bushido Blade 2.bin"),
                mapOf("Bushido Blade 2.cue" to listOf("Bushido Blade 2.bin")),
            )

        assertEquals(1, sets.size)
        assertEquals("Bushido Blade 2", sets[0].name)
        assertEquals(listOf("Bushido Blade 2.cue"), sets[0].discs)
        assertEquals(setOf("Bushido Blade 2.bin"), sets[0].hidden)
    }

    @Test
    fun `groups Disc N files into one set ordered by disc number and named without the disc`() {
        val names =
            listOf(
                "Final Fantasy VII (USA) (Disc 3).chd",
                "Final Fantasy VII (USA) (Disc 1).chd",
                "Final Fantasy VII (USA) (Disc 2).chd",
                "Other.chd",
            )

        val sets = discSetsOf(names, emptyMap())

        assertEquals(1, sets.size)
        assertEquals("Final Fantasy VII (USA)", sets[0].name)
        assertEquals(
            listOf(
                "Final Fantasy VII (USA) (Disc 1).chd",
                "Final Fantasy VII (USA) (Disc 2).chd",
                "Final Fantasy VII (USA) (Disc 3).chd",
            ),
            sets[0].discs,
        )
        assertEquals(
            setOf("Final Fantasy VII (USA) (Disc 2).chd", "Final Fantasy VII (USA) (Disc 3).chd"),
            sets[0].hidden,
        )
    }

    @Test
    fun `keeps the text after the disc number in the set name and tells revisions apart`() {
        val names =
            listOf("X (Disc 1) (Rev 1).chd", "X (Disc 2) (Rev 1).chd", "X (Disc 1).chd", "X (Disc 2).chd")

        val sets = discSetsOf(names, emptyMap())

        assertEquals(setOf("X (Rev 1)", "X"), sets.map { it.name }.toSet())
        assertEquals(2, sets.size)
    }

    @Test
    fun `groups only the Disc N files the caller accepts`() {
        val names = listOf("G (Disc 1).pbp", "G (Disc 2).pbp")

        assertTrue(discSetsOf(names, emptyMap()) { false }.isEmpty())
        assertEquals(1, discSetsOf(names, emptyMap()) { true }.size)
    }

    @Test
    fun `leaves a lone Disc 1 and discs of different extensions as single games`() {
        assertTrue(discSetsOf(listOf("Y (Disc 1).chd"), emptyMap()).isEmpty())
        assertTrue(discSetsOf(listOf("Y (Disc 1).chd", "Y (Disc 2).pbp"), emptyMap()).isEmpty())
    }

    @Test
    fun `groups Disc N cues and hides every bin`() {
        val names = listOf("Z (Disc 1).cue", "Z (Disc 1).bin", "Z (Disc 2).cue", "Z (Disc 2).bin")
        val references =
            mapOf("Z (Disc 1).cue" to listOf("Z (Disc 1).bin"), "Z (Disc 2).cue" to listOf("Z (Disc 2).bin"))

        val sets = discSetsOf(names, references)

        assertEquals(1, sets.size)
        assertEquals("Z", sets[0].name)
        assertEquals(listOf("Z (Disc 1).cue", "Z (Disc 2).cue"), sets[0].discs)
        assertEquals(setOf("Z (Disc 2).cue", "Z (Disc 1).bin", "Z (Disc 2).bin"), sets[0].hidden)
    }

    @Test
    fun `an m3u decides its set, takes its own name and hides itself and the other discs`() {
        val names = listOf("Saga.m3u", "Saga B.chd", "Saga A.chd")

        val sets = discSetsOf(names, mapOf("Saga.m3u" to listOf("Saga A.chd", "Saga B.chd")))

        assertEquals(1, sets.size)
        assertEquals("Saga", sets[0].name)
        assertEquals(listOf("Saga A.chd", "Saga B.chd"), sets[0].discs)
        assertEquals(setOf("Saga.m3u", "Saga B.chd"), sets[0].hidden)
    }

    @Test
    fun `an m3u beats the Disc N names and a disc it does not cite stays on its own`() {
        val names =
            listOf("G (Disc 1).chd", "G (Disc 2).chd", "G (Disc 3).chd", "G.m3u")

        val sets = discSetsOf(names, mapOf("G.m3u" to listOf("G (Disc 1).chd", "G (Disc 2).chd")))

        assertEquals(1, sets.size)
        assertEquals(listOf("G (Disc 1).chd", "G (Disc 2).chd"), sets[0].discs)
        assertTrue("G (Disc 3).chd" !in sets[0].hidden)
    }

    @Test
    fun `an m3u citing a cue hides its bins and a cited disc that is absent is left out`() {
        val names = listOf("M.m3u", "M1.cue", "M1.bin")
        val references = mapOf("M.m3u" to listOf("M1.cue", "M2.cue"), "M1.cue" to listOf("M1.bin"))

        val sets = discSetsOf(names, references)

        assertEquals(1, sets.size)
        assertEquals(listOf("M1.cue"), sets[0].discs)
        assertEquals(setOf("M.m3u", "M1.bin"), sets[0].hidden)
    }

    @Test
    fun `an m3u citing no present file makes no set`() {
        assertTrue(discSetsOf(listOf("N.m3u"), mapOf("N.m3u" to listOf("gone.chd"))).isEmpty())
        assertTrue(discSetsOf(listOf("N.m3u"), mapOf("N.m3u" to emptyList())).isEmpty())
    }

    @Test
    fun `a cue naming a missing bin is still a set`() {
        val sets = discSetsOf(listOf("Q.cue"), mapOf("Q.cue" to listOf("missing.bin")))

        assertEquals(listOf("Q.cue"), sets.single().discs)
    }

    @Test
    fun `matches the names a cue lists whatever their case and hides the bins found`() {
        val sets =
            discSetsOf(
                listOf("Game.CUE", "GAME (track 1).BIN"),
                mapOf("Game.CUE" to listOf("Game (Track 1).bin")),
            )

        assertEquals(setOf("GAME (track 1).BIN"), sets.single().hidden)
    }

    @Test
    fun `matches the discs an m3u lists whatever their case and gives the names found`() {
        val sets =
            discSetsOf(
                listOf("Saga.m3u", "Disc A.CHD", "disc b.chd"),
                mapOf("Saga.m3u" to listOf("disc a.chd", "Disc B.chd")),
            )

        assertEquals(listOf("Disc A.CHD", "disc b.chd"), sets.single().discs)
        assertEquals(setOf("Saga.m3u", "disc b.chd"), sets.single().hidden)
    }

    @Test
    fun `removes a disc mark in any of its spellings and keeps the tags after it`() {
        assertEquals("X (USA)", withoutDiscMark("X (Disc 1 of 2) (USA)"))
        assertEquals("X", withoutDiscMark("X (Disc1)"))
        assertEquals("X (Rev 1)", withoutDiscMark("X (disc 2) (Rev 1)"))
    }

    @Test
    fun `keeps a title without a disc mark as it is`() {
        assertEquals("Disc World (USA)", withoutDiscMark("Disc World (USA)"))
    }
}
