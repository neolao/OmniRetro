package dev.neolao.omniretro.save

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

/** A folder whose child folders cannot be created. */
private class CannotCreateChildren(private val inner: Folder) : Folder by inner {
    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? {
        if (create) {
            throw IOException("cannot create $name")
        }
        return inner.subfolder(name, create)
    }
}

class SaveOpeningTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    @Test
    fun `opens the save folder of the system in a chosen folder and reads the save`() {
        File(dir("chosen/gba"), "game.srm").writeBytes(byteArrayOf(4, 2))
        val root = SaveRoot.Chosen(FileFolder(dir("chosen")), "Syncthing")

        val opening = openSaveFolder(root, "gba", "game.srm")

        assertTrue(opening is SaveOpening.Ready)
        opening as SaveOpening.Ready
        assertTrue(opening.chosen)
        assertArrayEquals(byteArrayOf(4, 2), (opening.read as SaveRead.Loaded).bytes)
        assertEquals("game.srm", opening.saves.find("game.srm")?.name)
    }

    @Test
    fun `creates the system folder in app storage and reports a missing save`() {
        val opening = openSaveFolder(SaveRoot.AppStorage(FileFolder(dir("app"))), "gba", "game.srm")

        assertTrue(opening is SaveOpening.Ready)
        opening as SaveOpening.Ready
        assertFalse(opening.chosen)
        assertEquals(SaveRead.Missing, opening.read)
        assertTrue(File(tmp.root, "app/gba").isDirectory)
    }

    @Test
    fun `an unreadable save is returned as read, not as a failed opening`() {
        File(dir("app/gba"), "game.srm").mkdirs()

        val opening = openSaveFolder(SaveRoot.AppStorage(FileFolder(dir("app"))), "gba", "game.srm")

        assertTrue((opening as SaveOpening.Ready).read is SaveRead.Unreadable)
    }

    @Test
    fun `a chosen folder that cannot create the system folder is unreachable and app storage stays untouched`() {
        val root = SaveRoot.Chosen(CannotCreateChildren(FileFolder(dir("chosen"))), "Syncthing")
        val appStorage = dir("app")

        val opening = openSaveFolder(root, "gba", "game.srm")

        assertTrue(opening is SaveOpening.Unreachable)
        assertEquals(emptyList<String>(), appStorage.list()!!.toList())
    }

    @Test
    fun `an app storage that cannot create the system folder fails`() {
        val root = SaveRoot.AppStorage(CannotCreateChildren(FileFolder(dir("app"))))
        assertTrue(openSaveFolder(root, "gba", "game.srm") is SaveOpening.Failed)
    }

    @Test
    fun `an unavailable root is unreachable`() {
        assertTrue(openSaveFolder(SaveRoot.Unavailable, "gba", "game.srm") is SaveOpening.Unreachable)
    }
}
