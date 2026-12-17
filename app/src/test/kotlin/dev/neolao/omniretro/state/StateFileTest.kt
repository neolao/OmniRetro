package dev.neolao.omniretro.state

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class StateFileTest {
    private val start = ByteArray(32) { 1 }
    private val write = ByteArray(32) { 2 }
    private val file =
        StateFile(
            coreId = "mgba",
            takenAt = 1_700_000_000_123L,
            srmAtStart = start,
            srmAtWrite = write,
            png = byteArrayOf(9, 8, 7),
            state = byteArrayOf(5, 6, 7, 8),
        )

    private fun invalid(bytes: ByteArray) = decodeStateFile(bytes) is StateDecode.Invalid

    /** A container built by hand, independently of the encoder, then closed with its footer. */
    private fun withFooter(body: ByteArray): ByteArray = body + MessageDigest.getInstance("SHA-256").digest(body)

    @Test
    fun `encodes the pinned layout`() {
        val minimal = StateFile("c", 1L, null, null, ByteArray(0), byteArrayOf(0x7F))
        val body =
            "OMNISTATE".toByteArray() +
                byteArrayOf(0, 2) + // version
                byteArrayOf(0, 1, 'c'.code.toByte()) + // core id
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 1) + // takenAt
                byteArrayOf(0, 0) + // no hashes
                byteArrayOf(0, 0, 0, 0) + // png length
                byteArrayOf(0, 0, 0, 1, 0x7F) + // state
                byteArrayOf(0, 0) // no disc
        assertArrayEquals(withFooter(body), encodeStateFile(minimal))
    }

    @Test
    fun `encodes the disc in the drive as its index plus one`() {
        val second = StateFile("c", 1L, null, null, ByteArray(0), byteArrayOf(0x7F), disc = 1)
        val body = encodeStateFile(second).let { it.copyOf(it.size - 32) }
        assertArrayEquals(byteArrayOf(0, 2), body.copyOfRange(body.size - 2, body.size))
    }

    @Test
    fun `round trips the disc, the first one included, and no disc`() {
        for (disc in listOf(null, 0, 1, 3)) {
            val withDisc = StateFile("c", 1L, null, null, ByteArray(0), byteArrayOf(1), disc)
            val decoded = (decodeStateFile(encodeStateFile(withDisc)) as StateDecode.Valid).file
            assertEquals(disc, decoded.disc)
        }
    }

    @Test
    fun `reads a file written before the disc field existed as holding no disc`() {
        val body =
            "OMNISTATE".toByteArray() +
                byteArrayOf(0, 1) + // version 1
                byteArrayOf(0, 1, 'c'.code.toByte()) +
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 1) +
                byteArrayOf(0, 0) +
                byteArrayOf(0, 0, 0, 0) +
                byteArrayOf(0, 0, 0, 1, 0x7F)

        val decoded = (decodeStateFile(withFooter(body)) as StateDecode.Valid).file

        assertNull(decoded.disc)
        assertArrayEquals(byteArrayOf(0x7F), decoded.state)
    }

    @Test
    fun `round trips every field`() {
        val decoded = (decodeStateFile(encodeStateFile(file)) as StateDecode.Valid).file
        assertEquals("mgba", decoded.coreId)
        assertEquals(1_700_000_000_123L, decoded.takenAt)
        assertArrayEquals(start, decoded.srmAtStart)
        assertArrayEquals(write, decoded.srmAtWrite)
        assertArrayEquals(byteArrayOf(9, 8, 7), decoded.png)
        assertArrayEquals(byteArrayOf(5, 6, 7, 8), decoded.state)
    }

    @Test
    fun `round trips absent hashes, an empty picture and a non-ascii core id`() {
        val bare = StateFile("côre", 0L, null, null, ByteArray(0), byteArrayOf(1))
        val decoded = (decodeStateFile(encodeStateFile(bare)) as StateDecode.Valid).file
        assertEquals("côre", decoded.coreId)
        assertNull(decoded.srmAtStart)
        assertNull(decoded.srmAtWrite)
        assertEquals(0, decoded.png.size)
    }

    @Test
    fun `rejects an empty file`() {
        assertTrue(invalid(ByteArray(0)))
    }

    @Test
    fun `rejects a file cut at any length`() {
        val bytes = encodeStateFile(file)
        for (length in 0 until bytes.size) {
            assertTrue("length $length", invalid(bytes.copyOf(length)))
        }
    }

    @Test
    fun `rejects a flipped byte at any position`() {
        val bytes = encodeStateFile(file)
        for (index in bytes.indices) {
            val flipped = bytes.copyOf()
            flipped[index] = (flipped[index].toInt() xor 0x01).toByte()
            assertTrue("index $index", invalid(flipped))
        }
    }

    @Test
    fun `summarizes core, time and picture of a whole container`() {
        val summary = (decodeStateSummary(encodeStateFile(file)) as StateSummaryDecode.Valid).summary
        assertEquals("mgba", summary.coreId)
        assertEquals(1_700_000_000_123L, summary.takenAt)
        assertArrayEquals(byteArrayOf(9, 8, 7), summary.png)
    }

    @Test
    fun `rejects for a summary what a decode rejects`() {
        val bytes = encodeStateFile(file)
        for (index in bytes.indices) {
            val flipped = bytes.copyOf()
            flipped[index] = (flipped[index].toInt() xor 0x01).toByte()
            assertTrue("index $index", decodeStateSummary(flipped) is StateSummaryDecode.Invalid)
        }
        assertTrue(decodeStateSummary(bytes.copyOf(bytes.size - 1)) is StateSummaryDecode.Invalid)
        assertTrue(decodeStateSummary(ByteArray(0)) is StateSummaryDecode.Invalid)
    }

    @Test
    fun `rejects a wrong magic even with a valid footer`() {
        val body = encodeStateFile(file).copyOf(encodeStateFile(file).size - 32)
        body[0] = 'X'.code.toByte()
        assertTrue(invalid(withFooter(body)))
    }

    @Test
    fun `rejects an unknown version even with a valid footer`() {
        val body = encodeStateFile(file).copyOf(encodeStateFile(file).size - 32)
        body[10] = 3
        assertTrue(invalid(withFooter(body)))
    }

    @Test
    fun `rejects a length larger than the file even with a valid footer`() {
        val body = encodeStateFile(file).copyOf(encodeStateFile(file).size - 32)
        // png length field: 9 magic + 2 version + 2 + 4 core + 8 time + 1 + 32 + 1 + 32 = 91
        body[91] = 0x7F
        assertTrue(invalid(withFooter(body)))
    }

    @Test
    fun `rejects a negative length even with a valid footer`() {
        val body = encodeStateFile(file).copyOf(encodeStateFile(file).size - 32)
        body[91] = 0xFF.toByte()
        assertTrue(invalid(withFooter(body)))
    }

    @Test
    fun `rejects bytes left after the state even with a valid footer`() {
        val body = encodeStateFile(file).copyOf(encodeStateFile(file).size - 32)
        assertTrue(invalid(withFooter(body + byteArrayOf(0))))
    }

    @Test
    fun `hashes save RAM with SHA-256`() {
        // SHA-256 of the three bytes "abc"
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(expected, saveRamHash("abc".toByteArray()).joinToString("") { "%02x".format(it) })
    }

    private val stateSize = 8_000_000

    /** Bytes the current thread allocates in [action]; the JVM management API is not in the Android stubs, so by reflection. */
    private fun allocatedBy(action: () -> Unit): Long {
        val factory = Class.forName("java.lang.management.ManagementFactory")
        val threads = factory.getMethod("getThreadMXBean").invoke(null)
        val allocated =
            Class
                .forName(
                    "com.sun.management.ThreadMXBean",
                ).getMethod("getThreadAllocatedBytes", Long::class.java)
        val id = Thread.currentThread().id
        val before = allocated.invoke(threads, id) as Long
        action()
        return (allocated.invoke(threads, id) as Long) - before
    }

    @Test
    fun `round-trips a state of several megabytes`() {
        val big = StateFile("ppsspp", 5L, null, write, byteArrayOf(1, 2), ByteArray(stateSize) { (it * 31).toByte() })
        val decoded = decodeStateFile(encodeStateFile(big)) as StateDecode.Valid
        assertArrayEquals(big.state, decoded.file.state)
        assertArrayEquals(big.png, decoded.file.png)
        assertArrayEquals(write, decoded.file.srmAtWrite)
    }

    @Test
    fun `encodes a large state with one copy of it`() {
        val big = StateFile("ppsspp", 5L, null, null, ByteArray(0), ByteArray(stateSize))
        assertTrue(allocatedBy { encodeStateFile(big) } < stateSize * 1.2)
    }

    @Test
    fun `decodes a large state with one copy of it`() {
        val bytes = encodeStateFile(StateFile("ppsspp", 5L, null, null, ByteArray(0), ByteArray(stateSize)))
        assertTrue(allocatedBy { decodeStateFile(bytes) } < stateSize * 1.2)
    }
}
