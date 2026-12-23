package dev.neolao.omniretro.rom

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.EOFException
import java.nio.ByteBuffer
import java.util.zip.CRC32

class DiscImageTest {
    private val volume = isoVolume(listOf("SYSTEM.CNF;1" to "BOOT = cdrom:\\SLUS_012.34;1".toByteArray()))

    private fun imageOf(
        name: String,
        bytes: ByteArray,
    ): DiscImage? = openDiscImage(name, CountingFile(bytes).open)

    private fun sector(n: Int) = volume.copyOfRange(n * 2048, n * 2048 + 2048)

    @Test
    fun `reads a mode 1 raw track at 16 bytes into each frame`() {
        val image = imageOf("game.bin", rawFrames(volume, 1))

        assertArrayEquals(sector(16), image?.userData(16))
        assertArrayEquals(sector(20), image?.userData(20))
    }

    @Test
    fun `reads a mode 2 raw track at 24 bytes into each frame`() {
        val image = imageOf("game.BIN", rawFrames(volume, 2))

        assertArrayEquals(sector(16), image?.userData(16))
        assertArrayEquals(sector(20), image?.userData(20))
    }

    @Test
    fun `reads a cooked iso of 2048-byte sectors`() {
        val image = imageOf("game.iso", volume)

        assertArrayEquals(sector(16), image?.userData(16))
        assertArrayEquals(sector(20), image?.userData(20))
    }

    @Test
    fun `fails with end of file for a sector the file does not reach, as the file may still be copied`() {
        val iso = imageOf("game.iso", volume)
        val bin = imageOf("game.bin", rawFrames(volume, 1))

        assertThrows(EOFException::class.java) { iso?.userData(40) }
        assertThrows(EOFException::class.java) { bin?.userData(40) }
    }

    @Test
    fun `gives null for a negative sector`() {
        assertNull(imageOf("game.iso", volume)?.userData(-1))
    }

    @Test
    fun `refuses a raw frame of an unknown mode`() {
        assertNull(imageOf("game.bin", rawFrames(volume, 5)))
    }

    @Test
    fun `fails with end of file for a file shorter than a frame header`() {
        assertThrows(EOFException::class.java) { imageOf("game.bin", ByteArray(10)) }
    }

    @Test
    fun `reads a sector far into a big raw image with only that sector read`() {
        val file = CountingFile(ByteArray(40_000_000))

        val image = openDiscImage("big.bin", file.open)
        val data = image?.userData(10_000)

        assertNotNull(data)
        assertEquals(2048, data?.size)
        assertEquals(16L + 2048L, file.bytesRead)
    }

    private fun crcOf(bytes: ByteArray?) = bytes?.let { CRC32().apply { update(it) }.value }

    // The CRC32 values come from python zlib.crc32 over the sectors the script make_discs.py built.
    private val psxCrcs =
        mapOf(
            0 to 0x71E10755L,
            20 to 0xCBC994FAL,
            24 to 0xF99D3B97L,
            40 to 0xF1E8BA9EL,
            55 to 0x3B32D2D9L,
            95 to 0x931C3A8CL,
        )

    private fun chd(name: String) = openDiscImage(name, CountingFile(resourceBytes(name)).open)

    private fun assertPsxSectors(name: String) {
        val image = chd(name)
        assertNotNull(name, image)
        for ((sector, crc) in psxCrcs) {
            assertEquals("$name sector $sector", crc, crcOf(image?.userData(sector)))
        }
    }

    @Test
    fun `reads a cdlz CHD with a compressed map`() = assertPsxSectors("psx-cdlz.chd")

    @Test
    fun `reads a cdzl CHD`() = assertPsxSectors("psx-cdzl.chd")

    @Test
    fun `reads a CHD of hunks of two frames`() = assertPsxSectors("psx-hunk-2-frames.chd")

    @Test
    fun `reads a CHD of hunks of 27 frames that count their size on three bytes`() =
        assertPsxSectors("psx-hunk-27-frames.chd")

    @Test
    fun `reads an uncompressed CHD with an uncompressed map`() {
        val image = chd("psx-none.chd")

        assertEquals(0x71E10755L, crcOf(image?.userData(0)))
        assertEquals(0x137964D1L, crcOf(image?.userData(20)))
        assertEquals(0x3B32D2D9L, crcOf(image?.userData(24)))
    }

    @Test
    fun `reads a hunk stored without compression in a compressed map`() {
        val image = chd("psx-stored-hunk.chd")

        assertEquals(0xCC17FE45L, crcOf(image?.userData(0)))
        assertEquals(0xF1E8BA9EL, crcOf(image?.userData(9)))
    }

    @Test
    fun `reads hunks that refer to an identical hunk stored once`() {
        val image = chd("psp.chd")

        for (sector in 32..51) {
            assertEquals("sector $sector", 0xF1E8BA9EL, crcOf(image?.userData(sector)))
        }
        assertEquals(0xF1E8BA9EL, crcOf(chd("segacd-2048.chd")?.userData(40)))
    }

    @Test
    fun `reads the same sector twice from a CHD`() {
        val image = chd("psx-cdlz.chd")

        assertEquals(crcOf(image?.userData(55)), crcOf(image?.userData(55)))
    }

    @Test
    fun `reads the 2048-byte data of a CHD made from an iso track`() {
        assertEquals(0x8AA66191L, crcOf(chd("psp.chd")?.userData(55)))
    }

    @Test
    fun `reads a Mega CD mode 1 CHD and a cooked one`() {
        assertEquals(0xEF90A012L, crcOf(chd("segacd-mode1.chd")?.userData(0)))
        assertEquals(0xEF90A012L, crcOf(chd("segacd-2048.chd")?.userData(0)))
        assertEquals(0xF1E8BA9EL, crcOf(chd("segacd-mode1.chd")?.userData(40)))
    }

    @Test
    fun `gives null for a sector past the end of a CHD`() {
        assertNull(chd("psx-cdlz.chd")?.userData(96 + 8))
        assertNull(chd("psx-cdlz.chd")?.userData(-1))
    }

    @Test
    fun `reads only the header, the map and the hunks it needs from a CHD`() {
        val bytes = resourceBytes("psx-cdlz.chd")
        val file = CountingFile(bytes)

        openDiscImage("psx-cdlz.chd", file.open)?.userData(55)

        assert(file.bytesRead < bytes.size / 2) { "read ${file.bytesRead} of ${bytes.size}" }
    }

    @Test
    fun `keeps reading a CHD whose stream skips less than asked`() {
        val file = CountingFile(resourceBytes("psx-cdzl.chd"), skipLimit = 7)

        assertEquals(0x3B32D2D9L, crcOf(openDiscImage("psx-cdzl.chd", file.open)?.userData(55)))
    }

    private fun corrupted(
        name: String,
        change: (ByteArray) -> Unit,
    ): DiscImage? {
        val bytes = resourceBytes(name)
        change(bytes)
        return openDiscImage(name, CountingFile(bytes).open)
    }

    @Test
    fun `refuses a CHD with a bad magic`() {
        assertNull(corrupted("psx-cdlz.chd") { it[0] = 'X'.code.toByte() })
    }

    @Test
    fun `refuses a CHD of another version`() {
        assertNull(corrupted("psx-cdlz.chd") { it[15] = 4 })
    }

    @Test
    fun `fails with end of file for a CHD cut inside its header`() {
        val cut = CountingFile(resourceBytes("psx-cdlz.chd").copyOf(80))

        assertThrows(EOFException::class.java) { openDiscImage("a.chd", cut.open) }
    }

    @Test
    fun `fails with end of file for a CHD cut before its map`() {
        val cut = CountingFile(resourceBytes("psx-cdlz.chd").copyOf(5000))

        assertThrows(EOFException::class.java) { openDiscImage("a.chd", cut.open)?.userData(55) }
    }

    @Test
    fun `fails with end of file for a CHD whose hunk is cut`() {
        val bytes = resourceBytes("psx-none.chd")
        val cut = CountingFile(bytes.copyOf(bytes.size - 3000))

        assertThrows(EOFException::class.java) { openDiscImage("a.chd", cut.open)?.userData(24) }
    }

    @Test
    fun `refuses a CHD with a hunk size that is not whole frames`() {
        assertNull(corrupted("psx-cdlz.chd") { it[59] = 0x7F })
    }

    @Test
    fun `refuses a CHD with a huge hunk size`() {
        assertNull(corrupted("psx-cdlz.chd") { it[56] = 0x7F })
    }

    @Test
    fun `fails with end of file for a CHD with a map offset beyond the file`() {
        assertThrows(EOFException::class.java) { corrupted("psx-cdlz.chd") { it[42] = 0x7F } }
    }

    @Test
    fun `refuses a CHD with a negative map offset`() {
        assertNull(corrupted("psx-cdlz.chd") { it[40] = -1 })
    }

    @Test
    fun `refuses a CHD with a logical size that needs a huge map`() {
        assertNull(corrupted("psx-none.chd") { it[34] = 0x7F })
    }

    @Test
    fun `refuses a CHD whose unit is not a CD frame`() {
        assertNull(corrupted("psx-cdlz.chd") { it[61] = 1 })
    }

    @Test
    fun `refuses a CHD without track metadata`() {
        assertNull(corrupted("psx-cdlz.chd") { "CHXX".toByteArray().copyInto(it, 124) })
    }

    @Test
    fun `refuses a CHD whose first track is audio`() {
        val bytes = resourceBytes("psx-cdlz.chd")
        val text = "TYPE:MODE2_RAW".toByteArray()
        val start = (0 until bytes.size - text.size).first { bytes.copyOfRange(it, it + text.size).contentEquals(text) }
        "TYPE:AUDIO    ".toByteArray().copyInto(bytes, start)

        assertNull(openDiscImage("a.chd", CountingFile(bytes).open))
    }

    @Test
    fun `refuses to read a hunk made with a codec it does not support`() {
        assertNull(chd("psx-cdfl.chd")?.userData(24))
    }

    @Test
    fun `gives no sector from a CHD whose compressed map size is out of bounds`() {
        val bytes = resourceBytes("psx-cdlz.chd")
        val mapOffset =
            ((bytes[44].toInt() and 0xFF) shl 24) or ((bytes[45].toInt() and 0xFF) shl 16) or
                ((bytes[46].toInt() and 0xFF) shl 8) or (bytes[47].toInt() and 0xFF)
        bytes[mapOffset] = 0x7F

        assertNull(openDiscImage("a.chd", CountingFile(bytes).open)?.userData(55))
    }

    @Test(timeout = 30_000)
    fun `never fails on CHD data corrupted anywhere and gives null for the hunks it spoiled`() {
        val original = resourceBytes("psx-cdlz.chd")
        var step = 0
        while (step < original.size) {
            val bytes = original.copyOf()
            bytes[step] = (bytes[step] + 41).toByte()
            try {
                val image = openDiscImage("a.chd", CountingFile(bytes).open)
                for (sector in 0 until 96 step 7) {
                    val data = image?.userData(sector)
                    assert(data == null || data.size == 2048)
                }
            } catch (e: EOFException) {
                // A spoiled offset can point past the end: the file may be unfinished.
            }
            step += 13
        }
    }

    @Test
    fun `gives null for a hunk whose compressed data was changed`() {
        val bytes = resourceBytes("psx-cdlz.chd")
        // The hunk data starts after the header (124 bytes) and the metadata (16 + 89 bytes).
        for (position in 260 until 320) {
            bytes[position] = (bytes[position] + 99).toByte()
        }

        assertNull(openDiscImage("a.chd", CountingFile(bytes).open)?.userData(0))
    }

    private fun withLogicalSize(size: Long): ByteArray {
        val bytes = resourceBytes("psx-cdlz.chd")
        ByteBuffer.wrap(bytes).putLong(32, size)
        return bytes
    }

    @Test
    fun `refuses a CHD whose logical size would overflow the hunk count`() {
        for (size in listOf(Long.MAX_VALUE, Long.MAX_VALUE - 1000, Long.MIN_VALUE, -1L, 0L)) {
            assertNull("$size", openDiscImage("a.chd", CountingFile(withLogicalSize(size)).open))
        }
    }

    @Test
    fun `refuses a CHD whose logical size needs one hunk more than the limit`() {
        val hunkBytes = 2448L * 8
        val limit = (1L shl 20) * hunkBytes

        assertNull(openDiscImage("a.chd", CountingFile(withLogicalSize(limit + 1)).open))
        assertNull(openDiscImage("a.chd", CountingFile(withLogicalSize(limit + hunkBytes)).open))
    }

    private class BitWriter {
        private val bits = StringBuilder()

        fun put(
            value: Int,
            count: Int,
        ) {
            for (i in count - 1 downTo 0) {
                bits.append(((value shr i) and 1).toString())
            }
        }

        fun bytes(): ByteArray {
            val padded = bits.toString().padEnd((bits.length + 7) / 8 * 8, '0')
            return ByteArray(padded.length / 8) { padded.substring(it * 8, it * 8 + 8).toInt(2).toByte() }
        }
    }

    /**
     * A CHD of five one-frame hunks of a MODE1 track whose compressed map says: hunk 0 refers to hunk 50, hunk 1 to
     * hunk 2 which refers to hunk 1, hunk 3 to a parent, and hunk 4 is stored as is, its first sector filled with 9.
     */
    private fun chdWithBrokenReferences(): ByteArray {
        val hunkBytes = 2448
        val text = "TRACK:1 TYPE:MODE1 SUBTYPE:NONE FRAMES:5 PREGAP:0 PGTYPE:MODE1 PGSUB:NONE POSTGAP:0\u0000"
        val metadata = ByteBuffer.allocate(16 + text.length)
        metadata
            .put("CHT2".toByteArray())
            .putInt(text.length)
            .putLong(0)
            .put(text.toByteArray())
        val dataOffset = 124 + metadata.capacity()
        val map = BitWriter()
        repeat(16) { map.put(4, 4) }
        for (type in listOf(5, 5, 5, 6, 4)) {
            map.put(type, 4)
        }
        map.put(50, 8)
        map.put(2, 8)
        map.put(1, 8)
        map.put(0, 8)
        map.put(0, 16)
        val mapBytes = map.bytes()
        val mapHeader = ByteBuffer.allocate(16)
        mapHeader.putInt(mapBytes.size).putShort(0).putInt(dataOffset)
        mapHeader.position(12)
        mapHeader.put(8).put(8).put(8)
        val header = ByteBuffer.allocate(124)
        header
            .put("MComprHD".toByteArray())
            .putInt(124)
            .putInt(5)
            .put("cdlz".toByteArray())
        header.position(32)
        header.putLong(5L * hunkBytes).putLong((dataOffset + hunkBytes).toLong()).putLong(124)
        header.putInt(hunkBytes).putInt(hunkBytes)
        val hunk = ByteArray(hunkBytes)
        hunk.fill(9, 0, 2048)
        return header.array() + metadata.array() + hunk + mapHeader.array() + mapBytes
    }

    @Test
    fun `gives no sector for hunks that refer outside the file, to a reference or to a parent`() {
        val image = openDiscImage("a.chd", CountingFile(chdWithBrokenReferences()).open)

        assertNotNull(image)
        for (sector in 0..3) {
            assertNull("sector $sector", image?.userData(sector))
        }
        assertArrayEquals(ByteArray(2048) { 9 }, image?.userData(4))
    }
}
