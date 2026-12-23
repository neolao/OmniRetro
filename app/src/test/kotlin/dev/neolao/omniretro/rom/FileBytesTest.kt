package dev.neolao.omniretro.rom

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream

class FileBytesTest {
    private val bytes = ByteArray(5000) { (it % 251).toByte() }

    @Test
    fun `reads the bytes at an offset`() {
        val read = readAt(CountingFile(bytes).open, 1000, 4)

        assertArrayEquals(ByteArray(4) { ((1000 + it) % 251).toByte() }, read)
    }

    @Test
    fun `reads from the start`() {
        assertArrayEquals(byteArrayOf(0, 1, 2), readAt(CountingFile(bytes).open, 0, 3))
    }

    @Test
    fun `fails with end of file when the file ends before the last byte asked`() {
        assertThrows(EOFException::class.java) { readAt(CountingFile(bytes).open, 4998, 3) }
    }

    @Test
    fun `fails with end of file for an offset past the end`() {
        assertThrows(EOFException::class.java) { readAt(CountingFile(bytes).open, 9000, 1) }
    }

    @Test
    fun `gives null for a negative offset or length`() {
        assertNull(readAt(CountingFile(bytes).open, -1, 1))
        assertNull(readAt(CountingFile(bytes).open, 0, -1))
    }

    @Test
    fun `gives null for an offset a stream that cannot skip would make it read more than 4 MiB to reach`() {
        val big = ByteArray(6 * 1024 * 1024)
        val open: OpenFile = {
            object : InputStream() {
                private val inner = ByteArrayInputStream(big)

                override fun read(): Int = inner.read()

                override fun read(
                    buffer: ByteArray,
                    offset: Int,
                    length: Int,
                ): Int = inner.read(buffer, offset, length)

                override fun skip(count: Long): Long = 0
            }
        }

        assertNull(readAt(open, 5L * 1024 * 1024, 1))
    }

    @Test
    fun `keeps skipping when one skip call skips less than asked`() {
        val file = CountingFile(bytes, skipLimit = 100)

        assertArrayEquals(byteArrayOf((3000 % 251).toByte()), readAt(file.open, 3000, 1))
    }

    @Test
    fun `reads and drops bytes when the stream skips nothing`() {
        val open: OpenFile = {
            object : InputStream() {
                private val inner = ByteArrayInputStream(bytes)

                override fun read(): Int = inner.read()

                override fun skip(count: Long): Long = 0
            }
        }

        assertArrayEquals(byteArrayOf((2500 % 251).toByte()), readAt(open, 2500, 1))
    }

    @Test
    fun `reads only the bytes asked from a large file`() {
        val file = CountingFile(ByteArray(3_000_000))

        readAt(file.open, 2_000_000, 16)

        assertEquals(16L, file.bytesRead)
    }

    @Test
    fun `gives null instead of reading without end for a stream that cannot skip a long way`() {
        val open: OpenFile = {
            object : InputStream() {
                override fun read(): Int = 0

                override fun skip(count: Long): Long = 0
            }
        }

        assertNull(readAt(open, Long.MAX_VALUE / 2, 1))
    }

    @Test
    fun `lets an IO error through`() {
        val open: OpenFile = {
            object : InputStream() {
                override fun read(): Int = throw IOException("provider failed")
            }
        }

        var caught: IOException? = null
        try {
            readAt(open, 0, 1)
        } catch (e: IOException) {
            caught = e
        }

        assertTrue(caught != null)
    }
}
