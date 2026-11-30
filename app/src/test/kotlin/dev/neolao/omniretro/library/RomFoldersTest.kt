package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The test URIs are `tree:<id>`. */
private fun idOf(uri: String): String = uri.removePrefix("tree:")

class RomFoldersTest {
    @Test
    fun `adds a folder after the others`() {
        assertEquals(listOf("tree:a:x", "tree:a:y"), addRomFolder(listOf("tree:a:x"), "tree:a:y", ::idOf))
    }

    @Test
    fun `refuses the same folder`() {
        assertNull(addRomFolder(listOf("tree:a:x"), "tree:a:x", ::idOf))
    }

    @Test
    fun `refuses a folder inside one already added`() {
        assertNull(addRomFolder(listOf("tree:a:x"), "tree:a:x/sub", ::idOf))
    }

    @Test
    fun `refuses a folder that contains one already added`() {
        assertNull(addRomFolder(listOf("tree:a:x/sub"), "tree:a:x", ::idOf))
    }

    @Test
    fun `accepts a sibling whose name starts like another`() {
        val updated = addRomFolder(listOf("tree:a:x"), "tree:a:xy", ::idOf)
        assertEquals(listOf("tree:a:x", "tree:a:xy"), updated)
    }

    @Test
    fun `replacing keeps the position`() {
        val updated = replaceRomFolder(listOf("tree:a:x", "tree:a:y", "tree:a:z"), "tree:a:y", "tree:a:w", ::idOf)
        assertEquals(listOf("tree:a:x", "tree:a:w", "tree:a:z"), updated)
    }

    @Test
    fun `replacing by the folder itself is accepted`() {
        val updated = replaceRomFolder(listOf("tree:a:x", "tree:a:y"), "tree:a:y", "tree:a:y", ::idOf)
        assertEquals(listOf("tree:a:x", "tree:a:y"), updated)
    }

    @Test
    fun `replacing by a folder that overlaps another one is refused`() {
        assertNull(replaceRomFolder(listOf("tree:a:x", "tree:a:y"), "tree:a:y", "tree:a:x/sub", ::idOf))
    }

    @Test
    fun `a removed folder's grant is released when nothing else uses it`() {
        assertTrue(isGrantUnused("tree:a:x", listOf("tree:a:y"), null, ::idOf))
    }

    @Test
    fun `a removed folder's grant is kept while another ROM folder uses the same tree`() {
        assertFalse(isGrantUnused("tree:a:x", listOf("tree:a:y", "tree:a:x"), null, ::idOf))
    }

    @Test
    fun `a removed folder's grant is kept while the save folder is the same tree`() {
        assertFalse(isGrantUnused("tree:a:x", emptyList(), "tree:a:x", ::idOf))
    }

    @Test
    fun `a save folder that is another tree does not keep the grant`() {
        assertTrue(isGrantUnused("tree:a:x", emptyList(), "tree:a:x/sub", ::idOf))
    }
}
