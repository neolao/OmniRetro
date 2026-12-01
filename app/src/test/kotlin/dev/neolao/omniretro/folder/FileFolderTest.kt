package dev.neolao.omniretro.folder

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class FileFolderTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `finds only the exact name`() {
        File(tmp.root, "Game.srm").writeBytes(byteArrayOf(1))
        val folder = FileFolder(tmp.root)
        assertEquals("Game.srm", folder.find("Game.srm")?.name)
        assertNull(folder.find("game.srm"))
        assertNull(folder.find("Game.srm.bak"))
    }

    @Test
    fun `find gives the modification time of the file`() {
        val file = File(tmp.root, "Game.srm")
        file.writeBytes(byteArrayOf(1))
        file.setLastModified(1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, FileFolder(tmp.root).find("Game.srm")?.modified)
    }

    @Test
    fun `creates a subfolder only when asked`() {
        val folder = FileFolder(tmp.root)
        assertNull(folder.subfolder("gba", create = false))
        assertTrue(folder.subfolder("gba", create = true) != null)
        assertTrue(File(tmp.root, "gba").isDirectory)
        assertTrue(folder.subfolder("gba", create = false) != null)
    }

    @Test
    fun `writes then reads the same bytes`() {
        val folder = FileFolder(tmp.root)
        val entry = folder.create("a.srm")
        folder.writeSynced(entry, byteArrayOf(4, 5, -1))
        assertArrayEquals(byteArrayOf(4, 5, -1), folder.read(folder.find("a.srm")!!))
    }

    @Test
    fun `rename refuses to overwrite an existing file`() {
        File(tmp.root, "a").writeBytes(byteArrayOf(1))
        File(tmp.root, "b").writeBytes(byteArrayOf(2))
        val folder = FileFolder(tmp.root)
        try {
            folder.rename(folder.find("a")!!, "b")
            throw AssertionError("expected IOException")
        } catch (expected: IOException) {
            assertArrayEquals(byteArrayOf(2), File(tmp.root, "b").readBytes())
            assertArrayEquals(byteArrayOf(1), File(tmp.root, "a").readBytes())
        }
    }

    @Test
    fun `rename returns the name given`() {
        File(tmp.root, "a").writeBytes(byteArrayOf(1))
        val folder = FileFolder(tmp.root)
        assertEquals("c", folder.rename(folder.find("a")!!, "c"))
        assertTrue(File(tmp.root, "c").exists())
    }

    @Test
    fun `listing a folder that is not a directory fails`() {
        val notADir = tmp.newFile("f")
        try {
            FileFolder(notADir).find("x")
            throw AssertionError("expected IOException")
        } catch (expected: IOException) {
            assertTrue(notADir.isFile)
        }
    }
}
