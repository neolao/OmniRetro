package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** A folder whose file [unreadable] cannot be read; everything else works. */
private class UnreadableSave(
    private val inner: Folder,
    private val unreadable: String,
) : Folder by inner {
    override fun read(entry: Entry): ByteArray {
        if (entry.name == unreadable) {
            throw IOException("cannot read ${entry.name}")
        }
        return inner.read(entry)
    }
}

class DiscSaveTakeoverTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val dir: File by lazy { tmp.newFolder("psx") }
    private val folder: Folder by lazy { FileFolder(dir) }
    private val old = byteArrayOf(1, 2, 3)

    @Test
    fun `copies the save of disc 1 as the save of the set and keeps the original`() {
        File(dir, "Game (Disc 1).srm").writeBytes(old)

        val result = takeOverDiscSave(folder, "Game.srm", "Game (Disc 1).srm")

        assertEquals(DiscSaveTakeover.Copied, result)
        assertArrayEquals(old, File(dir, "Game.srm").readBytes())
        assertArrayEquals(old, File(dir, "Game (Disc 1).srm").readBytes())
    }

    @Test
    fun `never replaces the save the set already has`() {
        File(dir, "Game (Disc 1).srm").writeBytes(old)
        File(dir, "Game.srm").writeBytes(byteArrayOf(9))

        val result = takeOverDiscSave(folder, "Game.srm", "Game (Disc 1).srm")

        assertEquals(DiscSaveTakeover.NotNeeded, result)
        assertArrayEquals(byteArrayOf(9), File(dir, "Game.srm").readBytes())
    }

    @Test
    fun `has nothing to take over without a save of disc 1`() {
        val result = takeOverDiscSave(folder, "Game.srm", "Game (Disc 1).srm")

        assertEquals(DiscSaveTakeover.NotNeeded, result)
        assertFalse(File(dir, "Game.srm").exists())
    }

    @Test
    fun `has nothing to take over when the set is named like disc 1`() {
        File(dir, "Game.srm").writeBytes(old)

        assertEquals(DiscSaveTakeover.NotNeeded, takeOverDiscSave(folder, "Game.srm", "Game.srm"))
        assertArrayEquals(old, File(dir, "Game.srm").readBytes())
    }

    @Test
    fun `copies nothing when the save of disc 1 cannot be read`() {
        File(dir, "Game (Disc 1).srm").writeBytes(old)

        val result = takeOverDiscSave(UnreadableSave(folder, "Game (Disc 1).srm"), "Game.srm", "Game (Disc 1).srm")

        assertEquals("cannot read Game (Disc 1).srm", (result as DiscSaveTakeover.Failed).cause.message)
        assertFalse(File(dir, "Game.srm").exists())
    }

    @Test
    fun `leaves an unreadable save of the set to the save flow and writes nothing`() {
        File(dir, "Game (Disc 1).srm").writeBytes(old)
        File(dir, "Game.srm").writeBytes(byteArrayOf(9))

        val result = takeOverDiscSave(UnreadableSave(folder, "Game.srm"), "Game.srm", "Game (Disc 1).srm")

        assertEquals(DiscSaveTakeover.NotNeeded, result)
        assertArrayEquals(byteArrayOf(9), File(dir, "Game.srm").readBytes())
        assertArrayEquals(old, File(dir, "Game (Disc 1).srm").readBytes())
    }

    @Test
    fun `reports a copy that cannot be written and leaves no save for the set`() {
        File(dir, "Game (Disc 1).srm").writeBytes(old)

        val result = takeOverDiscSave(FaultyFolder(folder, failAt = 1), "Game.srm", "Game (Disc 1).srm")

        assertTrue(result is DiscSaveTakeover.Failed)
        assertFalse(File(dir, "Game.srm").exists())
        assertArrayEquals(old, File(dir, "Game (Disc 1).srm").readBytes())
    }
}
