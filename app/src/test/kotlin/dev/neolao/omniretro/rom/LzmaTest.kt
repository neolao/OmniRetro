package dev.neolao.omniretro.rom

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LzmaTest {
    // Made with python lzma.compress(FORMAT_RAW, FILTER_LZMA1 lc=3 lp=0 pb=2); the stream ends with an end marker.
    private val stream =
        hex(
            "00341949ee8de9560ae7799113d5e402e085b0fcc76535999172c77d56d0c7d679995129101b2fe978f29f506ca67215" +
                "f18b9b96b1682db780eb506f469214fffff40e4000",
        )
    private val text =
        (
            "hello hello hello hello, LZMA! ".repeat(3) + (32 until 72).map { it.toChar() }.joinToString("") +
                "hello hello"
        ).toByteArray()

    @Test
    fun `decodes a raw LZMA stream`() {
        assertArrayEquals(text, lzmaDecode(stream, 0, stream.size, text.size))
    }

    @Test
    fun `decodes a stream inside a larger buffer`() {
        val buffer = byteArrayOf(9, 9, 9) + stream + byteArrayOf(8, 8)

        assertArrayEquals(text, lzmaDecode(buffer, 3, 3 + stream.size, text.size))
    }

    @Test
    fun `gives the first bytes when less output is asked`() {
        assertArrayEquals(text.copyOf(20), lzmaDecode(stream, 0, stream.size, 20))
    }

    @Test
    fun `gives null for a stream cut short`() {
        assertNull(lzmaDecode(stream, 0, 30, text.size))
    }

    @Test
    fun `gives null when the stream holds less output than asked`() {
        assertNull(lzmaDecode(stream, 0, stream.size, text.size + 500))
    }

    @Test(timeout = 5000)
    fun `gives null or a full-size output and never fails on corrupt data`() {
        for (position in stream.indices) {
            val corrupt = stream.copyOf()
            corrupt[position] = (corrupt[position] + 77).toByte()
            val decoded = lzmaDecode(corrupt, 0, corrupt.size, text.size)
            if (decoded != null) {
                assertEquals(text.size, decoded.size)
            }
        }
    }

    @Test
    fun `gives null for a match that reaches before the start`() {
        // A first byte of 0 then random-looking bytes: the first symbol being a match is corrupt.
        val garbage = ByteArray(64) { 0xFF.toByte() }
        garbage[0] = 0

        assertNull(lzmaDecode(garbage, 0, garbage.size, 1000))
    }

    @Test
    fun `gives null for an empty input`() {
        assertNull(lzmaDecode(ByteArray(0), 0, 0, 10))
    }
}
