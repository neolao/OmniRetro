package dev.neolao.omniretro.rom

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException

class Iso9660Test {
    private fun imageOf(volume: ByteArray): DiscImage = checkNotNull(openDiscImage("v.iso", CountingFile(volume).open))

    @Test
    fun `lists the root directory without the version of each name`() {
        val volume = isoVolume(listOf("ABC.TXT;1" to byteArrayOf(1), "NOVERSION" to byteArrayOf(2)))

        val entries = isoRootEntries(imageOf(volume))

        assertEquals(listOf("ABC.TXT", "NOVERSION"), entries?.map { it.name })
        assertEquals(listOf(20, 21), entries?.map { it.sector })
        assertEquals(listOf(1L, 1L), entries?.map { it.size })
    }

    @Test
    fun `lists a root directory that runs over two sectors`() {
        val volume = isoVolume(listOf("LAST.TXT;1" to byteArrayOf(1)), fillerEntries = 80, sectors = 60)

        val entries = isoRootEntries(imageOf(volume))

        assertEquals(81, entries?.size)
        assertEquals("LAST.TXT", entries?.last()?.name)
    }

    @Test
    fun `reads the content of a file over several sectors`() {
        val content = ByteArray(5000) { (it % 200).toByte() }
        val volume = isoVolume(listOf("BIG.BIN;1" to content))
        val image = imageOf(volume)
        val entry = isoRootEntries(image)!!.single()

        assertArrayEquals(content, readIsoFile(image, entry, 100_000))
    }

    @Test
    fun `reads no more than the bytes asked`() {
        val volume = isoVolume(listOf("BIG.BIN;1" to ByteArray(5000) { 7 }))
        val image = imageOf(volume)

        assertEquals(100, readIsoFile(image, isoRootEntries(image)!!.single(), 100)?.size)
    }

    @Test
    fun `tells a folder from a file`() {
        val volume = isoVolume(emptyList())
        directoryFolderRecord(volume)
        val entries = isoRootEntries(imageOf(volume))

        assertTrue(entries!!.single().isFolder)
    }

    private fun directoryFolderRecord(volume: ByteArray) {
        val position = 18 * 2048
        val name = "DIR".toByteArray()
        volume[position] = (33 + name.size + 1).toByte()
        volume[position + 25] = 2
        volume[position + 32] = name.size.toByte()
        name.copyInto(volume, position + 33)
    }

    @Test
    fun `gives null without a volume descriptor`() {
        val volume = isoVolume(listOf("A;1" to byteArrayOf(1)))
        volume[16 * 2048 + 1] = 'X'.code.toByte()

        assertNull(isoRootEntries(imageOf(volume)))
    }

    @Test
    fun `fails with end of file when the image ends before sector 16`() {
        assertThrows(EOFException::class.java) { isoRootEntries(imageOf(ByteArray(2048 * 5))) }
    }

    @Test
    fun `gives null for a root directory whose size is out of bounds`() {
        val volume = isoVolume(listOf("A;1" to byteArrayOf(1)))
        volume[16 * 2048 + 156 + 13] = 0x7F

        assertNull(isoRootEntries(imageOf(volume)))
    }

    @Test
    fun `fails with end of file for a root directory beyond the image`() {
        val volume = isoVolume(listOf("A;1" to byteArrayOf(1)))
        volume[16 * 2048 + 156 + 4] = 0x7F

        assertThrows(EOFException::class.java) { isoRootEntries(imageOf(volume)) }
    }

    @Test(timeout = 5000)
    fun `stops at a record that is too short for its name instead of looping`() {
        val volume = isoVolume(listOf("A;1" to byteArrayOf(1)))
        volume[18 * 2048] = 5

        val entries = isoRootEntries(imageOf(volume))

        assertTrue(entries.isNullOrEmpty())
    }

    @Test
    fun `fails with end of file for a file beyond the image`() {
        val volume = isoVolume(listOf("A;1" to byteArrayOf(1)))
        val image = imageOf(volume)

        assertThrows(EOFException::class.java) { readIsoFile(image, IsoEntry("B", 9000, 10, false), 100) }
    }

    @Test
    fun `gives an empty file as no bytes`() {
        val volume = isoVolume(listOf("EMPTY;1" to ByteArray(0)))
        val image = imageOf(volume)

        assertEquals(0, readIsoFile(image, isoRootEntries(image)!!.single(), 100)?.size)
        assertNotNull(isoRootEntries(image))
        assertFalse(isoRootEntries(image)!!.single().isFolder)
    }
}
