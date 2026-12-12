package dev.neolao.omniretro.rom

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class ContentCrcTest {
    // 1024 bytes of i % 251; the CRC32 values below were computed with python zlib.crc32.
    private val payload = ByteArray(1024) { (it % 251).toByte() }
    private val payloadCrc = 0x7BE4DFD0L

    private val header7800 = byteArrayOf(1) + "ATARI7800".toByteArray() + ByteArray(118)
    private val headerLynx = "LYNX".toByteArray() + ByteArray(60)

    private fun crc(
        system: String?,
        bytes: ByteArray,
    ): Long = contentCrc(ByteArrayInputStream(bytes), system)

    @Test
    fun `a 7800 file with the ATARI7800 header gets the CRC of the bytes after its 128 bytes`() {
        assertEquals(payloadCrc, crc("atari7800", header7800 + payload))
    }

    @Test
    fun `a 7800 file without the header keeps the CRC of the whole file`() {
        assertEquals(payloadCrc, crc("atari7800", payload))
    }

    @Test
    fun `a 7800 file with the signature at offset 0 instead of 1 is not stripped`() {
        val notHeader = "ATARI7800".toByteArray() + ByteArray(119)
        assertEquals(0x26234504L, crc("atari7800", notHeader + payload))
    }

    @Test
    fun `a Lynx file starting with LYNX gets the CRC of the bytes after its 64 bytes`() {
        assertEquals(payloadCrc, crc("lynx", headerLynx + payload))
    }

    @Test
    fun `a Lynx file not starting with LYNX keeps the CRC of the whole file`() {
        val notHeader = "LYNZ".toByteArray() + ByteArray(60)
        assertEquals(0xE81E75F0L, crc("lynx", notHeader + payload))
    }

    @Test
    fun `a PC Engine file with a 512 byte header gets the CRC of the bytes after it`() {
        val body = ByteArray(8192) { (it % 251).toByte() }
        assertEquals(0xFE7C712FL, crc("pce", ByteArray(512) + body))
    }

    @Test
    fun `a PC Engine file of whole 8192 byte blocks keeps the CRC of the whole file`() {
        val body = ByteArray(8192) { (it % 251).toByte() }
        assertEquals(0xFE7C712FL, crc("pce", body))
    }

    @Test
    fun `a PC Engine file shorter than its header keeps the CRC of the whole file`() {
        assertEquals(0L, crc("pce", ByteArray(0)))
        assertEquals(0x9988C6CAL, crc("pce", ByteArray(100)))
    }

    @Test
    fun `a header is only left out for the system that has it`() {
        assertEquals(0x2DEB8C76L, crc("atari2600", header7800 + payload))
        assertEquals(0x048ED6EBL, crc("nes", headerLynx + payload))
    }

    private fun chunked(
        bytes: ByteArray,
        chunk: Int,
    ): InputStream =
        object : InputStream() {
            private val source = ByteArrayInputStream(bytes)

            override fun read(): Int = source.read()

            override fun read(
                b: ByteArray,
                off: Int,
                len: Int,
            ): Int = source.read(b, off, minOf(len, chunk))
        }

    @Test
    fun `a file read in pieces of 1 or 3 bytes gets the same CRC as read whole`() {
        for (chunk in listOf(1, 3)) {
            assertEquals(payloadCrc, contentCrc(chunked(header7800 + payload, chunk), "atari7800"))
            assertEquals(payloadCrc, contentCrc(chunked(headerLynx + payload, chunk), "lynx"))
            assertEquals(payloadCrc, contentCrc(chunked(ByteArray(512) + payload, chunk), "snes"))
        }
    }

    @Test
    fun `a file cut inside its signature keeps the CRC of the whole file`() {
        assertEquals(0x7CDC273CL, crc("lynx", "LYN".toByteArray()))
        assertEquals(0x591952B8L, crc("atari7800", byteArrayOf(1, 'A'.code.toByte())))
    }

    @Test
    fun `a file with its signature but shorter than the header gets the CRC of no bytes`() {
        assertEquals(0L, crc("lynx", "LYNX".toByteArray()))
        assertEquals(0L, crc("atari7800", header7800.copyOf(100)))
    }

    @Test
    fun `only the systems with a header may have one`() {
        for (system in listOf("snes", "atari7800", "lynx", "pce")) {
            assertEquals(system, true, mayHaveHeader(system))
        }
        for (system in listOf("nes", "atari2600", "md", "gba", "nds", "ngp", "ngc", "ws", "wsc")) {
            assertEquals(system, false, mayHaveHeader(system))
        }
    }

    @Test
    fun `a Lynx file with no bytes gets the CRC of no bytes`() {
        assertEquals(0L, crc("lynx", ByteArray(0)))
    }
}
