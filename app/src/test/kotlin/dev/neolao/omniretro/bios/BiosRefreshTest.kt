package dev.neolao.omniretro.bios

import dev.neolao.omniretro.library.FakeReadTree
import dev.neolao.omniretro.library.FolderIndex
import dev.neolao.omniretro.library.LibraryEntry
import dev.neolao.omniretro.library.LibraryIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class BiosRefreshTest {
    @get:Rule
    val temp = TemporaryFolder()

    // CRC32 values computed independently with python zlib.crc32.
    private val good = "good bios".toByteArray()
    private val goodCrc = 0x05DA8C59L
    private val other = "other bios".toByteArray()
    private val entry = BiosEntry("gba", "test_bios.bin", 9, goodCrc, required = false)
    private val catalog = listOf(entry)

    private val system: File by lazy { temp.newFolder("system") }
    private val biosTree = FakeReadTree()
    private val romTree = FakeReadTree()
    private val romEntry = LibraryEntry(9, 1, goodCrc, null, "x.bin")
    private val inRomFolder = BiosSource.RomFolder("roms", "dumps/x.bin")

    private fun index(
        reachable: Boolean = true,
        withBios: Boolean = true,
    ): LibraryIndex {
        val entries = if (withBios) mapOf("dumps/x.bin" to romEntry) else emptyMap()
        return LibraryIndex(mapOf("roms" to FolderIndex(reachable, entries)))
    }

    private fun refresh(
        index: LibraryIndex,
        pass: BiosFolderPass? = null,
        previous: Map<BiosEntry, BiosStatus> = emptyMap(),
    ) = refreshBios(
        catalog,
        index,
        pass,
        previous,
        system,
        biosOpener(biosTree) { if (it == "roms") romTree else null },
    )

    private fun copy() = File(system, entry.fileName)

    @Test
    fun `a good bios in the bios folder is found and copied to the system directory`() {
        biosTree.put("sub/my.bin", good)

        val outcome = refresh(index(withBios = false), scanBiosFolder(biosTree, catalog))

        assertEquals(mapOf(entry to BiosStatus.Found(BiosSource.BiosFolder("sub/my.bin"))), outcome.statuses)
        assertEquals(emptySet<BiosEntry>(), outcome.copyFailed)
        assertTrue(good.contentEquals(copy().readBytes()))
        assertEquals(listOf(entry.fileName), system.list()!!.toList())
    }

    @Test
    fun `a bios of a rom folder is copied by its path`() {
        romTree.put("dumps/x.bin", good)

        val outcome = refresh(index())

        assertEquals(mapOf(entry to BiosStatus.Found(inRomFolder)), outcome.statuses)
        assertTrue(good.contentEquals(copy().readBytes()))
    }

    @Test
    fun `an unreachable bios folder keeps the previous status and the copy`() {
        copy().writeBytes(good)
        val previous = mapOf(entry to BiosStatus.Found(BiosSource.BiosFolder("old")) as BiosStatus)

        val outcome = refresh(index(withBios = false), BiosFolderPass.Unreachable, previous)

        assertEquals(previous, outcome.statuses)
        assertTrue(good.contentEquals(copy().readBytes()))
    }

    @Test
    fun `an unreachable bios folder keeps found a good copy after a cold start`() {
        copy().writeBytes(good)

        val outcome = refresh(index(withBios = false), BiosFolderPass.Unreachable)

        assertEquals(mapOf(entry to BiosStatus.Found(BiosSource.BiosFolder(null))), outcome.statuses)
        assertTrue(good.contentEquals(copy().readBytes()))
    }

    @Test
    fun `an unreachable bios folder does not keep found a copy of another content`() {
        copy().writeBytes(other)

        val outcome = refresh(index(withBios = false), BiosFolderPass.Unreachable)

        assertEquals(mapOf(entry to BiosStatus.Missing), outcome.statuses)
        assertTrue(other.contentEquals(copy().readBytes()))
    }

    @Test
    fun `no bios folder does not keep found a copy`() {
        copy().writeBytes(good)

        val outcome = refresh(index(withBios = false), pass = null)

        assertEquals(mapOf(entry to BiosStatus.Missing), outcome.statuses)
    }

    @Test
    fun `an unreachable bios folder does not hide a bios of a rom folder`() {
        romTree.put("dumps/x.bin", good)
        val previous = mapOf(entry to BiosStatus.Found(BiosSource.BiosFolder("old")) as BiosStatus)

        val outcome = refresh(index(), BiosFolderPass.Unreachable, previous)

        assertEquals(mapOf(entry to BiosStatus.Found(inRomFolder)), outcome.statuses)
    }

    @Test
    fun `removing the bios folder leaves a bios of a rom folder found there`() {
        romTree.put("dumps/x.bin", good)
        val previous = mapOf(entry to BiosStatus.Found(BiosSource.BiosFolder("old")) as BiosStatus)

        val outcome = refresh(index(), pass = null, previous = previous)

        assertEquals(mapOf(entry to BiosStatus.Found(inRomFolder)), outcome.statuses)
        assertTrue(good.contentEquals(copy().readBytes()))
    }

    @Test
    fun `a failed copy is reported and the entry stays found`() {
        copy().writeBytes(other)
        romTree.unreadable += "dumps/x.bin"
        romTree.put("dumps/x.bin", good)

        val outcome = refresh(index())

        assertEquals(mapOf(entry to BiosStatus.Found(inRomFolder)), outcome.statuses)
        assertEquals(setOf(entry), outcome.copyFailed)
        assertTrue(other.contentEquals(copy().readBytes()))
    }

    @Test
    fun `an unreachable rom folder with no entry deletes nothing`() {
        copy().writeBytes(good)

        val outcome = refresh(index(reachable = false, withBios = false))

        assertEquals(mapOf(entry to BiosStatus.Missing), outcome.statuses)
        assertTrue(good.contentEquals(copy().readBytes()))
    }

    @Test
    fun `an unreachable rom folder keeps its bios found`() {
        romTree.put("dumps/x.bin", good)

        val outcome = refresh(index(reachable = false))

        assertEquals(mapOf(entry to BiosStatus.Found(inRomFolder)), outcome.statuses)
    }

    @Test
    fun `a bios found nowhere deletes its stale copy when every source was read`() {
        copy().writeBytes(good)
        val pass = scanBiosFolder(biosTree, catalog)

        val outcome = refresh(index(withBios = false), pass)

        assertEquals(mapOf(entry to BiosStatus.Missing), outcome.statuses)
        assertFalse(copy().exists())
    }

    @Test
    fun `a wrong version under the expected name is reported and its copy deleted`() {
        copy().writeBytes(good)
        biosTree.put(entry.fileName, other.copyOf(9))

        val outcome = refresh(index(withBios = false), scanBiosFolder(biosTree, catalog))

        assertEquals(mapOf(entry to BiosStatus.WrongVersion), outcome.statuses)
        assertFalse(copy().exists())
    }

    @Test
    fun `the opener reads a rom folder file through its path segments`() {
        romTree.put("dumps/x.bin", good)

        val bytes = biosOpener(null) { romTree }(inRomFolder).use { it.readBytes() }

        assertTrue(good.contentEquals(bytes))
    }

    @Test
    fun `the opener fails with an io error when the tree is gone or the file is not there`() {
        val gone = biosOpener(null) { null }
        val missing = biosOpener(null) { romTree }
        for (open in listOf({ gone(inRomFolder) }, { missing(inRomFolder) }, { gone(BiosSource.BiosFolder("a")) })) {
            try {
                open()
                fail("expected an IOException")
            } catch (e: IOException) {
                continue
            }
        }
    }

    @Test
    fun `the index for the bios keeps the current folders and counts an unscanned one as unreachable`() {
        val stored =
            LibraryIndex(
                mapOf(
                    "roms" to FolderIndex(true, mapOf("dumps/x.bin" to romEntry)),
                    "removed" to FolderIndex(true, mapOf("y.bin" to romEntry)),
                ),
            )

        val result = indexForBios(stored, setOf("roms", "new"))

        assertEquals(
            mapOf(
                "roms" to FolderIndex(true, mapOf("dumps/x.bin" to romEntry)),
                "new" to FolderIndex(false, emptyMap()),
            ),
            result.folders,
        )
    }
}
