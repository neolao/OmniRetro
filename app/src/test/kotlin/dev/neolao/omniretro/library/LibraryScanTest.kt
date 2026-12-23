package dev.neolao.omniretro.library

import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.isoVolume
import dev.neolao.omniretro.rom.prepareRom
import dev.neolao.omniretro.rom.rawFrames
import dev.neolao.omniretro.rom.resourceBytes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LibraryScanTest {
    private val known = "known game".toByteArray()
    private val zipped = "zipped game".toByteArray()
    private val unknown = "unknown game".toByteArray()

    // CRC32 values computed independently with python zlib.crc32.
    private val knownCrc = 0x8F783ECBL
    private val zippedCrc = 0x8F4E29FEL
    private val unknownCrc = 0xA96CDB08L

    private val database =
        mapOf(
            "gba" to
                GameDatabase(
                    mapOf(knownCrc to "Known Game (World)", zippedCrc to "Zipped Game (Europe)"),
                ),
        )

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private val found = mutableListOf<FoundEntry>()

    private fun scan(
        previous: LibraryIndex,
        vararg trees: Pair<String, FakeReadTree?>,
    ): LibraryIndex {
        val sources = trees.map { RomFolderSource(it.first, it.second) { "ROMs" } }
        return scanLibrary(sources, previous) { found += it }
    }

    private fun foundPaths() = found.map { it.path to it.read }

    private fun titles(index: LibraryIndex) =
        visibleGames(index, database, emptyMap(), listOf("gba")) { _, _, _ -> false }.map {
            it.title
        }

    private fun nominalTree() =
        FakeReadTree().apply {
            put("known.gba", known)
            put("sub/Unknown Thing.GBA", unknown)
            put("zipped.zip", zipOf("inner/zipped.gba" to zipped))
            put("known.srm", byteArrayOf(1))
            put("gamelist.xml", byteArrayOf(1))
            put("images/x.png", byteArrayOf(1))
            put("@eaDir/known.gba", known)
            put(".syncthing.x.tmp", byteArrayOf(1))
            put(".syncthing.y.gba", known)
            put("game.sync-conflict-20260101-ABC.gba", known)
        }

    @Test
    fun `lists known unknown and zipped games sorted and ignores everything else`() {
        val tree = nominalTree()
        val index = scan(LibraryIndex(), "roms" to tree)

        assertEquals(listOf("Known Game (World)", "Unknown Thing", "Zipped Game (Europe)"), titles(index))
        assertEquals(listOf("known.gba", "sub/Unknown Thing.GBA", "zipped.zip"), tree.opened.sorted())
    }

    @Test
    fun `stores the crc of the game inside a zip, never the title`() {
        val index = scan(LibraryIndex(), "roms" to nominalTree())
        val entries = index.folders.getValue("roms").entries

        assertEquals(zippedCrc, entries.getValue("zipped.zip").crc)
        assertEquals(unknownCrc, entries.getValue("sub/Unknown Thing.GBA").crc)
        assertEquals("gba", entries.getValue("sub/Unknown Thing.GBA").system)
    }

    @Test
    fun `does not open anything when nothing changed`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(emptyList<String>(), tree.opened)
        assertEquals(first, second)
    }

    @Test
    fun `opens only added and modified files on a rescan`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.opened.clear()
        tree.files.remove("known.gba")
        tree.put("new.gba", "new game".toByteArray())
        tree.put("zipped.zip", zipOf("z.gba" to "other".toByteArray()), lastModified = 2L)

        val second = scan(first, "roms" to tree)

        assertEquals(listOf("new.gba", "zipped.zip"), tree.opened.sorted())
        assertEquals(listOf("new", "Unknown Thing", "zipped"), titles(second))
        tree.opened.clear()
        scan(second, "roms" to tree)
        assertEquals(emptyList<String>(), tree.opened)
    }

    @Test
    fun `reads a file again when only its size changed`() {
        val tree = FakeReadTree().apply { put("a.gba", known, lastModified = 5L) }
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.put("a.gba", known + 1, lastModified = 5L)
        tree.opened.clear()

        scan(first, "roms" to tree)

        assertEquals(listOf("a.gba"), tree.opened)
    }

    @Test
    fun `does not reopen a zip without a game or a corrupt zip`() {
        val tree =
            FakeReadTree().apply {
                put("text.zip", zipOf("readme.txt" to known))
                put("empty.zip", zipOf())
                put("corrupt.zip", "not a zip at all".toByteArray())
                put("ok.gba", known)
            }
        val first = scan(LibraryIndex(), "roms" to tree)
        assertEquals(listOf("Known Game (World)"), titles(first))
        assertEquals(4, tree.opened.size)
        tree.opened.clear()

        scan(first, "roms" to tree)

        assertEquals(emptyList<String>(), tree.opened)
    }

    @Test
    fun `skips an unreadable file, indexes the others and retries it next scan`() {
        val tree = nominalTree()
        tree.unreadable += "known.gba"
        val first = scan(LibraryIndex(), "roms" to tree)
        assertEquals(listOf("Unknown Thing", "Zipped Game (Europe)"), titles(first))
        tree.opened.clear()
        tree.unreadable.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(listOf("known.gba"), tree.opened)
        assertEquals(3, titles(second).size)
    }

    @Test
    fun `keeps the previous entry of a file that can no longer be read`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.put("known.gba", known, lastModified = 2L)
        tree.unreadable += "known.gba"

        val second = scan(first, "roms" to tree)

        assertEquals(
            first.folders.getValue("roms").entries["known.gba"],
            second.folders.getValue("roms").entries["known.gba"],
        )
        assertEquals(3, titles(second).size)
    }

    @Test
    fun `leaves out a new file that cannot be read`() {
        val tree = nominalTree()
        tree.unreadable += "known.gba"

        val index = scan(LibraryIndex(), "roms" to tree)

        assertEquals(null, index.folders.getValue("roms").entries["known.gba"])
    }

    @Test
    fun `hides the games of an unreachable folder and shows them again without reading`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)

        val gone = scan(first, "roms" to null)
        assertEquals(emptyList<String>(), titles(gone))
        assertEquals(first.folders.getValue("roms").entries, gone.folders.getValue("roms").entries)
        assertEquals(false, gone.folders.getValue("roms").reachable)

        tree.opened.clear()
        val back = scan(gone, "roms" to tree)
        assertEquals(emptyList<String>(), tree.opened)
        assertEquals(3, titles(back).size)
        assertEquals(true, back.folders.getValue("roms").reachable)
    }

    @Test
    fun `treats a root that cannot be listed as unreachable`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.unlistable += ""

        val second = scan(first, "roms" to tree)

        assertEquals(false, second.folders.getValue("roms").reachable)
        assertEquals(first.folders.getValue("roms").entries, second.folders.getValue("roms").entries)
    }

    @Test
    fun `keeps the previous entries of a subfolder that cannot be listed`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.unlistable += "sub"
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertTrue(second.folders.getValue("roms").reachable)
        assertEquals(first.folders.getValue("roms").entries, second.folders.getValue("roms").entries)
        assertEquals(emptyList<String>(), tree.opened)
    }

    @Test
    fun `drops a removed folder and keeps same relative paths of two folders apart`() {
        val one = FakeReadTree().apply { put("a.gba", known) }
        val two = FakeReadTree().apply { put("a.gba", unknown) }
        val both = scan(LibraryIndex(), "one" to one, "two" to two)
        assertEquals(listOf("a", "Known Game (World)"), titles(both))
        assertEquals(
            2,
            visibleGames(
                both,
                database,
                emptyMap(),
                listOf("gba"),
            ) { _, _, _ -> false }.map { it.folderId }.distinct().size,
        )

        val onlyTwo = scan(both, "two" to two)

        assertEquals(setOf("two"), onlyTwo.folders.keys)
        assertEquals(listOf("a"), titles(onlyTwo))
    }

    @Test
    fun `lists no game of a system that cannot be played`() {
        val index = scan(LibraryIndex(), "roms" to nominalTree())

        assertEquals(
            emptyList<String>(),
            visibleGames(index, database, emptyMap(), listOf("nes")) { _, _, _ -> false }.map { it.title },
        )
    }

    @Test
    fun `sorts titles ignoring case`() {
        val tree =
            FakeReadTree().apply {
                put("b.gba", byteArrayOf(1))
                put("A.gba", byteArrayOf(2))
                put("c.gba", byteArrayOf(3))
            }

        assertEquals(listOf("A", "b", "c"), titles(scan(LibraryIndex(), "roms" to tree)))
    }

    @Test
    fun `a game carries what launching it needs`() {
        val index = scan(LibraryIndex(), "roms" to nominalTree())
        val game =
            visibleGames(index, database, emptyMap(), listOf("gba")) { _, _, _ -> false }.first {
                it.title ==
                    "Zipped Game (Europe)"
            }

        assertEquals("roms", game.folderId)
        assertEquals("zipped.zip", game.path)
        assertEquals("zipped.zip", game.fileName)
        assertEquals("gba", game.system)
    }

    private val firstCrc = 0xAF5BF9A6L

    @Test
    fun `the game of a zip is its first playable entry, skipping notes and directories`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("notes.txt"))
            zip.write(1)
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("a/"))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("a/first.gba"))
            zip.write("first game".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("second.gba"))
            zip.write("second game".toByteArray())
            zip.closeEntry()
        }
        val tree = FakeReadTree().apply { put("pack.zip", out.toByteArray()) }

        val entry =
            scan(LibraryIndex(), "roms" to tree)
                .folders
                .getValue("roms")
                .entries
                .getValue("pack.zip")

        assertEquals(firstCrc, entry.crc)
        assertEquals("gba", entry.system)
    }

    @Test
    fun `a zip with an entry name that is not valid UTF-8 is a file without game, not read again`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out, StandardCharsets.ISO_8859_1).use { zip ->
            zip.putNextEntry(ZipEntry("caf\u00E9\u00FF.gba"))
            zip.write(zipped)
            zip.closeEntry()
        }
        val tree = FakeReadTree().apply { put("cp437.zip", out.toByteArray()) }

        val first = scan(LibraryIndex(), "roms" to tree)
        assertEquals(
            null,
            first.folders
                .getValue("roms")
                .entries
                .getValue("cp437.zip")
                .system,
        )
        tree.opened.clear()
        scan(first, "roms" to tree)

        assertTrue(tree.opened.isEmpty())
    }

    @Test
    fun `a truncated zip is a file without game, not left out`() {
        val tree = FakeReadTree().apply { put("cut.zip", zipOf("inner/zipped.gba" to zipped).copyOf(50)) }

        val entry =
            scan(LibraryIndex(), "roms" to tree)
                .folders
                .getValue("roms")
                .entries
                .getValue("cut.zip")

        assertEquals(null, entry.system)
    }

    @Test
    fun `takes the crc from the entry header when the zip stores it there`() {
        val tree = FakeReadTree().apply { put("stored.zip", storedZipOf("zipped.gba", zipped)) }

        val entry =
            scan(LibraryIndex(), "roms" to tree)
                .folders
                .getValue("roms")
                .entries
                .getValue("stored.zip")

        assertEquals(zippedCrc, entry.crc)
        assertEquals("gba", entry.system)
    }

    @Test
    fun `a zip whose stream breaks partway is left out of the index and retried at the next scan`() {
        val tree = FakeReadTree().apply { put("broken.zip", zipOf("inner/zipped.gba" to zipped)) }
        tree.breaksAfter["broken.zip"] = 60

        val first = scan(LibraryIndex(), "roms" to tree)
        assertTrue(
            first.folders
                .getValue("roms")
                .entries
                .isEmpty(),
        )
        tree.breaksAfter.clear()
        val second = scan(first, "roms" to tree)

        assertEquals(
            zippedCrc,
            second.folders
                .getValue("roms")
                .entries
                .getValue("broken.zip")
                .crc,
        )
    }

    @Test
    fun `a file with the same size and date is not read again even if its bytes changed, as 0 and 0 from a provider`() {
        val tree = FakeReadTree().apply { put("a.gba", "AAAA".toByteArray(), lastModified = 0) }
        val first = scan(LibraryIndex(), "roms" to tree)
        tree.put("a.gba", "BBBB".toByteArray(), lastModified = 0)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertTrue(tree.opened.isEmpty())
        assertEquals(first, second)
    }

    @Test
    fun `identical files are separate games with the same title, ordered by folder then path`() {
        val a =
            FakeReadTree().apply {
                put("a.gba", known)
                put("copy/a.gba", known)
            }
        val b = FakeReadTree().apply { put("a.gba", known) }

        val games =
            visibleGames(
                scan(LibraryIndex(), "roms2" to b, "roms1" to a),
                database,
                emptyMap(),
                listOf("gba"),
            ) { _, _, _ -> false }

        assertEquals(listOf("Known Game (World)").let { it + it + it }, games.map { it.title })
        assertEquals(
            listOf("roms1" to "a.gba", "roms1" to "copy/a.gba", "roms2" to "a.gba"),
            games.map {
                it.folderId to it.path
            },
        )
    }

    @Test
    fun `reports each game of a first scan as freshly read`() {
        val index = scan(LibraryIndex(), "roms" to nominalTree())

        assertEquals(
            listOf("known.gba" to true, "sub/Unknown Thing.GBA" to true, "zipped.zip" to true),
            foundPaths(),
        )
        assertEquals(setOf("roms"), found.map { it.folderId }.toSet())
        assertEquals(
            index.folders
                .getValue("roms")
                .entries.values
                .toList(),
            found.map { it.entry },
        )
    }

    @Test
    fun `reports an unchanged file as not read and a new or changed file as read`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        found.clear()
        tree.put("new.gba", "new game".toByteArray())
        tree.put("zipped.zip", zipOf("z.gba" to "other".toByteArray()), lastModified = 2L)

        scan(first, "roms" to tree)

        assertEquals(
            listOf(
                "known.gba" to false,
                "sub/Unknown Thing.GBA" to false,
                "zipped.zip" to true,
                "new.gba" to true,
            ),
            foundPaths(),
        )
    }

    @Test
    fun `does not report a file that cannot be read`() {
        val tree = nominalTree()
        tree.unreadable += "known.gba"

        scan(LibraryIndex(), "roms" to tree)

        assertEquals(listOf("sub/Unknown Thing.GBA", "zipped.zip"), found.map { it.path })
    }

    @Test
    fun `does not report the entries carried over from a subfolder that cannot be listed`() {
        val tree = nominalTree()
        val first = scan(LibraryIndex(), "roms" to tree)
        found.clear()
        tree.unlistable += "sub"

        scan(first, "roms" to tree)

        assertEquals(listOf("known.gba" to false, "zipped.zip" to false), foundPaths())
    }

    @Test
    fun `does not report anything for an unreachable folder`() {
        val first = scan(LibraryIndex(), "roms" to nominalTree())
        found.clear()

        scan(first, "roms" to null)

        assertEquals(emptyList<Pair<String, Boolean>>(), foundPaths())
    }

    // 1024 bytes of i % 251; its CRC32 and the CRC32 of 512 bytes of 0xAA followed by it, computed with python zlib.crc32.
    private val payload = ByteArray(1024) { (it % 251).toByte() }
    private val payloadCrc = 0x7BE4DFD0L
    private val copierHeader = ByteArray(512) { 0xAA.toByte() }
    private val headered = copierHeader + payload
    private val headeredCrc = 0xE6BB4320L

    private fun scannedCrcOf(
        path: String,
        bytes: ByteArray,
    ): Long? = scannedCrcIn(FakeReadTree().apply { put(path, bytes) }, path)

    private fun scannedCrcIn(
        tree: FakeReadTree,
        path: String,
    ): Long? =
        scan(LibraryIndex(), "roms" to tree)
            .folders
            .getValue("roms")
            .entries[path]
            ?.crc

    @Test
    fun `a SNES file with a copier header gets the CRC of the bytes after the header`() {
        assertEquals(payloadCrc, scannedCrcOf("game.smc", headered))
        assertEquals(payloadCrc, CRC32().also { it.update(payload) }.value)
    }

    @Test
    fun `a SNES file without a copier header keeps the CRC of the whole file`() {
        assertEquals(payloadCrc, scannedCrcOf("game.sfc", payload))
    }

    @Test
    fun `a NES or GBA file of 512 plus whole kilobytes is not stripped`() {
        assertEquals(headeredCrc, scannedCrcOf("game.nes", headered))
        assertEquals(headeredCrc, scannedCrcOf("game.gba", headered))
    }

    @Test
    fun `a SNES game with a copier header inside a zip gets the headerless CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("game.zip", zipOf("game.smc" to headered)))
    }

    @Test
    fun `a SNES game without a copier header inside a zip keeps its CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("game.zip", zipOf("game.sfc" to payload)))
    }

    private fun storedZipOf(
        name: String,
        bytes: ByteArray,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val entry = ZipEntry(name)
            entry.method = ZipEntry.STORED
            entry.size = bytes.size.toLong()
            entry.compressedSize = bytes.size.toLong()
            entry.crc = CRC32().apply { update(bytes) }.value
            zip.putNextEntry(entry)
            zip.write(bytes)
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    @Test
    fun `a stored SNES zip entry with a copier header gets the headerless CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("game.zip", storedZipOf("game.smc", headered)))
    }

    @Test
    fun `a stored SNES zip entry without a copier header keeps its stored CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("game.zip", storedZipOf("game.sfc", payload)))
    }

    @Test
    fun `a SNES file read in small chunks gets the headerless CRC`() {
        val tree = FakeReadTree().apply { put("game.smc", headered) }
        tree.chunkSizes["game.smc"] = 100

        val entry =
            scan(LibraryIndex(), "roms" to tree)
                .folders
                .getValue("roms")
                .entries
                .getValue("game.smc")

        assertEquals(payloadCrc, entry.crc)
    }

    @Test
    fun `a SNES file larger than the read buffer gets the headerless CRC`() {
        // 128 KB of i % 251 behind a 512-byte header, CRC32 computed with python zlib.crc32.
        val big = ByteArray(128 * 1024) { (it % 251).toByte() }

        assertEquals(0x73EDB138L, scannedCrcOf("big.smc", copierHeader + big))
    }

    @Test
    fun `a SNES file holding only a copier header gets the CRC of no bytes`() {
        assertEquals(0L, scannedCrcOf("empty.smc", copierHeader))
    }

    // 130 KB of ((i * 37) xor (i shr 8)) and 0xFF; CRC32s computed with python zlib.crc32.
    private val longPayload = ByteArray(130 * 1024) { ((it * 37) xor (it shr 8)).toByte() }

    @Test
    fun `a long deflated SNES zip entry with a copier header gets the headerless CRC`() {
        assertEquals(0xD9E395C0L, scannedCrcOf("game.zip", zipOf("game.smc" to copierHeader + longPayload)))
    }

    @Test
    fun `a long deflated SNES zip entry without a copier header keeps the CRC of the whole entry`() {
        assertEquals(0xD9E395C0L, scannedCrcOf("game.zip", zipOf("game.sfc" to longPayload)))
    }

    @Test
    fun `a SNES file whose provider reports a size of 0 still gets the headerless CRC`() {
        val tree = FakeReadTree().apply { put("game.smc", headered) }
        tree.reportedSizes["game.smc"] = 0L

        assertEquals(payloadCrc, scannedCrcIn(tree, "game.smc"))
    }

    @Test
    fun `a deflated NES zip entry and a stored GBA zip entry of 512 plus whole kilobytes keep the full CRC`() {
        assertEquals(headeredCrc, scannedCrcOf("nes.zip", zipOf("game.nes" to headered)))
        assertEquals(headeredCrc, scannedCrcOf("gba.zip", storedZipOf("game.gba", headered)))
    }

    @Test
    fun `a SNES zip with a copier header read in small chunks gets the headerless CRC`() {
        val tree = FakeReadTree().apply { put("game.zip", zipOf("game.smc" to headered)) }
        tree.chunkSizes["game.zip"] = 100

        assertEquals(payloadCrc, scannedCrcIn(tree, "game.zip"))
    }

    private val binBytes = "mega drive dump".toByteArray()

    private fun binTree() =
        FakeReadTree().apply {
            put("megadrive/Hacks/hack.bin", binBytes)
            put("Games/other.bin", binBytes)
            put("loose.bin", binBytes)
            put("md/pack.zip", zipOf("inside.bin" to binBytes))
            put("Games/pack.zip", zipOf("inside.bin" to binBytes))
        }

    private fun systemsOf(index: LibraryIndex) =
        index.folders
            .getValue("roms")
            .entries
            .mapValues { it.value.system }

    @Test
    fun `a bin is a mega drive game only under a mega drive folder name, loose or zipped`() {
        val index = scan(LibraryIndex(), "roms" to binTree())

        assertEquals(
            mapOf(
                "megadrive/Hacks/hack.bin" to "md",
                "md/pack.zip" to "md",
                "Games/pack.zip" to null,
            ),
            systemsOf(index),
        )
        assertEquals(
            listOf(
                "md/pack.zip",
                "megadrive/Hacks/hack.bin",
            ),
            visibleGames(index, emptyMap(), emptyMap(), listOf("md")) { _, _, _ -> false }
                .map {
                    it.path
                }.sorted(),
        )
    }

    @Test
    fun `a bin at the root of a rom folder named Genesis is a mega drive game`() {
        val tree = FakeReadTree().apply { put("loose.bin", binBytes) }

        val index = scanLibrary(listOf(RomFolderSource("roms", tree) { "Genesis" }), LibraryIndex()) {}

        assertEquals(mapOf("loose.bin" to "md"), systemsOf(index))
    }

    @Test
    fun `a scan asks each folder for its root name once however many files it reads`() {
        val tree = FakeReadTree().apply { put("a.bin", binBytes) }
        tree.put("b.bin", binBytes)
        tree.put("c.bin", binBytes)
        var asked = 0

        scanLibrary(listOf(RomFolderSource("roms", tree) { asked++.let { "Genesis" } }), LibraryIndex()) {}

        assertEquals(1, asked)
    }

    @Test
    fun `a scan never asks the root name of a folder it cannot reach`() {
        var asked = 0

        scanLibrary(listOf(RomFolderSource("roms", null) { asked++.let { "Genesis" } }), LibraryIndex()) {}

        assertEquals(0, asked)
    }

    @Test
    fun `a source that is not scanned never asks its root name`() {
        var asked = 0

        RomFolderSource("roms", FakeReadTree()) { asked++.let { "Genesis" } }

        assertEquals(0, asked)
    }

    @Test
    fun `launching a listed zip with a bin prepares the same system the scan listed`() {
        val tree = binTree()
        val index = scan(LibraryIndex(), "roms" to tree)
        val game =
            visibleGames(
                index,
                emptyMap(),
                emptyMap(),
                listOf("md"),
            ) { _, _, _ -> false }.single { it.path == "md/pack.zip" }
        val dir =
            java.nio.file.Files
                .createTempDirectory("rom")
                .toFile()

        val resolution =
            prepareRom(game.fileName, { tree.open(game.path) }, dir, game.system, game.crc) { throw it }

        assertEquals(game.system, (resolution as RomResolution.Prepared).system)
        dir.deleteRecursively()
    }

    private val header7800 = byteArrayOf(1) + "ATARI7800".toByteArray() + ByteArray(118)
    private val headerLynx = "LYNX".toByteArray() + ByteArray(60)

    @Test
    fun `a 7800 or Lynx game with its header inside a zip, deflated or stored, gets the headerless CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("a.zip", zipOf("game.a78" to header7800 + payload)))
        assertEquals(payloadCrc, scannedCrcOf("a.zip", storedZipOf("game.a78", header7800 + payload)))
        assertEquals(payloadCrc, scannedCrcOf("l.zip", zipOf("game.lnx" to headerLynx + payload)))
        assertEquals(payloadCrc, scannedCrcOf("l.zip", storedZipOf("game.lnx", headerLynx + payload)))
    }

    @Test
    fun `a 7800 or Lynx game without a header inside a zip keeps the CRC of the whole entry`() {
        assertEquals(payloadCrc, scannedCrcOf("a.zip", zipOf("game.a78" to payload)))
        assertEquals(payloadCrc, scannedCrcOf("a.zip", storedZipOf("game.a78", payload)))
        assertEquals(payloadCrc, scannedCrcOf("l.zip", storedZipOf("game.lnx", payload)))
    }

    @Test
    fun `a bin is an atari game only under an atari folder name, loose or zipped`() {
        val tree =
            FakeReadTree().apply {
                put("Atari 2600/vcs.bin", binBytes)
                put("7800/pro.bin", binBytes)
                put("Atari 2600/pack.zip", zipOf("inside.bin" to binBytes))
                put("Games/pack.zip", zipOf("inside.bin" to binBytes))
                put("Games/other.bin", binBytes)
            }

        assertEquals(
            mapOf(
                "Atari 2600/vcs.bin" to "atari2600",
                "7800/pro.bin" to "atari7800",
                "Atari 2600/pack.zip" to "atari2600",
                "Games/pack.zip" to null,
            ),
            systemsOf(scan(LibraryIndex(), "roms" to tree)),
        )
    }

    @Test
    fun `a loose 7800 or Lynx file with its header gets the headerless CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("game.a78", header7800 + payload))
        assertEquals(payloadCrc, scannedCrcOf("game.lnx", headerLynx + payload))
        assertEquals(payloadCrc, scannedCrcOf("game.a78", payload))
    }

    @Test
    fun `a headered bin under an Atari 7800 folder gets the headerless CRC`() {
        assertEquals(payloadCrc, scannedCrcOf("Atari 7800/game.bin", header7800 + payload))
        assertEquals(0x2DEB8C76L, scannedCrcOf("Atari 2600/game.bin", header7800 + payload))
    }

    private val arcadeNames = setOf(0xD16E4CC6L, 0x5B3E8E87L)

    private fun scanArcade(
        rootName: String,
        tree: FakeReadTree,
    ): Map<String, LibraryEntry> =
        scanLibrary(
            listOf(RomFolderSource("roms", tree) { rootName }),
            LibraryIndex(),
            isArcadeGame = { it in arcadeNames },
        ) {}.folders.getValue("roms").entries

    private val romSet = zipOf("gridlee.1" to known, "gridlee.2" to unknown)

    @Test
    fun `lists a zip under an arcade folder as arcade whatever it holds`() {
        val tree =
            FakeReadTree().apply {
                put("Arcade/holds nes.zip", zipOf("game.nes" to known))
                put("sets/FBNeo/other.zip", romSet)
            }

        val entries = scanArcade("ROMs", tree)

        assertEquals("arcade", entries.getValue("Arcade/holds nes.zip").system)
        assertEquals("arcade", entries.getValue("sets/FBNeo/other.zip").system)
    }

    @Test
    fun `lists a zip as arcade when the rom folder itself is called fbneo`() {
        val tree = FakeReadTree().apply { put("any name.zip", romSet) }

        assertEquals("arcade", scanArcade("fbneo", tree).getValue("any name.zip").system)
    }

    @Test
    fun `lists a zip without a playable rom as arcade when its name is in the list`() {
        val tree = FakeReadTree().apply { put("gridlee.zip", romSet) }

        assertEquals("arcade", scanArcade("ROMs", tree).getValue("gridlee.zip").system)
    }

    @Test
    fun `keeps a zip holding another console's rom on that console even with an arcade name`() {
        val tree = FakeReadTree().apply { put("vsduckhunt.zip", zipOf("vsduckhunt.nes" to known)) }

        assertEquals("nes", scanArcade("ROMs", tree).getValue("vsduckhunt.zip").system)
    }

    @Test
    fun `leaves a zip without a playable rom and an unknown name unlisted`() {
        val tree = FakeReadTree().apply { put("mystery.zip", romSet) }

        assertEquals(null, scanArcade("ROMs", tree).getValue("mystery.zip").system)
    }

    @Test
    fun `does not list a corrupt zip as arcade even under an arcade folder`() {
        val tree =
            FakeReadTree().apply {
                put("arcade/broken.zip", "not a zip at all".toByteArray())
                put("gridlee.zip", "not a zip at all".toByteArray())
            }

        val entries = scanArcade("ROMs", tree)

        assertEquals(null, entries.getValue("arcade/broken.zip").system)
        assertEquals(null, entries.getValue("gridlee.zip").system)
    }

    @Test
    fun `stores the crc of the lowercase romset name for an arcade zip`() {
        val tree =
            FakeReadTree().apply {
                put("lower/gridlee.zip", romSet)
                put("upper/Gridlee.ZIP", romSet)
            }

        val entries = scanArcade("arcade", tree)

        // CRC32 of "gridlee" computed independently with python zlib.crc32.
        assertEquals(0xD16E4CC6L, entries.getValue("lower/gridlee.zip").crc)
        assertEquals(0xD16E4CC6L, entries.getValue("upper/Gridlee.ZIP").crc)
    }

    private val cueText = "FILE \"Bushido Blade 2.bin\" BINARY\n"

    // CRC32 values computed independently with python zlib.crc32.
    private val cueCrc = 0x218F583CL
    private val discOneCrc = 0x5996FA31L

    private fun discGames(index: LibraryIndex) =
        visibleGames(index, emptyMap(), emptyMap(), listOf("psx", "psp")) { _, _, _ -> false }

    private fun scanDiscs(tree: FakeReadTree) = scan(LibraryIndex(), "roms" to tree)

    @Test
    fun `lists a cue with its bin as one game whose crc is the cue file crc`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/Bushido Blade 2.cue", cueText.toByteArray())
                put("PlayStation/Bushido Blade 2.bin", ByteArray(5000) { 7 })
            }

        val games = discGames(scanDiscs(tree))

        assertEquals(listOf("Bushido Blade 2"), games.map { it.title })
        assertEquals(cueCrc, games.single().crc)
        assertEquals("psx", games.single().system)
    }

    @Test
    fun `lists Disc N chd files as one game named without the disc and keyed by disc 1`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/FF7 (Disc 1).chd", "disc one".toByteArray())
                put("PlayStation/FF7 (Disc 2).chd", "disc two".toByteArray())
            }

        val games = discGames(scanDiscs(tree))

        assertEquals(listOf("FF7"), games.map { it.title })
        assertEquals("FF7 (Disc 1).chd", games.single().fileName)
        assertEquals(discOneCrc, games.single().crc)
    }

    @Test
    fun `lists an m3u set once under the m3u name keyed by its first disc`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/Saga.m3u", "Saga B.chd\nSaga A.chd\n".toByteArray())
                put("PlayStation/Saga A.chd", "disc two".toByteArray())
                put("PlayStation/Saga B.chd", "disc one".toByteArray())
            }

        val games = discGames(scanDiscs(tree))

        assertEquals(listOf("Saga"), games.map { it.title })
        assertEquals(discOneCrc, games.single().crc)
    }

    @Test
    fun `an m3u decides over the Disc N names and the disc it does not cite is its own game`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/G.m3u", "G (Disc 1).chd\nG (Disc 2).chd\n".toByteArray())
                put("PlayStation/G (Disc 1).chd", "disc one".toByteArray())
                put("PlayStation/G (Disc 2).chd", "disc two".toByteArray())
                put("PlayStation/G (Disc 3).chd", "disc three".toByteArray())
            }

        val games = discGames(scanDiscs(tree))

        assertEquals(listOf("G", "G (Disc 3)"), games.map { it.title })
    }

    @Test
    fun `a lone Disc 1 stays a game under its own name`() {
        val tree = FakeReadTree().apply { put("PlayStation/Solo (Disc 1).chd", "disc one".toByteArray()) }

        assertEquals(listOf("Solo (Disc 1)"), discGames(scanDiscs(tree)).map { it.title })
    }

    @Test
    fun `a pbp is PSP outside a PlayStation folder and PlayStation inside one`() {
        val tree =
            FakeReadTree().apply {
                put("Games/a.pbp", "a".toByteArray())
                put("PS1/b.pbp", "b".toByteArray())
            }

        val systems = discGames(scanDiscs(tree)).associate { it.title to it.system }

        assertEquals(mapOf("a" to "psp", "b" to "psx"), systems)
    }

    @Test
    fun `a cue inside a zip is not a game`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/pack.zip", zipOf("x.cue" to cueText.toByteArray(), "x.bin" to ByteArray(10)))
            }

        assertEquals(emptyList<String>(), discGames(scanDiscs(tree)).map { it.title })
    }

    @Test
    fun `does not open an unchanged cue again`() {
        val tree = FakeReadTree().apply { put("PlayStation/a.cue", cueText.toByteArray()) }
        val first = scanDiscs(tree)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(emptyList<String>(), tree.opened)
        assertEquals(first, second)
    }

    @Test
    fun `reads a changed cue again and follows its new bins`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a (Disc 1).cue", "FILE \"one.bin\" BINARY\n".toByteArray())
                put("PlayStation/a (Disc 2).cue", "FILE \"two.bin\" BINARY\n".toByteArray())
                put("PlayStation/two.bin", ByteArray(3))
            }
        val first = scanDiscs(tree)
        tree.put("PlayStation/a (Disc 2).cue", "FILE \"other.bin\" BINARY\n".toByteArray(), lastModified = 9L)

        val second = scan(first, "roms" to tree)

        assertEquals(
            listOf("other.bin"),
            second.folders
                .getValue("roms")
                .entries
                .getValue("PlayStation/a (Disc 2).cue")
                .references,
        )
    }

    @Test
    fun `keeps the previous entry of a cue that cannot be read`() {
        val tree = FakeReadTree().apply { put("PlayStation/a.cue", cueText.toByteArray()) }
        val first = scanDiscs(tree)
        tree.put("PlayStation/a.cue", "FILE \"b.bin\" BINARY\n".toByteArray(), lastModified = 5L)
        tree.unreadable += "PlayStation/a.cue"

        val second = scan(first, "roms" to tree)

        assertEquals(first, second)
    }

    @Test
    fun `leaves out a new cue that cannot be read and one larger than the sheet limit`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", cueText.toByteArray())
                put("PlayStation/huge.cue", ByteArray(1024 * 1024) { 'x'.code.toByte() })
            }
        tree.unreadable += "PlayStation/a.cue"

        assertEquals(emptyList<String>(), discGames(scanDiscs(tree)).map { it.title })
    }

    @Test
    fun `lists a cue naming a missing bin and a garbage cue`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/missing.cue", "FILE \"gone.bin\" BINARY\n".toByteArray())
                put("PlayStation/garbage.cue", byteArrayOf(0, 1, 2, -1))
                put("PlayStation/empty.cue", ByteArray(0))
            }

        assertEquals(listOf("empty", "garbage", "missing"), discGames(scanDiscs(tree)).map { it.title })
    }

    private val psxVolume = isoVolume(listOf("SYSTEM.CNF;1" to "BOOT = cdrom:\\SLUS_012.34;1".toByteArray()))
    private val otherPsxVolume = isoVolume(listOf("SYSTEM.CNF;1" to "BOOT = cdrom:\\SLES_005.81;1".toByteArray()))
    private val psxBin = rawFrames(psxVolume, 2)
    private val serialTitles =
        mapOf(
            "psx" to
                SerialDatabase(
                    mapOf(
                        "SLUS-01234" to "Serial Game (USA)",
                        "SLES-00581" to "Set Game (Europe) (Disc 1)",
                        "ULUS-10041" to "Portable Game (USA)",
                    ),
                ),
            "psp" to SerialDatabase(mapOf("ULUS-10041" to "Portable Game (USA)")),
        )

    private fun entryOf(
        index: LibraryIndex,
        path: String,
    ) = index.folders
        .getValue("roms")
        .entries
        .getValue(path)

    private fun serialTitlesOf(index: LibraryIndex) =
        visibleGames(index, emptyMap(), serialTitles, listOf("psx", "psp")) { _, _, _ -> false }.map { it.title }

    @Test
    fun `reads the serial of a chd and shows the title of the serial list`() {
        val tree = FakeReadTree().apply { put("PlayStation/whatever name.chd", resourceBytes("psx-cdlz.chd")) }

        val index = scanDiscs(tree)

        assertEquals("SLUS-01234", entryOf(index, "PlayStation/whatever name.chd").serial)
        assertEquals(listOf("Serial Game (USA)"), serialTitlesOf(index))
    }

    @Test
    fun `reads the serial of a chd without changing its crc`() {
        val bytes = resourceBytes("psx-cdlz.chd")
        val tree = FakeReadTree().apply { put("PlayStation/a.chd", bytes) }

        val entry = entryOf(scanDiscs(tree), "PlayStation/a.chd")

        assertEquals(CRC32().apply { update(bytes) }.value, entry.crc)
    }

    @Test
    fun `reads the serial of the first file of a cue found among the siblings whatever its case`() {
        val tree =
            FakeReadTree().apply {
                put(
                    "PlayStation/Game.cue",
                    "FILE \"GAME (Track 1).BIN\" BINARY\nFILE \"track2.bin\" BINARY\n".toByteArray(),
                )
                put("PlayStation/game (track 1).bin", psxBin)
                put("PlayStation/track2.bin", rawFrames(otherPsxVolume, 2))
            }

        val index = scanDiscs(tree)

        assertEquals("SLUS-01234", entryOf(index, "PlayStation/Game.cue").serial)
        assertEquals(
            cueCrcOf("FILE \"GAME (Track 1).BIN\" BINARY\nFILE \"track2.bin\" BINARY\n"),
            entryOf(index, "PlayStation/Game.cue").crc,
        )
        assertTrue("PlayStation/track2.bin" !in tree.opened)
    }

    private fun cueCrcOf(text: String) = CRC32().apply { update(text.toByteArray()) }.value

    @Test
    fun `reads the serial of a PSP iso`() {
        val umd = isoVolume(listOf("UMD_DATA.BIN;1" to "ULUS10041|0000|1.00|".toByteArray()))
        val tree = FakeReadTree().apply { put("PSP/game.iso", umd) }

        val index = scanDiscs(tree)

        assertEquals("ULUS-10041", entryOf(index, "PSP/game.iso").serial)
        assertEquals(listOf("Portable Game (USA)"), serialTitlesOf(index))
    }

    @Test
    fun `names an m3u set by the serial of its first disc without reading anything for the m3u`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/Saga.m3u", "Saga A.cue\nSaga B.cue\n".toByteArray())
                put("PlayStation/Saga A.cue", "FILE \"Saga A.bin\" BINARY\n".toByteArray())
                put("PlayStation/Saga B.cue", "FILE \"Saga B.bin\" BINARY\n".toByteArray())
                put("PlayStation/Saga A.bin", rawFrames(otherPsxVolume, 2))
                put("PlayStation/Saga B.bin", psxBin)
            }

        val index = scanDiscs(tree)

        assertEquals("", entryOf(index, "PlayStation/Saga.m3u").serial)
        assertEquals("SLES-00581", entryOf(index, "PlayStation/Saga A.cue").serial)
        assertEquals(listOf("Set Game (Europe)"), serialTitlesOf(index))
    }

    @Test
    fun `keeps the file name title for a serial the list does not know`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/Unlisted.cue", "FILE \"u.bin\" BINARY\n".toByteArray())
                put(
                    "PlayStation/u.bin",
                    rawFrames(
                        isoVolume(
                            listOf(
                                "SYSTEM.CNF;1" to "BOOT = cdrom:\\SCUS_941.63;1".toByteArray(),
                            ),
                        ),
                        2,
                    ),
                )
            }

        val index = scanDiscs(tree)

        assertEquals("SCUS-94163", entryOf(index, "PlayStation/Unlisted.cue").serial)
        assertEquals(listOf("Unlisted"), serialTitlesOf(index))
    }

    @Test
    fun `gives an empty serial to a disc whose header holds none`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", ByteArray(2048 * 20) { 7 })
                put("PlayStation/b.chd", ByteArray(200) { 7 })
            }

        val index = scanDiscs(tree)

        assertEquals("", entryOf(index, "PlayStation/a.cue").serial)
        assertEquals("", entryOf(index, "PlayStation/b.chd").serial)
    }

    @Test
    fun `gives an empty serial to a pbp, a cso and a zip without reading a header`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.pbp", ByteArray(100))
                put("PSP/b.cso", ByteArray(100))
                put("PlayStation/c.zip", zipOf("c.pbp" to ByteArray(100)))
            }

        val index = scanDiscs(tree)

        assertEquals("", entryOf(index, "PlayStation/a.pbp").serial)
        assertEquals("", entryOf(index, "PSP/b.cso").serial)
        assertEquals("", entryOf(index, "PlayStation/c.zip").serial)
    }

    @Test
    fun `tries again at the next scan a disc image that ends before the bytes the serial needs`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin.copyOf(10_000))
                put("PlayStation/b.chd", resourceBytes("psx-cdlz.chd").copyOf(5000))
                put("PSP/c.iso", isoVolume(listOf("UMD_DATA.BIN;1" to "ULUS10041|0000".toByteArray())).copyOf(20_000))
            }
        val first = scanDiscs(tree)
        tree.put("PlayStation/a.bin", psxBin)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(null, entryOf(first, "PlayStation/a.cue").serial)
        assertEquals(null, entryOf(first, "PlayStation/b.chd").serial)
        assertEquals(null, entryOf(first, "PSP/c.iso").serial)
        assertEquals("SLUS-01234", entryOf(second, "PlayStation/a.cue").serial)
        assertEquals(null, entryOf(second, "PlayStation/b.chd").serial)
        assertEquals(setOf("PlayStation/a.bin", "PlayStation/b.chd", "PSP/c.iso"), tree.opened.toSet())
    }

    @Test
    fun `takes the first file of a cue as the launch does, the first of two names that differ by case`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"A.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin)
                put("PlayStation/A.bin", rawFrames(otherPsxVolume, 2))
            }

        assertEquals("SLUS-01234", entryOf(scanDiscs(tree), "PlayStation/a.cue").serial)
    }

    @Test
    fun `does not strip a folder from the file a cue names, which the launch would not find either`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"disc/a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin)
            }

        assertEquals(null, entryOf(scanDiscs(tree), "PlayStation/a.cue").serial)
    }

    @Test
    fun `gives an empty serial, never read again, to a cue that lists no file`() {
        val tree = FakeReadTree().apply { put("PlayStation/a.cue", "REM nothing\n".toByteArray()) }
        val first = scanDiscs(tree)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertEquals("", entryOf(first, "PlayStation/a.cue").serial)
        assertEquals(emptyList<String>(), tree.opened)
        assertEquals("", entryOf(second, "PlayStation/a.cue").serial)
    }

    @Test
    fun `gives an empty serial to the one file a provider forbids and still scans the others`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin)
                put("PlayStation/b.chd", resourceBytes("psx-cdlz.chd"))
            }
        tree.forbidden += "PlayStation/a.bin"

        val index = scanDiscs(tree)

        assertEquals("", entryOf(index, "PlayStation/a.cue").serial)
        assertEquals("SLUS-01234", entryOf(index, "PlayStation/b.chd").serial)
    }

    @Test
    fun `gives no serial to a game of a system without serials`() {
        val index = scan(LibraryIndex(), "roms" to nominalTree())

        assertEquals(null, entryOf(index, "known.gba").serial)
    }

    @Test
    fun `does not read the serial of an unchanged file again`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin)
                put("PlayStation/b.chd", resourceBytes("psx-cdlz.chd"))
                put("PlayStation/c.cue", "FILE \"c.bin\" BINARY\n".toByteArray())
                put("PlayStation/c.bin", ByteArray(2048 * 20) { 7 })
            }
        val first = scanDiscs(tree)
        tree.opened.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(emptyList<String>(), tree.opened)
        assertEquals(first, second)
    }

    @Test
    fun `reads the serial again at the next scan when the bin has arrived after the cue`() {
        val tree = FakeReadTree().apply { put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray()) }
        val first = scanDiscs(tree)
        tree.put("PlayStation/a.bin", psxBin)
        tree.opened.clear()
        found.clear()

        val second = scan(first, "roms" to tree)

        assertEquals(null, entryOf(first, "PlayStation/a.cue").serial)
        assertEquals("SLUS-01234", entryOf(second, "PlayStation/a.cue").serial)
        assertEquals(setOf("PlayStation/a.bin"), tree.opened.toSet())
        assertEquals(entryOf(first, "PlayStation/a.cue").crc, entryOf(second, "PlayStation/a.cue").crc)
    }

    @Test
    fun `keeps the entry and its crc when the header cannot be read`() {
        val tree =
            FakeReadTree().apply {
                put("PlayStation/a.cue", "FILE \"a.bin\" BINARY\n".toByteArray())
                put("PlayStation/a.bin", psxBin)
            }
        tree.unreadable += "PlayStation/a.bin"

        val first = scanDiscs(tree)
        tree.unreadable.clear()
        tree.opened.clear()
        val second = scan(first, "roms" to tree)

        assertEquals(cueCrcOf("FILE \"a.bin\" BINARY\n"), entryOf(first, "PlayStation/a.cue").crc)
        assertEquals(null, entryOf(first, "PlayStation/a.cue").serial)
        assertEquals("SLUS-01234", entryOf(second, "PlayStation/a.cue").serial)
    }
}
