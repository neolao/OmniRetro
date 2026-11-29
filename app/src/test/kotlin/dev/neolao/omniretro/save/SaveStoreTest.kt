package dev.neolao.omniretro.save

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SaveStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun saveFile(): File = File(tmp.root, "saves/game.srm")

    @Test
    fun `reads back the exact bytes that were written`() {
        val bytes = byteArrayOf(0, 1, 2, -1, 127, -128)
        val result = writeSave(saveFile(), bytes)
        assertEquals(SaveWrite.Written, result)
        val read = readSave(saveFile())
        assertArrayEquals(bytes, (read as SaveRead.Loaded).bytes)
    }

    @Test
    fun `reports a missing save as missing`() {
        assertEquals(SaveRead.Missing, readSave(saveFile()))
    }

    @Test
    fun `a directory at the save path is unreadable, not missing`() {
        saveFile().mkdirs()
        assertTrue(readSave(saveFile()) is SaveRead.Unreadable)
    }

    @Test
    fun `overwrites a previous save and leaves no temp file`() {
        writeSave(saveFile(), byteArrayOf(1, 1, 1))
        writeSave(saveFile(), byteArrayOf(2, 2))
        assertArrayEquals(byteArrayOf(2, 2), saveFile().readBytes())
        assertEquals(listOf("game.srm"), saveFile().parentFile.list()!!.toList())
    }

    @Test
    fun `a failed move leaves the blocking directory and other saves untouched`() {
        val dir = tmp.newFolder("saves2")
        val target = File(dir, "game.srm")
        target.writeBytes(byteArrayOf(9, 9))
        // A non-empty directory cannot be replaced by a file: the final move fails.
        val blocked = File(dir, "blocked.srm")
        File(blocked, "inner").mkdirs()
        val result = writeSave(blocked, byteArrayOf(1))
        assertTrue(result is SaveWrite.Failed)
        assertTrue(blocked.isDirectory)
        assertArrayEquals(byteArrayOf(9, 9), target.readBytes())
        assertEquals(setOf("game.srm", "blocked.srm"), dir.list()!!.toSet())
    }

    @Test
    fun `failed write in a read only folder keeps the previous save and leaves no temp file`() {
        val dir = tmp.newFolder("saves5")
        val target = File(dir, "game.srm")
        target.writeBytes(byteArrayOf(9, 9))
        try {
            dir.setWritable(false)
            Assume.assumeFalse("folder still writable (root?)", dir.canWrite())
            val result = writeSave(target, byteArrayOf(1))
            assertTrue(result is SaveWrite.Failed)
        } finally {
            dir.setWritable(true)
        }
        assertArrayEquals(byteArrayOf(9, 9), target.readBytes())
        assertEquals(listOf("game.srm"), dir.list()!!.toList())
    }

    @Test
    fun `writes a save whose file name is near the name length limit`() {
        val file = File(tmp.root, "saves/" + "é".repeat(120) + ".srm")
        assertEquals(SaveWrite.Written, writeSave(file, byteArrayOf(1, 2)))
        assertArrayEquals(byteArrayOf(1, 2), file.readBytes())
    }

    @Test
    fun `write fails when the save folder is a regular file`() {
        val notADir = tmp.newFile("saves3")
        val result = writeSave(File(notADir, "game.srm"), byteArrayOf(1))
        assertTrue(result is SaveWrite.Failed)
        assertTrue(notADir.isFile)
    }

    @Test
    fun `session skips the write when bytes are unchanged since load`() {
        val file = saveFile()
        writeSave(file, byteArrayOf(1, 2))
        file.setLastModified(1_000_000L)
        val session = SaveSession(file, byteArrayOf(1, 2), writable = true)
        assertEquals(SaveWrite.Skipped, session.save(byteArrayOf(1, 2)))
        assertEquals(1_000_000L, file.lastModified())
    }

    @Test
    fun `session skips the write when bytes are unchanged since last write`() {
        val session = SaveSession(saveFile(), null, writable = true)
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(5)))
        saveFile().setLastModified(1_000_000L)
        assertEquals(SaveWrite.Skipped, session.save(byteArrayOf(5)))
        assertEquals(1_000_000L, saveFile().lastModified())
    }

    @Test
    fun `session writes when bytes changed`() {
        val session = SaveSession(saveFile(), byteArrayOf(1), writable = true)
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(2), saveFile().readBytes())
    }

    @Test
    fun `session never writes an empty save memory`() {
        val session = SaveSession(saveFile(), null, writable = true)
        assertEquals(SaveWrite.Skipped, session.save(ByteArray(0)))
        assertFalse(saveFile().exists())
    }

    @Test
    fun `session retries after a failed write`() {
        val notADir = tmp.newFile("saves4")
        val session = SaveSession(File(notADir, "game.srm"), null, writable = true)
        assertTrue(session.save(byteArrayOf(1)) is SaveWrite.Failed)
        assertTrue(session.save(byteArrayOf(1)) is SaveWrite.Failed)
    }

    @Test
    fun `read only session never writes`() {
        val session = SaveSession(saveFile(), null, writable = false)
        assertEquals(SaveWrite.Skipped, session.save(byteArrayOf(1, 2, 3)))
        assertFalse(saveFile().exists())
    }
}
