package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class IndexFileTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val entry = LibraryEntry(10, 20, 0xAABBCCDDL, "gba", "a.gba")
    private val index = LibraryIndex(mapOf("auth|primary:roms" to FolderIndex(true, mapOf("a.gba" to entry))))

    @Test
    fun `an index written is read back, in a folder created on the way`() {
        val file = File(temp.root, "library/index.tsv")
        writeIndexFile(file, index)
        assertEquals(index, readIndexFile(file))
    }

    @Test
    fun `a second write replaces the first and leaves no scratch file`() {
        val file = File(temp.root, "library/index.tsv")
        writeIndexFile(file, LibraryIndex())
        writeIndexFile(file, index)
        assertEquals(index, readIndexFile(file))
        assertEquals(listOf("index.tsv"), file.parentFile!!.list()!!.toList())
    }

    @Test
    fun `a missing file is an empty index`() {
        assertTrue(readIndexFile(File(temp.root, "none.tsv")).folders.isEmpty())
    }

    @Test
    fun `a garbled file is an empty index`() {
        val file = temp.newFile("index.tsv")
        file.writeText("not an index\n")
        assertTrue(readIndexFile(file).folders.isEmpty())
    }
}
