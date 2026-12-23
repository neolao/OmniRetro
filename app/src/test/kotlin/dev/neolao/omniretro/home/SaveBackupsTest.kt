package dev.neolao.omniretro.home

import org.junit.Assert.assertEquals
import org.junit.Test

class SaveBackupsTest {
    @Test
    fun `a backup listed again is the same row, so a retried restore finds the one to mark busy`() {
        val before = BackupRow("game.20261222-210543.srm", "Dec 22, 2026", 8192)
        val listedAgain = BackupRow("game.20261222-210543.srm", "Dec 22, 2026", 8192)
        assertEquals(before, listedAgain)
    }
}
