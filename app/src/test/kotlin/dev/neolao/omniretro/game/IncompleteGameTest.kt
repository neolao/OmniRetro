package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncompleteGameTest {
    private val missingRom = "[FBNeo] ROM at index 3 with name sfa.03 and CRC 0x12345678 is required"

    @Test
    fun `an arcade game with a load error is incomplete`() {
        assertTrue(isIncompleteGame("arcade", listOf(missingRom)))
    }

    @Test
    fun `an arcade game with several load errors is incomplete`() {
        val noArchive = "[FBNeo] None of those archives was found in your paths"
        assertTrue(isIncompleteGame("arcade", listOf(missingRom, noArchive)))
    }

    @Test
    fun `an arcade game without a load error is playable`() {
        assertFalse(isIncompleteGame("arcade", emptyList()))
    }

    @Test
    fun `a game of another system with a load error is playable`() {
        assertFalse(isIncompleteGame("nes", listOf(missingRom)))
    }
}
