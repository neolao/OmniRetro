package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Test

class SaveRejectionReasonTest {
    @Test
    fun `a save the game erased is wiped whatever the sizes`() {
        val rejected = GameState.SaveRejected(wiped = true, fileSize = 64, coreSize = 32)
        assertEquals(SaveRejectionReason.WIPED, rejected.reason())
    }

    @Test
    fun `a file larger than the core memory is too large`() {
        val rejected = GameState.SaveRejected(wiped = false, fileSize = 65536, coreSize = 32768)
        assertEquals(SaveRejectionReason.TOO_LARGE, rejected.reason())
    }

    @Test
    fun `a file of the core memory size changed by the core is changed`() {
        val rejected = GameState.SaveRejected(wiped = false, fileSize = 8192, coreSize = 8192)
        assertEquals(SaveRejectionReason.CHANGED, rejected.reason())
    }

    @Test
    fun `a file smaller than the core memory changed by the core is changed`() {
        val rejected = GameState.SaveRejected(wiped = false, fileSize = 4096, coreSize = 8192)
        assertEquals(SaveRejectionReason.CHANGED, rejected.reason())
    }
}
