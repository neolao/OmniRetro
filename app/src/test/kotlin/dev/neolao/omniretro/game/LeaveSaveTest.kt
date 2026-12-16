package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveSaveTest {
    @Test
    fun `the first claim of a leave saves and the second does not`() {
        val leave = LeaveSave()

        assertTrue(leave.claim())
        assertFalse(leave.claim())
    }

    @Test
    fun `a claim saves again once the game is shown again`() {
        val leave = LeaveSave()
        leave.claim()

        leave.shown()

        assertTrue(leave.claim())
        assertFalse(leave.claim())
    }

    @Test
    fun `showing the game without a leave keeps the next claim saving`() {
        val leave = LeaveSave()

        leave.shown()

        assertTrue(leave.claim())
    }
}
