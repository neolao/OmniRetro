package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentIdNameTest {
    @Test
    fun `the name of a document id is its last path segment`() {
        assertEquals("Mega Drive", lastSegmentOf("primary:Roms/Mega Drive"))
    }

    @Test
    fun `the name of a root document id is the part after the colon`() {
        assertEquals("Roms", lastSegmentOf("primary:Roms"))
    }

    @Test
    fun `an id without separator is its own name`() {
        assertEquals("abcd", lastSegmentOf("abcd"))
    }
}
