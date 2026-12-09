package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A folder that lists its files but cannot read or create any. */
private class BrokenFolder(
    private val inner: Folder,
) : Folder by inner {
    override fun read(entry: dev.neolao.omniretro.folder.Entry): ByteArray =
        throw IOException("cannot read ${entry.name}")

    override fun create(name: String): dev.neolao.omniretro.folder.Entry = throw IOException("cannot create $name")
}

/** A folder whose files cannot be read; everything else works. */
private class UnreadableFiles(
    private val inner: Folder,
) : Folder by inner {
    override fun read(entry: Entry): ByteArray = throw IOException("cannot read ${entry.name}")
}

class DsvSaveTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val folderFile: File by lazy { tmp.newFolder("nds") }
    private val folder: Folder by lazy { FileFolder(folderFile) }

    /** A DeSmuME file as DeSmuME writes it: the raw save, its text, six little-endian words, its end mark. */
    private fun dsv(
        raw: ByteArray,
        size: Int = raw.size,
        padSize: Int = raw.size,
        text: String = "|<--Snip above here to create a raw sav by excluding this DeSmuME savedata footer:",
        endMark: String = "|-DESMUME SAVE-|",
    ): ByteArray {
        val words = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        for (word in intArrayOf(size, padSize, 0, 2, size, 0)) {
            words.putInt(word)
        }
        return raw + text.toByteArray() + words.array() + endMark.toByteArray()
    }

    private fun raw(size: Int): ByteArray = ByteArray(size) { (it * 7 + 3).toByte() }

    @Test
    fun `a DeSmuME file of 65658 bytes gives its first 65536 bytes`() {
        val raw = raw(65536)
        val file = dsv(raw)
        assertEquals(65658, file.size)

        val conversion = dsvToRaw(file)

        assertTrue(conversion is DsvConversion.Converted)
        assertArrayEquals(raw, (conversion as DsvConversion.Converted).raw)
    }

    @Test
    fun `a raw size matching only the padded size of the footer is accepted`() {
        val raw = raw(1024)

        val conversion = dsvToRaw(dsv(raw, size = 1000, padSize = 1024))

        assertTrue(conversion is DsvConversion.Converted)
        assertArrayEquals(raw, (conversion as DsvConversion.Converted).raw)
    }

    @Test
    fun `a raw size matching only the size of the footer is accepted`() {
        val raw = raw(1000)

        val conversion = dsvToRaw(dsv(raw, size = 1000, padSize = 1024))

        assertTrue(conversion is DsvConversion.Converted)
        assertArrayEquals(raw, (conversion as DsvConversion.Converted).raw)
    }

    @Test
    fun `a footer with another text before its end mark is not a DeSmuME footer`() {
        val text = "|<--Snip above here to create a raw sav by excluding this DeSmuME savedata footeR:"

        assertEquals(DsvConversion.NoFooter, dsvToRaw(dsv(raw(64), text = text)))
    }

    @Test
    fun `a footer with another end mark is not a DeSmuME footer`() {
        assertEquals(DsvConversion.NoFooter, dsvToRaw(dsv(raw(64), endMark = "|-DESMUME SAVE-!")))
    }

    @Test
    fun `a file without the DeSmuME end mark is not a DeSmuME save`() {
        assertEquals(DsvConversion.NoFooter, dsvToRaw(raw(65536)))
    }

    @Test
    fun `a file shorter than the footer is not a DeSmuME save`() {
        assertEquals(DsvConversion.NoFooter, dsvToRaw("|-DESMUME SAVE-|".toByteArray()))
    }

    @Test
    fun `a file whose raw part does not match its footer sizes is refused`() {
        val file = dsv(raw(512), size = 65536, padSize = 65536)

        assertEquals(DsvConversion.SizeMismatch, dsvToRaw(file))
    }

    @Test
    fun `no DeSmuME file means nothing to offer`() {
        assertEquals(DsvFind.None, findDsv(folder, "Valkyrie Profile"))
    }

    @Test
    fun `a valid DeSmuME file named after the game is offered with its raw save`() {
        val raw = raw(65536)
        File(folderFile, "Valkyrie Profile - Covenant (Europe).dsv").writeBytes(dsv(raw))

        val find = findDsv(folder, "Valkyrie Profile - Covenant (Europe)")

        assertTrue(find is DsvFind.Offer)
        assertArrayEquals(raw, (find as DsvFind.Offer).raw)
    }

    @Test
    fun `a DeSmuME file of another game is not offered`() {
        File(folderFile, "Other.dsv").writeBytes(dsv(raw(64)))

        assertEquals(DsvFind.None, findDsv(folder, "Valkyrie"))
    }

    @Test
    fun `an invalid DeSmuME file is reported by name`() {
        File(folderFile, "Game.dsv").writeBytes(raw(100))

        assertEquals(DsvFind.Rejected("Game.dsv"), findDsv(folder, "Game"))
    }

    @Test
    fun `an unreadable DeSmuME file is reported as unreadable`() {
        File(folderFile, "Game.dsv").writeBytes(dsv(raw(64)))

        assertTrue(findDsv(BrokenFolder(folder), "Game") is DsvFind.Unreadable)
    }

    @Test
    fun `converting writes the save and leaves the DeSmuME file untouched`() {
        val raw = raw(65536)
        val original = dsv(raw)
        File(folderFile, "Game.dsv").writeBytes(original)

        val result = convertDsv(folder, "Game", raw)

        assertEquals(DsvWrite.Written, result)
        assertArrayEquals(raw, File(folderFile, "Game.srm").readBytes())
        assertArrayEquals(original, File(folderFile, "Game.dsv").readBytes())
    }

    @Test
    fun `converting never replaces a save that appeared meanwhile`() {
        File(folderFile, "Game.srm").writeBytes(byteArrayOf(1, 2, 3))

        val result = convertDsv(folder, "Game", raw(64))

        assertEquals(DsvWrite.Kept, result)
        assertArrayEquals(byteArrayOf(1, 2, 3), File(folderFile, "Game.srm").readBytes())
    }

    @Test
    fun `an existing save that cannot be read is neither replaced nor taken as missing`() {
        File(folderFile, "Game.srm").writeBytes(byteArrayOf(1, 2, 3))

        val result = convertDsv(UnreadableFiles(folder), "Game", raw(64))

        assertTrue(result is DsvWrite.Failed)
        assertArrayEquals(byteArrayOf(1, 2, 3), File(folderFile, "Game.srm").readBytes())
    }

    @Test
    fun `a failed conversion reports the failure and leaves no save`() {
        val result = convertDsv(BrokenFolder(folder), "Game", raw(64))

        assertTrue(result is DsvWrite.Failed)
        assertFalse(File(folderFile, "Game.srm").exists())
    }
}
