package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveWriteTest {
    @Test
    fun `reads a missing or unknown write choice as leaving the screen`() {
        assertEquals(SaveWrite.LEAVING, saveWriteOf(null))
        assertEquals(SaveWrite.LEAVING, saveWriteOf("hourly"))
    }

    @Test
    fun `reads back each stored write choice`() {
        for (choice in SaveWrite.entries) {
            assertEquals(choice, saveWriteOf(choice.id))
        }
    }

    @Test
    fun `reads a missing or unknown interval as five minutes`() {
        assertEquals(SaveInterval.M5, saveIntervalOf(null))
        assertEquals(SaveInterval.M5, saveIntervalOf("7"))
    }

    @Test
    fun `reads back each stored interval`() {
        for (interval in SaveInterval.entries) {
            assertEquals(interval, saveIntervalOf(interval.id))
        }
    }

    @Test
    fun `offers one, five and ten minutes`() {
        assertEquals(listOf(1, 5, 10), SaveInterval.entries.map { it.minutes })
    }

    @Test
    fun `leaving the screen writes on leave and finish but not on a tick`() {
        assertTrue(writesOn(SaveWrite.LEAVING, SaveEvent.LEAVE))
        assertTrue(writesOn(SaveWrite.LEAVING, SaveEvent.FINISH))
        assertFalse(writesOn(SaveWrite.LEAVING, SaveEvent.TICK))
    }

    @Test
    fun `closing only writes on finish alone`() {
        assertFalse(writesOn(SaveWrite.CLOSING, SaveEvent.LEAVE))
        assertTrue(writesOn(SaveWrite.CLOSING, SaveEvent.FINISH))
        assertFalse(writesOn(SaveWrite.CLOSING, SaveEvent.TICK))
    }

    @Test
    fun `periodic writes on every event`() {
        assertTrue(writesOn(SaveWrite.PERIODIC, SaveEvent.LEAVE))
        assertTrue(writesOn(SaveWrite.PERIODIC, SaveEvent.FINISH))
        assertTrue(writesOn(SaveWrite.PERIODIC, SaveEvent.TICK))
    }

    @Test
    fun `ticks every chosen interval only when periodic`() {
        assertEquals(60_000L, tickMillis(SaveWrite.PERIODIC, SaveInterval.M1))
        assertEquals(300_000L, tickMillis(SaveWrite.PERIODIC, SaveInterval.M5))
        assertEquals(600_000L, tickMillis(SaveWrite.PERIODIC, SaveInterval.M10))
        assertNull(tickMillis(SaveWrite.LEAVING, SaveInterval.M5))
        assertNull(tickMillis(SaveWrite.CLOSING, SaveInterval.M5))
    }
}
