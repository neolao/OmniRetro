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
        assertTrue(coreKeptSave(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `a smaller save that starts the core memory is taken`() {
        assertTrue(coreKeptSave(byteArrayOf(1, 2), byteArrayOf(1, 2, 0, 0)))
    }

    @Test
    fun `a save larger than the core memory is not taken`() {
        assertFalse(coreKeptSave(bytes(204800, 1), bytes(8192, 1)))
    }

    @Test
    fun `a save whose content differs from the core memory is not taken`() {
        assertFalse(coreKeptSave(byteArrayOf(1, 2, 3), byteArrayOf(1, 9, 3)))
    }

    @Test
    fun `a core memory of zeros is erased when the save had data`() {
        assertTrue(gameErased(byteArrayOf(1, 2, 3), bytes(4, 0x00)))
    }

    @Test
    fun `a core memory of 0xFF is erased when the save had data`() {
        assertTrue(gameErased(byteArrayOf(1, 2, 3), bytes(4, 0xFF)))
    }

    @Test
    fun `a core memory of 0xFF is not erased when the save was all 0xFF`() {
        assertFalse(gameErased(bytes(4, 0xFF), bytes(4, 0xFF)))
    }

    @Test
    fun `a core memory of zeros is not erased when the save was all 0xFF`() {
        assertFalse(gameErased(bytes(4, 0xFF), bytes(4, 0x00)))
    }

    @Test
    fun `a blank 0xFF save formatted by the game is not erased`() {
        val core = pattern(8192)
        assertFalse(gameErased(bytes(8192, 0xFF), core))
    }

    @Test
    fun `a blank zero save formatted by the game is not erased`() {
        assertFalse(gameErased(bytes(8192, 0x00), pattern(8192)))
    }

    @Test
    fun `a core memory that changed to other data is not erased`() {
        assertFalse(gameErased(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 4, 0)))
    }

    @Test
    fun `a core memory with one non blank byte is not erased`() {
        assertFalse(gameErased(byteArrayOf(1, 2, 3, 4), byteArrayOf(1, 2, 0, 5)))
    }

    @Test
    fun `an empty core memory is not erased`() {
        assertFalse(gameErased(byteArrayOf(1), ByteArray(0)))
    }

    private fun pattern(size: Int) = ByteArray(size) { (it * 7 + 3).toByte() }

    private fun withChanged(
        save: ByteArray,
        count: Int,
    ) = save.copyOf().also { copy -> for (i in 0 until count) copy[i] = (copy[i] + 1).toByte() }

    @Test
    fun `a core memory reformatted on more than half of the bytes is erased`() {
        val loaded = pattern(8192)
        assertTrue(gameErased(loaded, withChanged(loaded, 5301)))
    }

    @Test
    fun `a core memory changed on exactly half of the bytes is not erased`() {
        val loaded = pattern(8192)
        assertFalse(gameErased(loaded, withChanged(loaded, 4096)))
    }

    @Test
    fun `a core memory changed on a few bytes like a boot counter is not erased`() {
        val loaded = pattern(8192)
        assertFalse(gameErased(loaded, withChanged(loaded, 16)))
    }

    @Test
    fun `a core memory shorter than the save counts the missing bytes as changed`() {
        assertTrue(gameErased(pattern(8), pattern(8).copyOf(3)))
    }

    @Test
    fun `a core memory longer than the save is compared on the save bytes only`() {
        assertFalse(gameErased(pattern(8), pattern(8).copyOf(64)))
    }
}
