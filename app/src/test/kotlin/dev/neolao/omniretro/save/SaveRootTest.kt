package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** A folder that opens its existing child folders but cannot create new ones. */
private class NoNewSubfolders(
    private val inner: Folder,
) : Folder by inner {
    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? {
        val existing = inner.subfolder(name, false)
        if (existing == null && create) {
            throw IOException("cannot create $name")
        }
        return existing
    }
}

class SaveRootTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    private val appStorage get() = FileFolder(dir("app"))
    private val chosen get() = SaveRoot.Chosen(FileFolder(dir("chosen")), "Syncthing")

    private fun put(
        folder: String,
        system: String,
        name: String,
        bytes: ByteArray = byteArrayOf(1),
    ) {
        File(dir("$folder/$system"), name).writeBytes(bytes)
    }

    @Test
    fun `uses app storage when no folder was chosen`() {
        val root = resolveSaveRoot(null, appStorage, permitted = false) { chosen }
        assertTrue(root is SaveRoot.AppStorage)
    }

    @Test
    fun `uses the chosen folder when it is permitted and reachable`() {
        val root = resolveSaveRoot("content://tree", appStorage, permitted = true) { chosen }
        assertEquals("Syncthing", (root as SaveRoot.Chosen).displayName)
    }

    @Test
    fun `is unavailable, never app storage, when the permission is gone`() {
        val root = resolveSaveRoot("content://tree", appStorage, permitted = false) { chosen }
        assertEquals(SaveRoot.Unavailable, root)
    }

    @Test
    fun `is unavailable when the folder root cannot be queried`() {
        val root = resolveSaveRoot("content://tree", appStorage, permitted = true) { throw IOException("gone") }
        assertEquals(SaveRoot.Unavailable, root)
    }

    @Test
    fun `counts the saves of every system and ignores scratch and conflict files`() {
        put("app", "gba", "a.srm")
        put("app", "gba", "b.srm")
        put("app", "gba", ".syncthing.omniretro-1234.tmp")
        put("app", "gba", "a.sync-conflict-20260101-000000-ABCDEFG.srm")
        put("app", "gba", "notes.txt")
        assertEquals(2, countSaves(appStorage, listOf("gba")))
    }

    @Test
    fun `counts zero when the system folder does not exist`() {
        assertEquals(0, countSaves(appStorage, listOf("gba")))
    }

    @Test
    fun `copies the saves of each system into the same system folder of the destination`() {
        put("app", "gba", "a.srm", byteArrayOf(7, 8))
        put("app", "snes", "b.srm", byteArrayOf(9))
        val report = copyAllSaves(appStorage, chosen.folder, listOf("gba", "snes", "nes"))
        assertEquals(listOf("gba/a.srm", "snes/b.srm"), report.copied)
        assertTrue(report.skipped.isEmpty() && report.failed.isEmpty())
        assertArrayEquals(byteArrayOf(7, 8), File(tmp.root, "chosen/gba/a.srm").readBytes())
        assertArrayEquals(byteArrayOf(9), File(tmp.root, "chosen/snes/b.srm").readBytes())
    }

    @Test
    fun `leaves a same-name save of the destination untouched and lists it as skipped`() {
        put("app", "gba", "a.srm", byteArrayOf(1))
        put("app", "gba", "b.srm", byteArrayOf(2))
        put("chosen", "gba", "a.srm", byteArrayOf(42))
        val report = copyAllSaves(appStorage, chosen.folder, listOf("gba"))
        assertEquals(listOf("gba/b.srm"), report.copied)
        assertEquals(listOf("gba/a.srm"), report.skipped)
        assertArrayEquals(byteArrayOf(42), File(tmp.root, "chosen/gba/a.srm").readBytes())
    }

    @Test
    fun `reports every save of a system failed when its destination folder cannot be created, others still copied`() {
        put("app", "gba", "a.srm")
        put("app", "gba", "b.srm")
        put("app", "snes", "c.srm")
        dir("chosen/snes")
        val report = copyAllSaves(appStorage, NoNewSubfolders(chosen.folder), listOf("gba", "snes"))
        assertEquals(listOf("gba/a.srm", "gba/b.srm"), report.failed)
        assertEquals(listOf("snes/c.srm"), report.copied)
    }

    @Test
    fun `keeps the app storage saves after copying them`() {
        put("app", "gba", "a.srm")
        copyAllSaves(appStorage, chosen.folder, listOf("gba"))
        assertTrue(File(tmp.root, "app/gba/a.srm").exists())
    }

    @Test
    fun `a folder that fails the probe is refused, its grant released and the setting unchanged`() {
        val stored = mutableListOf<String>()
        val released = mutableListOf<String>()
        val broken = FaultyFolder(FileFolder(dir("broken")), failAt = 1)
        val result = chooseFolder(broken, "content://new", "content://old", { stored.add(it) }, { released.add(it) })
        assertEquals(FolderChoice.Refused, result)
        assertTrue(stored.isEmpty())
        assertEquals(listOf("content://new"), released)
    }

    @Test
    fun `a refused folder that is the current one keeps its grant`() {
        val released = mutableListOf<String>()
        val broken = FaultyFolder(FileFolder(dir("broken")), failAt = 1)
        chooseFolder(broken, "content://same", "content://same", { }, { released.add(it) })
        assertTrue(released.isEmpty())
    }

    @Test
    fun `an accepted folder is stored and the previous grant released`() {
        val stored = mutableListOf<String>()
        val released = mutableListOf<String>()
        val result =
            chooseFolder(chosen.folder, "content://new", "content://old", { stored.add(it) }, { released.add(it) })
        assertEquals(FolderChoice.Chosen, result)
        assertEquals(listOf("content://new"), stored)
        assertEquals(listOf("content://old"), released)
    }

    @Test
    fun `choosing the current folder again releases nothing`() {
        val released = mutableListOf<String>()
        chooseFolder(chosen.folder, "content://same", "content://same", { }, { released.add(it) })
        assertTrue(released.isEmpty())
    }
}
