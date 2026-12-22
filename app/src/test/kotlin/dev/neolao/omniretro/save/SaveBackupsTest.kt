package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// 1970-01-02 01:01:01 UTC
private const val T1 = 90_061_000L
private const val NOW = T1 + 10_000L

class SaveBackupsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun dir(name: String): File = File(tmp.root, name).apply { mkdirs() }

    private val saves get() = FileFolder(dir("saves"))
    private val backups get() = FileFolder(dir("backups"))

    private fun backupFile(
        second: Int,
        bytes: ByteArray,
        name: String = "game",
    ) = File(dir("backups"), "$name.19700102-0101%02d.srm".format(second)).apply { writeBytes(bytes) }

    @Test
    fun `lists the backups of that save only, newest first, with date and size`() {
        backupFile(1, byteArrayOf(1))
        backupFile(3, byteArrayOf(3, 3, 3))
        backupFile(2, byteArrayOf(2, 2))
        backupFile(5, byteArrayOf(9), name = "game2")
        backupFile(4, byteArrayOf(9), name = "other")
        File(dir("backups"), "game.19700102-010109.srm.bak").writeBytes(byteArrayOf(9))
        File(dir("backups"), ".syncthing.omniretro-ab12.tmp").writeBytes(byteArrayOf(9))
        File(dir("backups"), "game.srm").writeBytes(byteArrayOf(9))

        val listed = listBackups(backups, "game.srm")

        assertEquals(listOf(3, 2, 1), listed.map { it.size })
        assertEquals(listOf(T1 + 2000, T1 + 1000, T1), listed.map { it.takenAt })
    }

    @Test
    fun `lists a numbered backup of the same second after its base`() {
        backupFile(1, byteArrayOf(1))
        File(dir("backups"), "game.19700102-010101-1.srm").writeBytes(byteArrayOf(1, 1))

        val listed = listBackups(backups, "game.srm")

        assertEquals(listOf("game.19700102-010101-1.srm", "game.19700102-010101.srm"), listed.map { it.name })
    }

    @Test
    fun `restore writes the chosen bytes and backs the current save up first`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7, 7))
        backupFile(1, byteArrayOf(1))

        val result = restoreSave(saves, backups, "game.srm", "game.19700102-010101.srm", NOW)

        assertEquals(SaveRestore.Restored, result)
        assertArrayEquals(byteArrayOf(1), File(dir("saves"), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(7, 7), File(dir("backups"), "game.19700102-010111.srm").readBytes())
    }

    @Test
    fun `restore keeps only the three newest backups`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7))
        backupFile(1, byteArrayOf(1))
        backupFile(2, byteArrayOf(2))
        backupFile(3, byteArrayOf(3))

        restoreSave(saves, backups, "game.srm", "game.19700102-010103.srm", NOW)

        assertEquals(
            setOf("game.19700102-010102.srm", "game.19700102-010103.srm", "game.19700102-010111.srm"),
            dir("backups").list()!!.toSet(),
        )
    }

    @Test
    fun `restore without a current save writes it and makes no backup`() {
        backupFile(1, byteArrayOf(1))

        val result = restoreSave(saves, backups, "game.srm", "game.19700102-010101.srm", NOW)

        assertEquals(SaveRestore.Restored, result)
        assertArrayEquals(byteArrayOf(1), File(dir("saves"), "game.srm").readBytes())
        assertEquals(setOf("game.19700102-010101.srm"), dir("backups").list()!!.toSet())
    }

    @Test
    fun `restore fails and leaves an unreadable current save untouched`() {
        File(dir("saves"), "game.srm").mkdirs()
        backupFile(1, byteArrayOf(1))

        val result = restoreSave(saves, backups, "game.srm", "game.19700102-010101.srm", NOW)

        assertTrue(result is SaveRestore.Failed)
        assertTrue(File(dir("saves"), "game.srm").isDirectory)
        assertEquals(setOf("game.19700102-010101.srm"), dir("backups").list()!!.toSet())
    }

    @Test
    fun `restore fails and leaves the current save untouched when its backup cannot be written`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7, 7))
        backupFile(1, byteArrayOf(1))

        val result = restoreSave(saves, FaultyFolder(backups, failAt = 1), "game.srm", "game.19700102-010101.srm", NOW)

        assertTrue(result is SaveRestore.Failed)
        assertArrayEquals(byteArrayOf(7, 7), File(dir("saves"), "game.srm").readBytes())
    }

    @Test
    fun `restore of a backup that vanished fails and leaves the current save untouched`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7, 7))

        val result = restoreSave(saves, backups, "game.srm", "game.19700102-010101.srm", NOW)

        assertTrue(result is SaveRestore.Failed)
        assertArrayEquals(byteArrayOf(7, 7), File(dir("saves"), "game.srm").readBytes())
        assertEquals(emptySet<String>(), dir("backups").list()!!.toSet())
    }

    @Test
    fun `restore refuses a file that is not a backup of that save`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7, 7))
        backupFile(1, byteArrayOf(1), name = "other")

        val result = restoreSave(saves, backups, "game.srm", "other.19700102-010101.srm", NOW)

        assertTrue(result is SaveRestore.Failed)
        assertArrayEquals(byteArrayOf(7, 7), File(dir("saves"), "game.srm").readBytes())
    }

    @Test
    fun `restore whose final write fails keeps the current save and the chosen oldest backup`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7, 7))
        backupFile(1, byteArrayOf(1))
        backupFile(2, byteArrayOf(2))
        backupFile(3, byteArrayOf(3))

        val result = restoreSave(FaultyFolder(saves, failAt = 1), backups, "game.srm", "game.19700102-010101.srm", NOW)

        assertTrue(result is SaveRestore.Failed)
        assertArrayEquals(byteArrayOf(7, 7), File(dir("saves"), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(1), File(dir("backups"), "game.19700102-010101.srm").readBytes())
    }

    @Test
    fun `two backups of the same second are listed in order and pruning keeps the three newest`() {
        File(dir("saves"), "game.srm").writeBytes(byteArrayOf(7))
        backupFile(1, byteArrayOf(1))
        backupFile(2, byteArrayOf(2))
        backupFile(3, byteArrayOf(3))

        restoreSave(saves, backups, "game.srm", "game.19700102-010103.srm", T1 + 2000)

        val listed = listBackups(backups, "game.srm")
        assertEquals(
            listOf("game.19700102-010103-1.srm", "game.19700102-010103.srm", "game.19700102-010102.srm"),
            listed.map { it.name },
        )
        assertArrayEquals(byteArrayOf(7), File(dir("backups"), "game.19700102-010103-1.srm").readBytes())
        assertEquals(3, dir("backups").list()!!.size)
    }

    @Test
    fun `backs up, lists and restores a Sega CD save under its own extension`() {
        writeSave(saves, "game.brm", byteArrayOf(1))
        assertEquals(true, keepPreviousSave(backups, "game.brm", byteArrayOf(1), 0L))
        keepPreviousSave(backups, "game.srm", byteArrayOf(9), 0L)
        writeSave(saves, "game.brm", byteArrayOf(2))

        assertEquals(listOf("game.19700101-000000.brm"), listBackups(backups, "game.brm").map { it.name })
        assertEquals(SaveRestore.Restored, restoreSave(saves, backups, "game.brm", "game.19700101-000000.brm", 5000L))
        assertEquals(1, (readSave(saves, "game.brm") as SaveRead.Loaded).bytes.single().toInt())
    }
}
