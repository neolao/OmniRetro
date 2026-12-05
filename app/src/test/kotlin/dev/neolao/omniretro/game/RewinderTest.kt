package dev.neolao.omniretro.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewinderTest {
    private fun bytes(value: Int) = byteArrayOf(value.toByte())

    private fun filled(vararg values: Int): Rewinder {
        val rewinder = Rewinder(10)
        for (value in values) {
            rewinder.push(bytes(value), rewinder.epoch())
        }
        return rewinder
    }

    @Test
    fun `does not start when nothing was captured`() {
        val rewinder = Rewinder(10)
        assertFalse(rewinder.start())
        assertFalse(rewinder.rewinding)
        assertNull(rewinder.tick())
    }

    @Test
    fun `pops the newest snapshot on each tick while rewinding`() {
        val rewinder = filled(1, 2, 3)
        assertTrue(rewinder.start())
        assertArrayEquals(bytes(3), rewinder.tick())
        assertArrayEquals(bytes(2), rewinder.tick())
    }

    @Test
    fun `shows the oldest snapshot once then holds it`() {
        val rewinder = filled(1, 2)
        rewinder.start()
        rewinder.tick()
        assertArrayEquals(bytes(1), rewinder.tick())
        assertNull(rewinder.tick())
        assertNull(rewinder.tick())
        assertTrue(rewinder.rewinding)
    }

    @Test
    fun `ticks do nothing when idle`() {
        val rewinder = filled(1, 2)
        assertNull(rewinder.tick())
        rewinder.start()
        rewinder.stop()
        assertFalse(rewinder.rewinding)
        assertNull(rewinder.tick())
    }

    @Test
    fun `keeps the older snapshots after a release and rewinds again from them`() {
        val rewinder = filled(1, 2, 3)
        rewinder.start()
        rewinder.tick()
        rewinder.stop()
        rewinder.push(bytes(4), rewinder.epoch())
        rewinder.start()
        assertArrayEquals(bytes(4), rewinder.tick())
        assertArrayEquals(bytes(2), rewinder.tick())
    }

    @Test
    fun `clear drops every snapshot`() {
        val rewinder = filled(1, 2)
        rewinder.clear()
        assertFalse(rewinder.start())
    }

    @Test
    fun `ignores a snapshot taken before a clear`() {
        val rewinder = Rewinder(10)
        val before = rewinder.epoch()
        rewinder.clear()
        rewinder.push(bytes(1), before)
        assertFalse(rewinder.start())
    }

    @Test
    fun `is sized from the first snapshot`() {
        val rewinder = Rewinder(20)
        rewinder.push(ByteArray(4 * 1024 * 1024), rewinder.epoch())
        for (i in 1..30) {
            rewinder.push(ByteArray(4 * 1024 * 1024), rewinder.epoch())
        }
        rewinder.start()
        var shown = 0
        while (rewinder.tick() != null) {
            shown++
        }
        assertEquals(16, shown)
    }

    @Test
    fun `stops wanting captures when a snapshot cannot fit`() {
        val rewinder = Rewinder(10)
        assertTrue(rewinder.capturing())
        rewinder.push(ByteArray(65 * 1024 * 1024), rewinder.epoch())
        assertFalse(rewinder.capturing())
    }

    @Test
    fun `paces a capture every 6 frames`() {
        val pacer = CapturePacer()
        val captures = (1..12).map { pacer.onFrame(1) }
        assertEquals(listOf(5, 11), captures.withIndex().filter { it.value }.map { it.index })
    }

    @Test
    fun `counts emulated frames when the frame speed is above one`() {
        val pacer = CapturePacer()
        assertFalse(pacer.onFrame(4))
        assertTrue(pacer.onFrame(4))
        assertTrue(pacer.onFrame(4))
        assertFalse(pacer.onFrame(4))
    }

    @Test
    fun `drops a snapshot whose capture began before the rewind`() {
        val rewinder = filled(1, 2, 3)
        val before = rewinder.epoch()
        rewinder.start()
        rewinder.push(bytes(9), before)
        assertArrayEquals(bytes(3), rewinder.tick())
        assertArrayEquals(bytes(2), rewinder.tick())
    }

    @Test
    fun `drops a snapshot pushed while rewinding even with the current epoch`() {
        val rewinder = filled(1, 2, 3)
        rewinder.start()
        rewinder.push(bytes(9), rewinder.epoch())
        assertArrayEquals(bytes(3), rewinder.tick())
        assertArrayEquals(bytes(2), rewinder.tick())
    }
}
