package dev.neolao.omniretro.home

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class PickedDocumentTest {
    @Test
    fun `a document at the limit is read whole`() {
        val bytes = ByteArray(200_000) { (it % 251).toByte() }
        assertArrayEquals(bytes, readWithin(ByteArrayInputStream(bytes), 200_000))
    }

    @Test
    fun `a document one byte over the limit is refused`() {
        assertNull(readWithin(ByteArrayInputStream(ByteArray(200_001)), 200_000))
    }

    @Test
    fun `an empty document gives no bytes`() {
        assertArrayEquals(ByteArray(0), readWithin(ByteArrayInputStream(ByteArray(0)), 10))
    }

    @Test
    fun `a document that comes in small pieces is read whole`() {
        val slow =
            object : InputStream() {
                private val left = ArrayDeque(listOf<Byte>(1, 2, 3))

                override fun read(): Int = left.removeFirstOrNull()?.toInt() ?: -1

                override fun read(
                    into: ByteArray,
                    offset: Int,
                    length: Int,
                ): Int {
                    val next = read()
                    if (next < 0) {
                        return -1
                    }
                    into[offset] = next.toByte()
                    return 1
                }
            }
        assertArrayEquals(byteArrayOf(1, 2, 3), readWithin(slow, 3))
    }
}
