package dev.neolao.omniretro.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewindBufferTest {
    private fun bytes(value: Int) = byteArrayOf(value.toByte())

    @Test
    fun `pops the newest snapshot first`() {
        val buffer = RewindBuffer(3)
        buffer.push(bytes(1))
        buffer.push(bytes(2))
        assertArrayEquals(bytes(2), buffer.popNewest())
        assertArrayEquals(bytes(1), buffer.popNewest())
        assertEquals(0, buffer.size)
    }

    @Test
    fun `evicts the oldest snapshot when full`() {
        val buffer = RewindBuffer(2)
        buffer.push(bytes(1))
        buffer.push(bytes(2))
        buffer.push(bytes(3))
        assertEquals(2, buffer.size)
        assertArrayEquals(bytes(3), buffer.popNewest())
        assertArrayEquals(bytes(2), buffer.popNewest())
        assertNull(buffer.popNewest())
    }

    @Test
    fun `keeps its order after wrapping and popping`() {
        val buffer = RewindBuffer(3)
        for (value in 1..5) {
            buffer.push(bytes(value))
        }
        assertArrayEquals(bytes(5), buffer.popNewest())
        buffer.push(bytes(6))
        assertArrayEquals(bytes(6), buffer.popNewest())
        assertArrayEquals(bytes(4), buffer.popNewest())
        assertArrayEquals(bytes(3), buffer.popNewest())
        assertNull(buffer.popNewest())
    }

    @Test
    fun `peeks the newest without removing it`() {
        val buffer = RewindBuffer(2)
        assertNull(buffer.peekNewest())
        buffer.push(bytes(7))
        assertArrayEquals(bytes(7), buffer.peekNewest())
        assertEquals(1, buffer.size)
    }

    @Test
    fun `clear empties it and it can be filled again`() {
        val buffer = RewindBuffer(2)
        buffer.push(bytes(1))
        buffer.clear()
        assertEquals(0, buffer.size)
        assertNull(buffer.popNewest())
        buffer.push(bytes(2))
        assertArrayEquals(bytes(2), buffer.popNewest())
    }

    @Test
    fun `a zero capacity buffer keeps nothing`() {
        val buffer = RewindBuffer(0)
        buffer.push(bytes(1))
        assertEquals(0, buffer.size)
        assertNull(buffer.popNewest())
    }

    @Test
    fun `drops the oldest snapshots once bigger ones no longer fit in 64 MB together`() {
        val buffer = RewindBuffer(100)
        buffer.push(bytes(1))
        buffer.push(bytes(2))
        val big = ByteArray(20 * 1024 * 1024)
        repeat(3) { buffer.push(big) }
        assertEquals(5, buffer.size)
        buffer.push(big)
        assertEquals(3, buffer.size)
    }

    @Test
    fun `snapshots of exactly 64 MB together are all kept and one more byte drops the oldest`() {
        val buffer = RewindBuffer(100)
        val half = ByteArray(32 * 1024 * 1024)
        repeat(2) { buffer.push(half) }
        assertEquals(2, buffer.size)
        buffer.push(bytes(1))
        assertEquals(2, buffer.size)
        assertArrayEquals(bytes(1), buffer.popNewest())
    }

    @Test
    fun `room given back by popped snapshots is used again`() {
        val buffer = RewindBuffer(100)
        val big = ByteArray(20 * 1024 * 1024)
        repeat(3) { buffer.push(big) }
        buffer.popNewest()
        buffer.push(bytes(1))
        buffer.push(big)
        assertEquals(4, buffer.size)
        buffer.clear()
        repeat(3) { buffer.push(big) }
        assertEquals(3, buffer.size)
    }

    @Test
    fun `a snapshot bigger than 64 MB is not kept and leaves no older one`() {
        val buffer = RewindBuffer(3)
        buffer.push(bytes(1))
        buffer.push(ByteArray(64 * 1024 * 1024 + 1))
        assertEquals(0, buffer.size)
    }

    @Test
    fun `capacity is ten snapshots per second of window`() {
        assertEquals(100, rewindCapacity(10, 400 * 1024))
    }

    @Test
    fun `capacity is cut to fit in 64 MB`() {
        assertEquals(16, rewindCapacity(20, 4 * 1024 * 1024))
    }

    @Test
    fun `capacity is zero for a snapshot that does not fit or an unknown size`() {
        assertEquals(0, rewindCapacity(10, 65 * 1024 * 1024))
        assertEquals(0, rewindCapacity(10, 0))
    }

    @Test
    fun `memory estimate rounds up to whole megabytes`() {
        assertEquals(40, rewindMemoryMb(10, 400 * 1024))
        assertEquals(64, rewindMemoryMb(20, 4 * 1024 * 1024))
        assertEquals(0, rewindMemoryMb(10, 0))
    }

    @Test
    fun `each known system has the snapshot estimate of its core`() {
        assertEquals(
            mapOf(
                "gba" to 400 * 1024,
                "nes" to 14 * 1024,
                "snes" to 805 * 1024,
                "gb" to 35 * 1024,
                "gbc" to 83 * 1024,
                "md" to 1012 * 1024,
                "sms" to 1012 * 1024,
                "gg" to 1012 * 1024,
                "atari2600" to 3 * 1024,
                "atari7800" to 49 * 1024,
                "lynx" to 132 * 1024,
                "pce" to 79 * 1024,
                "ngp" to 31 * 1024,
                "ngc" to 31 * 1024,
                "ws" to 85 * 1024,
                "wsc" to 85 * 1024,
                "segacd" to 1012 * 1024,
                "psx" to 4352 * 1024,
                "pcecd" to 406 * 1024,
                "arcade" to 36 * 1024,
            ),
            REWIND_SNAPSHOT_BYTES,
        )
    }

    @Test
    fun `the largest estimate is the playstation one`() {
        assertEquals(RewindEstimate("psx", 4352 * 1024), largestRewindEstimate())
    }

    @Test
    fun `the nintendo ds, the nintendo 64 and the psp do not rewind while the other systems do`() {
        assertEquals(false, rewinds("nds"))
        assertEquals(false, rewinds("n64"))
        assertEquals(false, rewinds("psp"))
        for (system in listOf(
            "gba",
            "nes",
            "snes",
            "gb",
            "gbc",
            "md",
            "sms",
            "gg",
            "atari2600",
            "atari7800",
            "lynx",
            "pce",
            "ngp",
            "ngc",
            "ws",
            "wsc",
            "psx",
            "segacd",
            "pcecd",
        )) {
            assertEquals(system, true, rewinds(system))
        }
    }

    @Test
    fun `a system that does not rewind has no snapshot estimate`() {
        assertEquals(null, REWIND_SNAPSHOT_BYTES["nds"])
        assertEquals(null, REWIND_SNAPSHOT_BYTES["n64"])
        assertEquals(null, REWIND_SNAPSHOT_BYTES["psp"])
    }
}
