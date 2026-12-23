package dev.neolao.omniretro.rom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class DiscLaunchTest {
    /** Resolves [fileName] among [siblings]; the sheets in [sheets] list what they list, any other file must not be read. */
    private fun launch(
        fileName: String,
        siblings: List<String>,
        sheets: Map<String, List<String>> = emptyMap(),
        system: String = "psx",
        skipped: MutableList<String> = ArrayList(),
        indexed: Map<String, List<String>> = emptyMap(),
        documentUri: (String) -> String? = { "content://d/$it" },
    ): RomResolution? =
        discLaunch(
            system,
            fileName,
            siblings,
            indexed,
            { sheets[it] ?: throw IOException("read $it") },
            { name, _ -> skipped += name },
            documentUri,
        )

    private fun file(
        virtualPath: String,
        document: String,
    ) = DiscFile(virtualPath, "content://d/$document")

    @Test
    fun `launches a cue with its bins in the sheet order under one virtual folder`() {
        val result =
            launch(
                "G.cue",
                listOf("G.cue", "G (Track 1).bin", "G (Track 2).bin"),
                mapOf("G.cue" to listOf("G (Track 1).bin", "G (Track 2).bin")),
            )

        val expected =
            listOf(
                file("/disc/G.cue", "G.cue"),
                file("/disc/G (Track 1).bin", "G (Track 1).bin"),
                file("/disc/G (Track 2).bin", "G (Track 2).bin"),
            )
        assertEquals(RomResolution.Disc(expected, Core.PCSX_REARMED, "psx", listOf("G.cue")), result)
    }

    @Test
    fun `keeps the sheet spelling as virtual name and opens the document found whatever its case`() {
        val result = launch("G.CUE", listOf("G.CUE", "g (track 1).BIN"), mapOf("G.CUE" to listOf("G (Track 1).bin")))

        val expected = listOf(file("/disc/G.CUE", "G.CUE"), file("/disc/G (Track 1).bin", "g (track 1).BIN"))
        assertEquals(expected, (result as RomResolution.Disc).files)
    }

    @Test
    fun `launches a Sega CD cue on its core`() {
        val result = launch("S.cue", listOf("S.cue", "S.bin"), mapOf("S.cue" to listOf("S.bin")), system = "segacd")

        assertEquals(Core.GENESIS_PLUS_GX, (result as RomResolution.Disc).core)
        assertEquals("segacd", result.system)
    }

    @Test
    fun `launches a PC Engine CD cue on the PC Engine core`() {
        val result = launch("P.cue", listOf("P.cue", "P.bin"), mapOf("P.cue" to listOf("P.bin")), system = "pcecd")

        assertEquals(Core.MEDNAFEN_PCE_FAST, (result as RomResolution.Disc).core)
        assertEquals("pcecd", result.system)
        assertEquals(listOf("P.cue", "P.bin"), result.files.map { it.virtualPath.substringAfterLast('/') })
    }

    @Test
    fun `launches a PC Engine CD set named by Disc N through a written m3u`() {
        val result =
            launch("P (Disc 1).chd", listOf("P (Disc 2).chd", "P (Disc 1).chd"), system = "pcecd") as RomResolution.Disc

        assertEquals("pcecd", result.system)
        assertEquals(DiscM3u("/disc/P.m3u", "P (Disc 1).chd\nP (Disc 2).chd\n"), result.generatedM3u)
    }

    @Test
    fun `a PC Engine CD cue with a missing bin is a missing disc file`() {
        val result = launch("P.cue", listOf("P.cue"), mapOf("P.cue" to listOf("P.bin")), system = "pcecd")

        assertEquals(RomResolution.Failure.MissingDiscFile("P.cue", "P.bin"), result)
    }

    @Test
    fun `launches a set named by Disc N through a written m3u listing the discs, first`() {
        val result =
            launch("F (Disc 1).chd", listOf("F (Disc 2).chd", "F (Disc 1).chd", "Other.chd")) as RomResolution.Disc

        assertEquals(
            listOf(file("/disc/F (Disc 1).chd", "F (Disc 1).chd"), file("/disc/F (Disc 2).chd", "F (Disc 2).chd")),
            result.files,
        )
        assertEquals(DiscM3u("/disc/F.m3u", "F (Disc 1).chd\nF (Disc 2).chd\n"), result.generatedM3u)
    }

    @Test
    fun `lists the cues of a cue set in the written m3u and sends their bins`() {
        val result =
            launch(
                "Z (Disc 1).cue",
                listOf("Z (Disc 1).cue", "Z (Disc 1).bin", "Z (Disc 2).cue", "Z (Disc 2).bin"),
                mapOf(
                    "Z (Disc 1).cue" to listOf("Z (Disc 1).bin"),
                    "Z (Disc 2).cue" to listOf("Z (Disc 2).bin"),
                ),
            ) as RomResolution.Disc

        assertEquals(
            listOf(
                "Z (Disc 1).cue",
                "Z (Disc 1).bin",
                "Z (Disc 2).cue",
                "Z (Disc 2).bin",
            ).map { file("/disc/$it", it) },
            result.files,
        )
        assertEquals("Z (Disc 1).cue\nZ (Disc 2).cue\n", result.generatedM3u?.text)
    }

    @Test
    fun `sends the m3u of the player first and writes none`() {
        val result =
            launch(
                "A.chd",
                listOf("Saga.m3u", "B.chd", "A.chd"),
                mapOf("Saga.m3u" to listOf("A.chd", "B.chd")),
            ) as RomResolution.Disc

        val expected = listOf("Saga.m3u", "A.chd", "B.chd").map { file("/disc/$it", it) }
        assertEquals(expected, result.files)
        assertNull(result.generatedM3u)
    }

    @Test
    fun `names the discs of an m3u as it spells them and sends the bins of a cue it cites`() {
        val result =
            launch(
                "M1.CUE",
                listOf("M.m3u", "M1.CUE", "m1.bin", "M2.chd"),
                mapOf("M.m3u" to listOf("m1.cue", "M2.chd"), "M1.CUE" to listOf("M1.bin")),
            ) as RomResolution.Disc

        val expected =
            listOf(
                file("/disc/M.m3u", "M.m3u"),
                file("/disc/m1.cue", "M1.CUE"),
                file("/disc/M1.bin", "m1.bin"),
                file("/disc/M2.chd", "M2.chd"),
            )
        assertEquals(expected, result.files)
    }

    @Test
    fun `launches a game that is a lone m3u from the discs it lists`() {
        val result =
            launch("Saga.m3u", listOf("Saga.m3u", "A.chd"), mapOf("Saga.m3u" to listOf("A.chd"))) as RomResolution.Disc

        assertEquals(listOf("Saga.m3u", "A.chd").map { file("/disc/$it", it) }, result.files)
    }

    @Test
    fun `launches a single chd or pbp as one file, as before`() {
        val chd = launch("Game.chd", listOf("Game.chd", "Other.chd")) as RomResolution.Disc
        val pbp = launch("Game.pbp", listOf("Game.pbp"), system = "psx") as RomResolution.Disc

        assertEquals(listOf(file("Game.chd", "Game.chd")), chd.files)
        assertNull(chd.generatedM3u)
        assertEquals(listOf(file("Game.pbp", "Game.pbp")), pbp.files)
    }

    @Test
    fun `stops when a bin of a cue is not in the folder, naming it as the sheet spells it`() {
        val result =
            launch(
                "G.cue",
                listOf("G.cue", "G (Track 1).bin"),
                mapOf(
                    "G.cue" to listOf("G (Track 1).bin", "G (Track 2).bin"),
                ),
            )

        assertEquals(RomResolution.Failure.MissingDiscFile("G.cue", "G (Track 2).bin"), result)
    }

    @Test
    fun `stops when a disc of an m3u is not in the folder`() {
        val result =
            launch("A.chd", listOf("Saga.m3u", "A.chd"), mapOf("Saga.m3u" to listOf("A.chd", "B.chd")))

        assertEquals(RomResolution.Failure.MissingDiscFile("A.chd", "B.chd"), result)
    }

    @Test
    fun `stops when the first disc of an m3u is gone and the m3u is the game`() {
        val result = launch("Saga.m3u", listOf("Saga.m3u"), mapOf("Saga.m3u" to listOf("A.chd")))

        assertEquals(RomResolution.Failure.MissingDiscFile("Saga.m3u", "A.chd"), result)
    }

    @Test
    fun `cannot be read when the document of a file is unknown`() {
        val result =
            launch("G.cue", listOf("G.cue", "G.bin"), mapOf("G.cue" to listOf("G.bin"))) { name ->
                if (name == "G.bin") null else "content://d/$name"
            }

        assertEquals(RomResolution.Failure.Unreadable("G.cue"), result)
    }

    @Test
    fun `is not a disc launch for a cartridge system or an extension the platform does not read in place`() {
        assertNull(launch("Sonic.md", listOf("Sonic.md"), system = "md"))
        assertNull(launch("G.zip", listOf("G.zip"), system = "psx"))
    }

    @Test
    fun `carries the disc entry names in disc order, the cues of a set and not their bins`() {
        val result =
            launch(
                "Z (Disc 1).cue",
                listOf("Z (Disc 1).cue", "Z (Disc 1).bin", "Z (Disc 2).cue", "Z (Disc 2).bin"),
                mapOf(
                    "Z (Disc 1).cue" to listOf("Z (Disc 1).bin"),
                    "Z (Disc 2).cue" to listOf("Z (Disc 2).bin"),
                ),
            ) as RomResolution.Disc

        assertEquals(listOf("Z (Disc 1).cue", "Z (Disc 2).cue"), result.discNames)
    }

    @Test
    fun `carries the disc names of an m3u as it lists them`() {
        val result =
            launch(
                "G.m3u",
                listOf("G.m3u", "B.chd", "A.chd"),
                mapOf("G.m3u" to listOf("B.chd", "A.chd")),
            ) as RomResolution.Disc

        assertEquals(listOf("B.chd", "A.chd"), result.discNames)
    }

    @Test
    fun `carries the sets in the order the names give, the second disc not first`() {
        val result = launch("F (Disc 1).chd", listOf("F (Disc 2).chd", "F (Disc 1).chd")) as RomResolution.Disc

        assertEquals(listOf("F (Disc 1).chd", "F (Disc 2).chd"), result.discNames)
    }

    @Test
    fun `skips an unreadable m3u that is not the game's and names it`() {
        val skipped = ArrayList<String>()

        val result = launch("Lone.chd", listOf("Lone.chd", "Broken.m3u"), skipped = skipped)

        assertEquals(listOf("Lone.chd"), (result as RomResolution.Disc).discNames)
        assertEquals(listOf("Broken.m3u"), skipped)
    }

    @Test
    fun `still forms a set while skipping an unreadable m3u of another game`() {
        val skipped = ArrayList<String>()

        val siblings = listOf("F (Disc 1).chd", "F (Disc 2).chd", "Broken.m3u")

        val result = launch("F (Disc 1).chd", siblings, skipped = skipped)

        assertEquals(listOf("F (Disc 1).chd", "F (Disc 2).chd"), (result as RomResolution.Disc).discNames)
    }

    @Test
    fun `fails when the m3u that is the game cannot be read`() {
        val result = launch("G.m3u", listOf("G.m3u", "A.chd"))

        assertEquals(RomResolution.Failure.Unreadable("G.m3u"), result)
    }

    @Test
    fun `fails when the cue of a disc of the game cannot be read`() {
        val failure = runCatching { launch("G.cue", listOf("G.cue", "G.bin")) }.exceptionOrNull()

        assertEquals("read G.cue", failure?.message)
    }

    @Test
    fun `fails naming the m3u that lists the launched disc when it cannot be read`() {
        val siblings = listOf("G (Disc 1).chd", "G (Disc 2).chd", "G.m3u")
        val indexed = mapOf("G.m3u" to listOf("g (disc 1).CHD", "G (Disc 2).chd"))

        val result = launch("G (Disc 1).chd", siblings, indexed = indexed)

        assertEquals(RomResolution.Failure.Unreadable("G.m3u"), result)
    }

    @Test
    fun `skips an unreadable m3u the index does not tie to the launched disc while failing for the one it does`() {
        val skipped = ArrayList<String>()
        val siblings = listOf("G (Disc 1).chd", "G.m3u", "Other.m3u")
        val indexed = mapOf("G.m3u" to listOf("G (Disc 1).chd"), "Other.m3u" to listOf("Other.chd"))

        val result =
            launch(
                "G (Disc 1).chd",
                siblings,
                indexed = indexed,
                sheets =
                    mapOf(
                        "G.m3u" to listOf("G (Disc 1).chd"),
                    ),
                skipped = skipped,
            )

        assertEquals(listOf("Other.m3u"), skipped)
        assertEquals(listOf("G (Disc 1).chd"), (result as RomResolution.Disc).discNames)
    }
}
