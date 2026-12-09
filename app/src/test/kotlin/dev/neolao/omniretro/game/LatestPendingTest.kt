package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LatestPendingTest {
    @Test
    fun `a request while idle starts a run that takes it`() {
        val pending = LatestPending<Int>()

        assertTrue(pending.offer(16))
        assertEquals(16, pending.take())
        assertNull(pending.take())
    }

    @Test
    fun `requests during a run are not started and only the last one is taken`() {
        val pending = LatestPending<Int>()
        pending.offer(16)
        pending.take()

        assertFalse(pending.offer(17))
        assertFalse(pending.offer(18))

        assertEquals(18, pending.take())
        assertNull(pending.take())
    }

    @Test
    fun `a request after the run ended starts a new one`() {
        val pending = LatestPending<Int>()
        pending.offer(16)
        pending.take()
        pending.take()

        assertTrue(pending.offer(20))
    }

    @Test
    fun `a stopped run drops its request and the next one starts`() {
        val pending = LatestPending<Int>()
        pending.offer(16)
        pending.stop()

        assertNull(pending.take())
        assertTrue(pending.offer(17))
    }
}
