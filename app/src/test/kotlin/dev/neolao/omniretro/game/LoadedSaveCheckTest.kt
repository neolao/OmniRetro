package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadedSaveCheckTest {
    private fun bytes(
        size: Int,
        value: Int,
    ) = ByteArray(size) { value.toByte() }

    @Test
    fun `a save equal to the core memory is taken`() {
        assertTrue(isTaken(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `a smaller save that starts the core memory is taken`() {
        assertTrue(isTaken(byteArrayOf(1, 2), byteArrayOf(1, 2, 0, 0)))
    }

    @Test
    fun `a save larger than the core memory is not taken`() {
        assertFalse(isTaken(bytes(204800, 1), bytes(8192, 1)))
    }

    @Test
    fun `a save whose content differs from the core memory is not taken`() {
        assertFalse(isTaken(byteArrayOf(1, 2, 3), byteArrayOf(1, 9, 3)))
    }

    @Test
    fun `a core memory of zeros is wiped when the save had data`() {
        assertTrue(isWiped(byteArrayOf(1, 2, 3), bytes(4, 0x00)))
    }

    @Test
    fun `a core memory of 0xFF is wiped when the save had data`() {
        assertTrue(isWiped(byteArrayOf(1, 2, 3), bytes(4, 0xFF)))
    }

    @Test
    fun `a core memory of 0xFF is not wiped when the save was all 0xFF`() {
        assertFalse(isWiped(bytes(4, 0xFF), bytes(4, 0xFF)))
    }

    @Test
    fun `a core memory of zeros is wiped when the save was all 0xFF`() {
        assertTrue(isWiped(bytes(4, 0xFF), bytes(4, 0x00)))
    }

    @Test
    fun `a core memory that changed to other data is not wiped`() {
        assertFalse(isWiped(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 4, 0)))
    }

    @Test
    fun `a core memory with one non blank byte is not wiped`() {
        assertFalse(isWiped(byteArrayOf(1, 2, 3), byteArrayOf(0, 0, 0, 5)))
    }

    @Test
    fun `an empty core memory is not wiped`() {
        assertFalse(isWiped(byteArrayOf(1), ByteArray(0)))
    }
}
