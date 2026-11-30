package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderOverlapTest {
    private val existing = listOf("primary:roms")

    @Test
    fun `detects the same folder`() {
        assertEquals(FolderOverlap.Same, overlapOf(existing, "primary:roms"))
    }

    @Test
    fun `detects a folder inside an existing one`() {
        assertEquals(FolderOverlap.Inside, overlapOf(existing, "primary:roms/gba"))
    }

    @Test
    fun `detects a folder containing an existing one`() {
        assertEquals(FolderOverlap.Contains, overlapOf(listOf("primary:roms/gba"), "primary:roms"))
        assertEquals(FolderOverlap.Contains, overlapOf(listOf("primary:roms"), "primary:"))
    }

    @Test
    fun `a sibling sharing a name prefix does not overlap`() {
        assertEquals(FolderOverlap.None, overlapOf(existing, "primary:roms2"))
        assertEquals(FolderOverlap.None, overlapOf(listOf("primary:roms2"), "primary:roms"))
    }

    @Test
    fun `a folder of another volume does not overlap`() {
        assertEquals(FolderOverlap.None, overlapOf(existing, "1A2B-3C4D:roms"))
        assertEquals(FolderOverlap.None, overlapOf(emptyList(), "primary:roms"))
    }
}
