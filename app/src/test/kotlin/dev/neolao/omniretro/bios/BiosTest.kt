package dev.neolao.omniretro.bios

import dev.neolao.omniretro.library.FakeReadTree
import dev.neolao.omniretro.library.FolderIndex
import dev.neolao.omniretro.library.LibraryEntry
import dev.neolao.omniretro.library.LibraryIndex
import dev.neolao.omniretro.library.RomFolderSource
import dev.neolao.omniretro.library.arcadeKey
import dev.neolao.omniretro.library.scanLibrary
import dev.neolao.omniretro.library.visibleGames
import dev.neolao.omniretro.rom.crcOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class BiosTest {
    @get:Rule
    val temp = TemporaryFolder()

    // Sizes and CRC32 values computed independently with python zlib.crc32.
    private val good = "good bios".toByteArray()
    private val goodCrc = 0x05DA8C59L
    private val other = "other bios".toByteArray()
    private val otherCrc = 0xCEC26619L
    private val oldCopyCrc = 0x1EA54D39L
    private val entry = BiosEntry("gba", "test_bios.bin", 9, setOf(goodCrc), required = false)
    private val catalog = listOf(entry)

    private val rom = BiosSource.RomFolder("roms", "dumps/x.bin")
    private val inBiosFolder = BiosSource.BiosFolder("b1")

    private fun candidate(
        source: BiosSource,
        name: String = entry.fileName,
        size: Long = 9,
        crc: Long = goodCrc,
    ) = BiosCandidate(source, name, size, crc)

    private fun match(vararg candidates: BiosCandidate) = matchBios(catalog, candidates.toList()).getValue(entry)

    @Test
    fun `catalog holds the GBA bios`() {
        val gba = BIOS_CATALOG.single { it.system == "gba" }

        assertEquals("gba_bios.bin", gba.fileName)
        assertEquals(16384L, gba.size)
        assertEquals(setOf(0x81977335L), gba.crcs)
        assertEquals(false, gba.required)
    }

    @Test
    fun `finds the right bios under another name`() {
        assertEquals(BiosStatus.Found(rom), match(candidate(rom, name = "my dump.bin")))
    }

    @Test
    fun `prefers the bios folder over a rom folder`() {
        val status = match(candidate(rom), candidate(inBiosFolder, name = "b.bin"))

        assertEquals(BiosStatus.Found(inBiosFolder), status)
    }

    @Test
    fun `reports a wrong version when the expected name holds other content`() {
        assertEquals(BiosStatus.WrongVersion, match(candidate(rom, name = "TEST_BIOS.BIN", size = 10, crc = otherCrc)))
    }

    @Test
    fun `same size and name but other crc is a wrong version`() {
        assertEquals(BiosStatus.WrongVersion, match(candidate(rom, size = 9, crc = otherCrc)))
    }

    @Test
    fun `a correct file wins over a wrong one with the expected name`() {
        val wrong = candidate(inBiosFolder, crc = otherCrc)

        assertEquals(BiosStatus.Found(rom), match(wrong, candidate(rom, name = "z.bin")))
    }

    @Test
    fun `reports missing when no file has the content or the name`() {
        assertEquals(BiosStatus.Missing, match(candidate(rom, name = "unrelated.bin", crc = otherCrc)))
        assertEquals(BiosStatus.Missing, match())
    }

    private fun indexOf(
        reachable: Boolean,
        vararg files: Pair<String, LibraryEntry>,
    ) = LibraryIndex(mapOf("roms" to FolderIndex(reachable, files.toMap())))

    @Test
    fun `projects index entries of a catalog size with the last segment of the path as name`() {
        val index =
            indexOf(
                true,
                "dumps/x.bin" to LibraryEntry(9, 1, goodCrc, null, "x.bin"),
                "big.gba" to LibraryEntry(1000, 1, otherCrc, "gba", "big.gba"),
            )

        assertEquals(
            listOf(BiosCandidate(BiosSource.RomFolder("roms", "dumps/x.bin"), "x.bin", 9, goodCrc)),
            romFolderCandidates(index, catalog),
        )
    }

    @Test
    fun `projection keeps the entries of an unreachable rom folder`() {
        val index = indexOf(false, "x.bin" to LibraryEntry(9, 1, goodCrc, null, "x.bin"))

        assertEquals(
            listOf(BiosCandidate(BiosSource.RomFolder("roms", "x.bin"), "x.bin", 9, goodCrc)),
            romFolderCandidates(index, catalog),
        )
    }

    @Test
    fun `scan indexes a file of an accepted size with no system and keeps it out of the games`() {
        val tree =
            FakeReadTree().apply {
                put("dumps/x.bin", good)
                put("notes.txt", other)
            }

        val index =
            scanLibrary(listOf(RomFolderSource("roms", tree) { "ROMs" }), LibraryIndex(), { _, size -> size == 9L }) {}

        val entries = index.folders.getValue("roms").entries
        assertEquals(setOf("dumps/x.bin"), entries.keys)
        assertEquals(goodCrc, entries.getValue("dumps/x.bin").crc)
        assertEquals(null, entries.getValue("dumps/x.bin").system)
        assertEquals(emptyList<Any>(), visibleGames(index, emptyMap(), emptyMap(), listOf("gba")) { _, _, _ -> false })
    }

    @Test
    fun `scan reads no extra file by default`() {
        val tree = FakeReadTree().apply { put("dumps/x.bin", good) }

        val index = scanLibrary(listOf(RomFolderSource("roms", tree) { "ROMs" }), LibraryIndex()) {}

        assertEquals(emptyMap<String, LibraryEntry>(), index.folders.getValue("roms").entries)
        assertEquals(emptyList<String>(), tree.opened)
    }

    @Test
    fun `bios folder pass reads only files of a catalog size and ignores scratch names`() {
        val tree =
            FakeReadTree().apply {
                put("sub/my.bin", good)
                put("big.bin", ByteArray(50))
                put(".syncthing.tmp.bin", good)
            }

        val pass = scanBiosFolder(tree, catalog)

        assertEquals(
            BiosFolderPass.Listed(listOf(BiosCandidate(BiosSource.BiosFolder("sub/my.bin"), "my.bin", 9, goodCrc))),
            pass,
        )
        assertEquals(listOf("sub/my.bin"), tree.opened)
    }

    @Test
    fun `bios folder file named like the bios but of another size is a wrong version`() {
        val tree = FakeReadTree().apply { put("TEST_bios.bin", ByteArray(4)) }

        val pass = scanBiosFolder(tree, catalog) as BiosFolderPass.Listed

        assertEquals(BiosStatus.WrongVersion, matchBios(catalog, pass.candidates).getValue(entry))
        assertEquals(emptyList<String>(), tree.opened)
    }

    @Test
    fun `rom folder file named like the bios but of another size is a wrong version`() {
        val tree = FakeReadTree().apply { put("sub/test_bios.bin", ByteArray(4)) }
        val index =
            scanLibrary(
                listOf(RomFolderSource("roms", tree) { "ROMs" }),
                LibraryIndex(),
                { name, size -> mayBeBios(catalog, name, size) },
            ) {}

        val candidates = romFolderCandidates(index, catalog)

        assertEquals(BiosStatus.WrongVersion, matchBios(catalog, candidates).getValue(entry))
    }

    @Test
    fun `a correct bios elsewhere wins over a wrong sized one with the expected name`() {
        val tree =
            FakeReadTree().apply {
                put("test_bios.bin", ByteArray(4))
                put("other/dump.bin", good)
            }

        val pass = scanBiosFolder(tree, catalog) as BiosFolderPass.Listed

        assertEquals(
            BiosStatus.Found(BiosSource.BiosFolder("other/dump.bin")),
            matchBios(catalog, pass.candidates).getValue(entry),
        )
    }

    @Test
    fun `bios folder pass is unreachable when listing fails`() {
        val tree = FakeReadTree().apply { put("a.bin", good) }
        tree.unlistable += ""

        assertEquals(BiosFolderPass.Unreachable, scanBiosFolder(tree, catalog))
    }

    @Test
    fun `bios folder pass is unreachable when a file cannot be read`() {
        val tree =
            FakeReadTree().apply {
                put("a.bin", good)
                put("b.bin", good)
            }
        tree.unreadable += "b.bin"

        assertEquals(BiosFolderPass.Unreachable, scanBiosFolder(tree, catalog))
    }

    private fun found(source: BiosSource = rom) = mapOf(entry to BiosStatus.Found(source) as BiosStatus)

    @Test
    fun `plans a copy of a found bios that is absent`() {
        val plan = planBiosSync(found(), emptyMap(), emptyMap(), sourcesReachable = true)

        assertEquals(listOf(BiosCopy(entry, rom)), plan.copies)
        assertEquals(emptyList<String>(), plan.deletions)
    }

    @Test
    fun `plans a copy when the existing copy differs`() {
        val plan = planBiosSync(found(), mapOf(entry.fileName to oldCopyCrc), emptyMap(), sourcesReachable = true)

        assertEquals(listOf(BiosCopy(entry, rom)), plan.copies)
    }

    @Test
    fun `plans nothing when the existing copy is unchanged`() {
        val plan = planBiosSync(found(), mapOf(entry.fileName to goodCrc), emptyMap(), sourcesReachable = true)

        assertEquals(BiosSyncPlan(emptyList(), emptyList()), plan)
    }

    @Test
    fun `plans the deletion of a copy whose bios is missing or a wrong version`() {
        for (status in listOf(BiosStatus.Missing, BiosStatus.WrongVersion)) {
            val plan =
                planBiosSync(
                    mapOf(entry to status),
                    mapOf(entry.fileName to goodCrc),
                    emptyMap(),
                    sourcesReachable = true,
                )

            assertEquals(listOf(entry.fileName), plan.deletions)
        }
    }

    @Test
    fun `plans no deletion when a source was unreachable`() {
        val plan =
            planBiosSync(
                mapOf(entry to BiosStatus.Missing),
                mapOf(entry.fileName to goodCrc),
                emptyMap(),
                sourcesReachable = false,
            )

        assertEquals(BiosSyncPlan(emptyList(), emptyList()), plan)
    }

    @Test
    fun `never deletes a name outside the catalog`() {
        val plan =
            planBiosSync(
                mapOf(entry to BiosStatus.Missing),
                mapOf("custom.rom" to otherCrc),
                emptyMap(),
                sourcesReachable = true,
            )

        assertEquals(emptyList<String>(), plan.deletions)
    }

    private fun opener(vararg sources: Pair<BiosSource, ByteArray>): (BiosSource) -> InputStream {
        val bytes = sources.toMap()
        return { source -> ByteArrayInputStream(bytes[source] ?: throw IOException("gone")) }
    }

    @Test
    fun `applier copies through a temp file and leaves only the target`() {
        val dir = temp.newFolder("system")
        val plan = BiosSyncPlan(listOf(BiosCopy(entry, rom)), emptyList())

        val results = applyBiosSync(plan, dir, opener(rom to good))

        assertEquals(listOf<BiosCopyResult>(BiosCopyResult.Copied(entry)), results)
        assertEquals(listOf(entry.fileName), dir.list()!!.toList())
        assertTrue(good.contentEquals(dir.resolve(entry.fileName).readBytes()))
    }

    @Test
    fun `applier replaces a differing copy and deletes planned names only`() {
        val dir = temp.newFolder("system")
        dir.resolve(entry.fileName).writeBytes("old copy".toByteArray())
        dir.resolve("old_bios.bin").writeBytes(other)
        dir.resolve("custom.rom").writeBytes(other)
        val plan = BiosSyncPlan(listOf(BiosCopy(entry, rom)), listOf("old_bios.bin"))

        applyBiosSync(plan, dir, opener(rom to good))

        assertEquals(listOf("custom.rom", entry.fileName), dir.list()!!.sorted())
        assertTrue(good.contentEquals(dir.resolve(entry.fileName).readBytes()))
    }

    @Test
    fun `applier reports a failed copy and keeps the previous file`() {
        val dir = temp.newFolder("system")
        dir.resolve(entry.fileName).writeBytes("old copy".toByteArray())
        val plan = BiosSyncPlan(listOf(BiosCopy(entry, rom)), emptyList())

        val results = applyBiosSync(plan, dir, opener())

        assertTrue(results.single() is BiosCopyResult.Failed)
        assertEquals(listOf(entry.fileName), dir.list()!!.toList())
        assertEquals("old copy", dir.resolve(entry.fileName).readText())
    }

    @Test
    fun `applier creates a missing directory`() {
        val dir = temp.root.resolve("a/system")
        val plan = BiosSyncPlan(listOf(BiosCopy(entry, rom)), emptyList())

        applyBiosSync(plan, dir, opener(rom to good))

        assertTrue(good.contentEquals(dir.resolve(entry.fileName).readBytes()))
    }

    @Test
    fun `applier leaves no temp file and keeps the previous copy when the stream breaks`() {
        val dir = temp.newFolder("system")
        dir.resolve(entry.fileName).writeBytes("old copy".toByteArray())
        val plan = BiosSyncPlan(listOf(BiosCopy(entry, rom)), emptyList())
        val breaking: (BiosSource) -> InputStream = {
            object : InputStream() {
                private var count = 0

                override fun read(): Int {
                    if (count++ >= 3) {
                        throw IOException("stream broken")
                    }
                    return 1
                }
            }
        }

        val results = applyBiosSync(plan, dir, breaking)

        assertTrue(results.single() is BiosCopyResult.Failed)
        assertEquals(listOf(entry.fileName), dir.list()!!.toList())
        assertEquals("old copy", dir.resolve(entry.fileName).readText())
    }

    @Test
    fun `refresh keeps the copy of a rom folder bios whose re-read fails`() {
        val tree = FakeReadTree().apply { put("dumps/x.bin", good) }
        val sources = listOf(RomFolderSource("roms", tree) { "ROMs" })
        val first = scanLibrary(sources, LibraryIndex(), { _, size -> size == 9L }) {}
        val dir = temp.newFolder("system")
        dir.resolve(entry.fileName).writeBytes(good)
        tree.put("dumps/x.bin", good, lastModified = 2L)
        tree.unreadable += "dumps/x.bin"
        val second = scanLibrary(sources, first, { _, size -> size == 9L }) {}

        val outcome = refreshBios(catalog, second, null, emptyMap(), dir) { throw IOException("gone") }

        assertEquals(BiosStatus.Found(rom), outcome.statuses.getValue(entry))
        assertTrue(good.contentEquals(dir.resolve(entry.fileName).readBytes()))
    }

    @Test
    fun `catalog holds the optional Game Boy and Game Boy Color bios`() {
        val gb = BIOS_CATALOG.single { it.system == "gb" }
        val gbc = BIOS_CATALOG.single { it.system == "gbc" }

        assertEquals(BiosEntry("gb", "gb_bios.bin", 256, setOf(0x59C8598EL), required = false), gb)
        assertEquals(BiosEntry("gbc", "gbc_bios.bin", 2304, setOf(0x41884E46L), required = false), gbc)
    }

    @Test
    fun `a gb bios under another name is found by size and crc`() {
        val gb = BIOS_CATALOG.single { it.system == "gb" }

        val status = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "dmg dump.bin", 256, 0x59C8598EL))).getValue(gb)

        assertEquals(BiosStatus.Found(rom), status)
    }

    @Test
    fun `a gb bios file with other content is a wrong version`() {
        val gb = BIOS_CATALOG.single { it.system == "gb" }

        val status = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "gb_bios.bin", 256, otherCrc))).getValue(gb)

        assertEquals(BiosStatus.WrongVersion, status)
    }

    private fun biosOf(
        system: String,
        fileName: String,
    ) = BIOS_CATALOG.single { it.system == system && it.fileName == fileName }

    @Test
    fun `catalog holds the optional Sega bios`() {
        assertEquals(
            BiosEntry("md", "bios_MD.bin", 2048, setOf(0x3F888CF4L), required = false),
            biosOf("md", "bios_MD.bin"),
        )
        assertEquals(
            BiosEntry("sms", "bios_E.sms", 8192, setOf(0x0072ED54L), required = false),
            biosOf("sms", "bios_E.sms"),
        )
        assertEquals(
            BiosEntry("sms", "bios_U.sms", 8192, setOf(0x0072ED54L), required = false),
            biosOf("sms", "bios_U.sms"),
        )
        assertEquals(
            BiosEntry("sms", "bios_J.sms", 8192, setOf(0x48D44A13L), required = false),
            biosOf("sms", "bios_J.sms"),
        )
        assertEquals(BiosEntry("gg", "bios.gg", 1024, setOf(0x0EBEA9D4L), required = false), biosOf("gg", "bios.gg"))
    }

    @Test
    fun `one master system bios file fills both the europe and the usa entries`() {
        val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "sms.bin", 8192, 0x0072ED54L)))

        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("sms", "bios_E.sms")))
        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("sms", "bios_U.sms")))
        assertEquals(BiosStatus.Missing, statuses.getValue(biosOf("sms", "bios_J.sms")))
    }

    @Test
    fun `a mega drive bios file with other content is a wrong version`() {
        val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "bios_MD.bin", 2048, otherCrc)))

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("md", "bios_MD.bin")))
    }

    @Test
    fun `catalog holds the optional Atari bios`() {
        assertEquals(
            BiosEntry("atari7800", "7800 BIOS (U).rom", 4096, setOf(0x5D13730CL), required = false),
            biosOf("atari7800", "7800 BIOS (U).rom"),
        )
        assertEquals(
            BiosEntry("atari7800", "7800 BIOS (E).rom", 16384, setOf(0xD5B61170L), required = false),
            biosOf("atari7800", "7800 BIOS (E).rom"),
        )
        assertEquals(
            BiosEntry("lynx", "lynxboot.img", 512, setOf(0x0D973C9DL), required = false),
            biosOf("lynx", "lynxboot.img"),
        )
    }

    @Test
    fun `atari bios files are found by size and crc under another name`() {
        val statuses =
            matchBios(
                BIOS_CATALOG,
                listOf(
                    BiosCandidate(rom, "a.rom", 4096, 0x5D13730CL),
                    BiosCandidate(rom, "b.rom", 16384, 0xD5B61170L),
                    BiosCandidate(rom, "boot.img", 512, 0x0D973C9DL),
                ),
            )

        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("atari7800", "7800 BIOS (U).rom")))
        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("atari7800", "7800 BIOS (E).rom")))
        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("lynx", "lynxboot.img")))
    }

    @Test
    fun `the 7800 bios and the nds bios9 of the same size stay apart`() {
        val nds9 = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "bios9.bin", 4096, 0x2AB23573L)))
        val a7800 = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "7800.rom", 4096, 0x5D13730CL)))

        assertEquals(BiosStatus.Missing, nds9.getValue(biosOf("atari7800", "7800 BIOS (U).rom")))
        assertEquals(BiosStatus.Found(rom), nds9.getValue(biosOf("nds", "bios9.bin")))
        assertEquals(BiosStatus.Missing, a7800.getValue(biosOf("nds", "bios9.bin")))
    }

    @Test
    fun `a 7800 bios file with other content is a wrong version`() {
        val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "7800 BIOS (U).rom", 4096, otherCrc)))

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("atari7800", "7800 BIOS (U).rom")))
    }

    @Test
    fun `a file is a bios when a catalog entry has its size and crc`() {
        assertTrue(isBios(BIOS_CATALOG, "x.bin", 1024, 0x0EBEA9D4L))
        assertEquals(false, isBios(BIOS_CATALOG, "x.bin", 1024, otherCrc))
        assertEquals(false, isBios(BIOS_CATALOG, "x.bin", 1025, 0x0EBEA9D4L))
    }

    @Test
    fun `a bios under a game extension is kept in the index for detection but is not a game`() {
        val bios = ByteArray(1024) { it.toByte() }
        val crc =
            java.util.zip
                .CRC32()
                .also { it.update(bios) }
                .value
        val catalog = listOf(BiosEntry("gg", "bios.gg", 1024, setOf(crc), required = false))
        val tree =
            FakeReadTree().apply {
                put("gg/bios.gg", bios)
                put("gg/other.gg", ByteArray(10) { 7 })
            }

        val index = scanLibrary(listOf(RomFolderSource("roms", tree) { "ROMs" }), LibraryIndex()) {}
        val games =
            visibleGames(
                index,
                emptyMap(),
                emptyMap(),
                listOf("gg"),
            ) { name, size, c -> isBios(catalog, name, size, c) }

        assertEquals(listOf("other"), games.map { it.title })
        val candidates = romFolderCandidates(index, catalog)
        assertEquals(
            BiosStatus.Found(BiosSource.RomFolder("roms", "gg/bios.gg")),
            matchBios(catalog, candidates).getValue(catalog.single()),
        )
    }

    private val firmware = biosOf("nds", "firmware.bin")

    private fun ndsStatuses(vararg candidates: BiosCandidate) = matchBios(BIOS_CATALOG, candidates.toList())

    @Test
    fun `the Nintendo DS bios files are optional`() {
        val entries = BIOS_CATALOG.filter { it.system == "nds" }

        assertEquals(listOf("bios7.bin", "bios9.bin", "firmware.bin"), entries.map { it.fileName })
        assertEquals(listOf(16384L, 4096L, 262144L), entries.map { it.size })
        assertEquals(listOf(setOf(0x1280F0D5L), setOf(0x2AB23573L), emptySet()), entries.map { it.crcs })
        assertEquals(listOf(false, false, false), entries.map { it.required })
    }

    @Test
    fun `bios7 and bios9 are found by size and crc`() {
        val statuses =
            ndsStatuses(
                BiosCandidate(rom, "arm7.bin", 16384, 0x1280F0D5L),
                BiosCandidate(rom, "arm9.bin", 4096, 0x2AB23573L),
            )

        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("nds", "bios7.bin")))
        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("nds", "bios9.bin")))
    }

    @Test
    fun `bios7 and the gba bios of the same size stay apart`() {
        val statuses = ndsStatuses(BiosCandidate(rom, "gba_bios.bin", 16384, 0x81977335L))

        assertEquals(BiosStatus.Found(rom), statuses.getValue(biosOf("gba", "gba_bios.bin")))
        assertEquals(BiosStatus.Missing, statuses.getValue(biosOf("nds", "bios7.bin")))
    }

    @Test
    fun `bios7 and bios9 with other content are a wrong version`() {
        val statuses =
            ndsStatuses(
                BiosCandidate(rom, "bios7.bin", 16384, otherCrc),
                BiosCandidate(rom, "bios9.bin", 4096, otherCrc),
            )

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("nds", "bios7.bin")))
        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("nds", "bios9.bin")))
    }

    @Test
    fun `a firmware of the right name and size is found whatever its content`() {
        val statuses = ndsStatuses(BiosCandidate(rom, "Firmware.bin", 262144, otherCrc))

        assertEquals(BiosStatus.Found(rom), statuses.getValue(firmware))
    }

    @Test
    fun `a firmware of another size is a wrong version`() {
        val statuses = ndsStatuses(BiosCandidate(rom, "firmware.bin", 131072, otherCrc))

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(firmware))
    }

    @Test
    fun `a file of the firmware size under another name is not the firmware`() {
        val statuses = ndsStatuses(BiosCandidate(rom, "dump.bin", 262144, otherCrc))

        assertEquals(BiosStatus.Missing, statuses.getValue(firmware))
    }

    @Test
    fun `a firmware file is not a game but another file of its size is`() {
        assertTrue(isBios(BIOS_CATALOG, "firmware.bin", 262144, otherCrc))
        assertEquals(false, isBios(BIOS_CATALOG, "game.bin", 262144, otherCrc))
        assertEquals(false, isBios(BIOS_CATALOG, "firmware.bin", 131072, otherCrc))
    }

    @Test
    fun `a firmware is a bios candidate by its name or size`() {
        assertTrue(mayBeBios(BIOS_CATALOG, "FIRMWARE.BIN", 5))
        assertTrue(mayBeBios(BIOS_CATALOG, "x.bin", 262144))
    }

    @Test
    fun `a firmware copy already in the system directory is not copied again`() {
        val statuses = mapOf(firmware to BiosStatus.Found(rom))

        assertEquals(
            emptyList<BiosCopy>(),
            planBiosSync(statuses, mapOf("firmware.bin" to 7L), emptyMap(), true).copies,
        )
        assertEquals(listOf(BiosCopy(firmware, rom)), planBiosSync(statuses, emptyMap(), emptyMap(), true).copies)
    }

    @Test
    fun `a firmware copy whose crc differs from its source is copied again`() {
        val statuses = mapOf(firmware to BiosStatus.Found(rom))
        val sourceCrcs = mapOf("firmware.bin" to 7L)

        assertEquals(
            listOf(BiosCopy(firmware, rom)),
            planBiosSync(statuses, mapOf("firmware.bin" to 8L), sourceCrcs, true).copies,
        )
        assertEquals(
            emptyList<BiosCopy>(),
            planBiosSync(statuses, mapOf("firmware.bin" to 7L), sourceCrcs, true).copies,
        )
    }

    private val neogeo get() = BIOS_CATALOG.single { it.fileName == "neogeo.zip" }

    @Test
    fun `catalog holds the required neo geo bios under arcade`() {
        assertEquals("arcade", neogeo.system)
        assertTrue(neogeo.required)
    }

    @Test
    fun `neogeo zip is accepted by name whatever its size and crc`() {
        assertTrue(neogeo.accepts("neogeo.zip", 123456, 0x1234L))
        assertTrue(neogeo.accepts("NeoGeo.zip", 7, 0x99L))
    }

    @Test
    fun `another zip name is not the neo geo bios`() {
        assertFalse(neogeo.accepts("neogeo2.zip", 123456, 0x1234L))
        assertFalse(isBios(BIOS_CATALOG, "aes.zip", 123456, 0x1234L))
    }

    @Test
    fun `neogeo zip is a bios so it is not listed as a game`() {
        assertTrue(isBios(BIOS_CATALOG, "neogeo.zip", 98765, 0x5L))
        assertTrue(mayBeBios(BIOS_CATALOG, "NEOGEO.ZIP", 98765))
        val entry = LibraryEntry(98765, 1, arcadeKey("neogeo.zip"), "arcade", "neogeo.zip")
        val index = LibraryIndex(mapOf("roms" to FolderIndex(true, mapOf("arcade/neogeo.zip" to entry))))

        val games =
            visibleGames(
                index,
                emptyMap(),
                emptyMap(),
                listOf("arcade"),
            ) { name, size, crc -> isBios(BIOS_CATALOG, name, size, crc) }

        assertEquals(emptyList<Any>(), games)
    }

    @Test
    fun `a bios of the catalog with a size still needs that size`() {
        val gba = BIOS_CATALOG.single { it.system == "gba" }

        assertFalse(gba.accepts("gba_bios.bin", 16385, 0x81977335L))
    }

    @Test
    fun `a neo geo bios copy is compared with its source and not by size`() {
        assertTrue(neogeo.isCopiedAs(0xABL, 0xABL))
        assertFalse(neogeo.isCopiedAs(0xABL, 0xACL))
    }

    @Test
    fun `a neo geo bios of any size in the bios folder has its crc read`() {
        val tree = FakeReadTree().apply { put("neogeo.zip", byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)) }

        val pass = scanBiosFolder(tree, BIOS_CATALOG) as BiosFolderPass.Listed

        val candidate = pass.candidates.single()
        assertEquals(11L, candidate.size)
        assertEquals(crcOf(tree.open("neogeo.zip")), candidate.crc)
    }

    @Test
    fun `catalog holds the optional PlayStation bios and the required Sega CD bios`() {
        assertEquals(
            BiosEntry("psx", "scph1001.bin", 524288, setOf(0x37157331L, 0x55847D8CL), required = false),
            biosOf("psx", "scph1001.bin"),
        )
        assertEquals(setOf(0x171BDCECL), biosOf("psx", "scph101.bin").crcs)
        assertEquals(setOf(0x502224B6L), biosOf("psx", "scph7001.bin").crcs)
        assertEquals(setOf(0x8D8CB7E4L), biosOf("psx", "scph5501.bin").crcs)
        assertEquals(
            BiosEntry("segacd", "bios_CD_U.bin", 131072, setOf(0xC6D10268L, 0x9F6F6276L), required = true),
            biosOf("segacd", "bios_CD_U.bin"),
        )
        assertEquals(setOf(0x529AC15AL), biosOf("segacd", "bios_CD_E.bin").crcs)
        assertEquals(setOf(0x9D2DA8F2L), biosOf("segacd", "bios_CD_J.bin").crcs)
        assertEquals(listOf(false), BIOS_CATALOG.filter { it.system == "psx" }.map { it.required }.distinct())
        assertEquals(listOf(true), BIOS_CATALOG.filter { it.system == "segacd" }.map { it.required }.distinct())
    }

    @Test
    fun `the PC Engine CD needs the System Card 3, found by size and crc under any name`() {
        val card = biosOf("pcecd", "syscard3.pce")

        assertEquals(BiosEntry("pcecd", "syscard3.pce", 262144, setOf(0x6D9A73EFL), required = true), card)
        assertTrue(card.accepts("Super System Card.pce", 262144, 0x6D9A73EFL))
        assertFalse(card.accepts("syscard3.pce", 262144, otherCrc))
        assertFalse(card.accepts("syscard3.pce", 131072, 0x6D9A73EFL))
        assertTrue(isBios(BIOS_CATALOG, "card.bin", 262144, 0x6D9A73EFL))
    }

    @Test
    fun `a System Card 3 file with an unknown crc is a wrong version`() {
        val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "syscard3.pce", 262144, otherCrc)))

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("pcecd", "syscard3.pce")))
    }

    @Test
    fun `either known dump of a bios with several versions is found`() {
        val scph1001 = biosOf("psx", "scph1001.bin")
        for (crc in listOf(0x37157331L, 0x55847D8CL)) {
            val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "scph1001.bin", 524288, crc)))

            assertEquals(crc.toString(), BiosStatus.Found(rom), statuses.getValue(scph1001))
        }
    }

    @Test
    fun `a sega cd bios file with an unknown crc is a wrong version`() {
        val statuses = matchBios(BIOS_CATALOG, listOf(BiosCandidate(rom, "bios_CD_U.bin", 131072, otherCrc)))

        assertEquals(BiosStatus.WrongVersion, statuses.getValue(biosOf("segacd", "bios_CD_U.bin")))
    }

    @Test
    fun `a copy of an older version of a bios is not the right file`() {
        val scph1001 = biosOf("psx", "scph1001.bin")

        assertTrue(scph1001.isCopiedAs(0x55847D8CL, null))
        assertFalse(scph1001.isCopiedAs(otherCrc, null))
        assertFalse(scph1001.isCopiedAs(null, null))
    }
}
