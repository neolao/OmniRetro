package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Crash
import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val GAME = "My Game"
private const val SAVE = "ULUS10041S0"
private const val START = 1_000_000_000_000L

class SaveDataTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var core: File
    private lateinit var inApp: File
    private lateinit var system: File
    private lateinit var inFolder: File
    private lateinit var asideDir: File
    private lateinit var backupsDir: File
    private lateinit var app: AppSaveData
    private var folderId = "first"

    @Before
    fun setUp() {
        core = tmp.newFolder("core-saves")
        system = tmp.newFolder("psp")
        asideDir = tmp.newFolder("aside")
        backupsDir = tmp.newFolder("backups")
        app = AppSaveData(saveDataFolder(FileFolder(core)), FileFolder(core)) { folderId }
        inApp = File(core, "PSP/SAVEDATA")
        inFolder = File(system, "PSP/SAVEDATA")
    }

    private fun put(
        parent: File,
        data: String,
        save: String = SAVE,
        description: String = "sfo of $data",
    ) {
        val dir = File(parent, save).apply { mkdirs() }
        File(dir, "DATA.BIN").writeText(data)
        File(dir, "PARAM.SFO").writeText(description)
    }

    private fun data(
        parent: File,
        save: String = SAVE,
    ): String? = File(parent, "$save/DATA.BIN").takeIf { it.exists() }?.readText()

    private fun sync(
        app: AppSaveData = this.app,
        folderSaves: Folder = saveDataFolder(FileFolder(system)),
        aside: Folder = FileFolder(asideDir),
    ): SaveDataSync = syncSaveData(GAME, app, folderSaves, aside, FileFolder(backupsDir), START)

    private fun session(folder: Folder = FileFolder(system)) =
        SaveDataSession(GAME, app, folder, FileFolder(asideDir), FileFolder(backupsDir), START)

    private fun SaveDataSession.leave(): SaveWrite = save(packSaves())

    /** A session of the game that wrote [data] and left. */
    private fun play(data: String): SaveWrite {
        val session = session()
        put(inApp, data)
        return session.leave()
    }

    private fun archived(dir: File): List<String> =
        dir.listFiles()!!.sorted().map { file ->
            unpackSaveData(file.readBytes()).getValue(SAVE).getValue("DATA.BIN").decodeToString()
        }

    @Test
    fun `a save made in the game goes to the folder a PSP keeps it in`() {
        sync()
        assertEquals(SaveWrite.Written, play("one"))
        assertEquals("one", data(inFolder))
        assertEquals("sfo of one", File(inFolder, "$SAVE/PARAM.SFO").readText())
    }

    @Test
    fun `an untouched save is not written again`() {
        sync()
        play("one")
        val session = session()
        assertEquals(SaveWrite.Skipped, session.leave())
        assertEquals(0, backupsDir.list()!!.size)
    }

    @Test
    fun `a save another device synced is there when the game starts`() {
        put(inFolder, "from afar")
        val sync = sync()
        assertEquals("from afar", data(inApp))
        assertEquals(emptyList<String>(), sync.setAsideSaves)
    }

    @Test
    fun `saves the app already had are copied to the folder at the first start`() {
        put(inApp, "old")
        put(inApp, "old too", save = "NPUH00001")
        sync()
        assertEquals("old", data(inFolder))
        assertEquals("old too", data(inFolder, "NPUH00001"))
    }

    @Test
    fun `a newer save of the folder replaces the one of the app`() {
        sync()
        play("one")
        put(inFolder, "two")
        assertEquals(emptyList<String>(), sync().setAsideSaves)
        assertEquals("two", data(inApp))
        assertEquals(0, asideDir.list()!!.size)
    }

    @Test
    fun `a save the app could not copy before it died is copied at the next start`() {
        sync()
        play("one")
        put(inApp, "two")
        sync()
        assertEquals("two", data(inFolder))
    }

    @Test
    fun `when both changed the one of the folder is used and the one of the app is set aside`() {
        sync()
        play("one")
        put(inApp, "mine")
        put(inFolder, "theirs")
        assertEquals(listOf(SAVE), sync().setAsideSaves)
        assertEquals("theirs", data(inApp))
        assertEquals("theirs", data(inFolder))
        assertEquals(listOf("mine"), archived(asideDir))
        assertEquals(emptyList<String>(), sync().setAsideSaves)
    }

    @Test
    fun `a save changed on another device during the game is not overwritten, and is the one used next`() {
        sync()
        play("one")
        sync()
        val session = session()
        put(inApp, "mine")
        put(inFolder, "theirs")
        assertEquals(SaveWrite.Conflict, session.leave())
        put(inApp, "mine again")
        assertEquals(SaveWrite.Conflict, session.leave())
        assertEquals("theirs", data(inFolder))
        assertEquals(listOf("mine again"), archived(asideDir))
        assertEquals(emptyList<String>(), sync().setAsideSaves)
        assertEquals("theirs", data(inApp))
    }

    @Test
    fun `the save is backed up once per session before it is replaced`() {
        sync()
        play("one")
        val session = session()
        put(inApp, "two")
        session.leave()
        put(inApp, "three")
        session.leave()
        assertEquals("three", data(inFolder))
        assertEquals(listOf("one"), archived(backupsDir))
        assertEquals(1, listBackups(FileFolder(backupsDir), "$GAME.zip").size)
    }

    @Test
    fun `a save that cannot be backed up is kept, and the progress set aside`() {
        sync()
        play("one")
        val session =
            SaveDataSession(
                GAME,
                app,
                FileFolder(system),
                FileFolder(asideDir),
                FaultyFolder(FileFolder(backupsDir), 1),
                START,
            )
        put(inApp, "two")
        assertEquals(SaveWrite.BackupFailed, session.leave())
        assertEquals("one", data(inFolder))
        assertEquals(listOf("two"), archived(asideDir))
    }

    @Test
    fun `a file the game removed from its save leaves the folder too, conflict copies apart`() {
        sync()
        put(inApp, "one")
        File(inApp, "$SAVE/ICON0.PNG").writeText("icon")
        session().leave()
        val copy = File(inFolder, "$SAVE/DATA.sync-conflict-20261222-101010-ABC.BIN").apply { writeText("x") }
        File(inApp, "$SAVE/ICON0.PNG").delete()
        assertEquals(SaveWrite.Written, session().leave())
        assertEquals(setOf("DATA.BIN", "PARAM.SFO", copy.name), File(inFolder, SAVE).list()!!.toSet())
    }

    @Test
    fun `a save the game deleted leaves the folder and is backed up`() {
        sync()
        play("one")
        File(inApp, SAVE).deleteRecursively()
        assertEquals(SaveWrite.Written, session().leave())
        assertEquals(null, data(inFolder))
        assertEquals(listOf("one"), archived(backupsDir))
        sync()
        assertEquals(null, data(inApp))
    }

    @Test
    fun `an app killed at any step of a copy to the folder loses nothing`() {
        var failAt = 1
        var finished = false
        while (!finished) {
            listOf(inApp, inFolder, asideDir).forEach { dir -> dir.listFiles()?.forEach { it.deleteRecursively() } }
            sync()
            play("one")
            put(inApp, "two")
            // Nested folders fail too, counted together.
            val dying = DyingFolder(FileFolder(system), Countdown(failAt))
            try {
                session(dying).leave()
                finished = true
            } catch (e: Crash) {
                assertEquals("killed at $failAt", emptyList<String>(), sync().setAsideSaves)
            }
            assertEquals("killed at $failAt", "two", data(inFolder))
            assertEquals("killed at $failAt", "sfo of two", File(inFolder, "$SAVE/PARAM.SFO").readText())
            assertEquals("killed at $failAt", "two", data(inApp))
            failAt++
        }
        assertTrue("$failAt steps", failAt > 8)
    }

    @Test
    fun `an app killed while a save comes from the folder starts again from the folder`() {
        for (failAt in 1..8) {
            listOf(inApp, inFolder, asideDir).forEach { dir -> dir.listFiles()?.forEach { it.deleteRecursively() } }
            sync()
            play("one")
            put(inFolder, "two")
            val dyingApp = AppSaveData(DyingFolder(FileFolder(inApp), Countdown(failAt)), FileFolder(core)) { folderId }
            assertThrows(Crash::class.java) {
                sync(app = dyingApp)
            }
            assertEquals("killed at $failAt", emptyList<String>(), sync().setAsideSaves)
            assertEquals("killed at $failAt", "two", data(inApp))
            assertEquals("killed at $failAt", "two", data(inFolder))
        }
    }

    @Test
    fun `a write that failed is not taken for a change of another device`() {
        sync()
        play("one")
        put(inApp, "two")
        val failing = session(DyingFolder(FileFolder(system), Countdown(8, IOException("full"))))
        assertTrue(failing.leave() is SaveWrite.Failed)
        assertEquals(SaveWrite.Written, failing.leave())
        assertEquals("two", data(inFolder))
    }

    @Test
    fun `an unreadable save of the folder stops the start instead of being replaced`() {
        put(inApp, "mine")
        put(inFolder, "theirs")
        val unreadable =
            object : Folder by FileFolder(File(inFolder, SAVE)) {
                override fun entries() = throw IOException("unreadable")
            }
        val saveData =
            object : Folder by FileFolder(inFolder) {
                override fun folders() = mapOf(SAVE to unreadable)
            }
        assertThrows(IOException::class.java) { sync(folderSaves = saveData) }
        assertEquals("theirs", data(inFolder))
        assertEquals("mine", data(inApp))
    }

    @Test
    fun `a save of the folder that did not change is not read again`() {
        put(inFolder, "afar")
        sync()
        val unread =
            object : Folder by FileFolder(inFolder) {
                override fun folders() =
                    FileFolder(inFolder).folders().mapValues { (_, folder) ->
                        object : Folder by folder {
                            override fun read(entry: Entry): ByteArray = throw IOException("read ${entry.name}")
                        }
                    }
            }
        sync(folderSaves = unread)
        File(inFolder, "$SAVE/DATA.BIN").setLastModified(START)
        assertThrows(IOException::class.java) { sync(folderSaves = unread) }
    }

    @Test
    fun `a save of storage that dates no file is read at each start`() {
        val undated = UndatedFolder(FileFolder(inFolder))
        put(inFolder, "afar")
        sync(folderSaves = undated)
        put(inFolder, "newer")
        sync(folderSaves = undated)
        assertEquals("newer", data(inApp))
    }

    @Test
    fun `a save written while playing without saving is set aside and never replaces the one of the folder`() {
        sync()
        play("one")
        app.markPlayedUnsaved()
        put(inApp, "unsaved")
        assertEquals(listOf(SAVE), sync().setAsideSaves)
        assertEquals("one", data(inFolder))
        assertEquals("one", data(inApp))
        assertEquals(listOf("unsaved"), archived(asideDir))
        put(inApp, "two")
        assertEquals(emptyList<String>(), sync().setAsideSaves)
        assertEquals("two", data(inFolder))
    }

    @Test
    fun `the save of the folder is among the previous saves of the game when a start replaces it`() {
        sync()
        play("one")
        put(inApp, "two")
        sync()
        assertEquals(1, listBackups(FileFolder(backupsDir), "$GAME.zip").size)
        assertEquals(listOf("one"), archived(backupsDir))
    }

    @Test
    fun `a copy left unfinished in a folder says nothing of another one`() {
        sync()
        play("one")
        put(inApp, "two")
        assertThrows(Crash::class.java) { session(DyingFolder(FileFolder(system), Countdown(2))).leave() }
        system = tmp.newFolder("elsewhere")
        inFolder = File(system, "PSP/SAVEDATA")
        put(inFolder, "theirs")
        folderId = "second"
        assertEquals(listOf(SAVE), sync().setAsideSaves)
        assertEquals("theirs", data(inFolder))
        assertEquals(listOf("two"), archived(asideDir))
    }

    @Test
    fun `an app killed while it removes a deleted save finishes the removal`() {
        sync()
        play("one")
        File(inApp, SAVE).deleteRecursively()
        assertThrows(Crash::class.java) { session(DyingFolder(FileFolder(system), Countdown(2))).leave() }
        assertEquals(1, File(inFolder, SAVE).list()!!.size)
        sync()
        assertEquals(0, File(inFolder, SAVE).list()!!.size)
        assertEquals(null, data(inApp))
    }

    @Test
    fun `a save from another device the game deletes is deleted in the folder too`() {
        put(inFolder, "afar")
        sync()
        File(inApp, SAVE).deleteRecursively()
        assertEquals(SaveWrite.Written, session().leave())
        assertEquals(null, data(inFolder))
        assertEquals(listOf("afar"), archived(backupsDir))
        sync()
        assertEquals(null, data(inApp))
    }

    @Test
    fun `a save from another device replaced by a start is among the previous saves of the started game`() {
        put(inFolder, "afar")
        sync()
        put(inApp, "mine")
        sync()
        assertEquals("mine", data(inFolder))
        assertEquals(1, listBackups(FileFolder(backupsDir), "$GAME.zip").size)
    }

    @Test
    fun `each save is backed up before its first replacement in the session`() {
        put(inFolder, "slot 2 from afar", save = "ULUS10041S2")
        sync()
        play("one")
        val session = session()
        put(inApp, "two")
        session.leave()
        put(inApp, "mine", save = "ULUS10041S2")
        session.leave()
        val kept = backupsDir.listFiles()!!.map { unpackSaveData(it.readBytes()) }
        assertEquals(setOf(setOf(SAVE), setOf("ULUS10041S2")), kept.map { it.keys }.toSet())
    }

    @Test
    fun `a backup that could not be read is tried again before the save is replaced`() {
        sync()
        play("one")
        put(inApp, "two")
        var broken = true
        val saveData =
            object : Folder by FileFolder(inFolder) {
                override fun folders(): Map<String, Folder> {
                    if (broken) {
                        throw IOException("unreachable")
                    }
                    return FileFolder(inFolder).folders()
                }
            }
        val psp =
            object : Folder by FileFolder(File(system, "PSP")) {
                override fun subfolder(
                    name: String,
                    create: Boolean,
                ) = saveData
            }
        val session =
            session(
                object : Folder by FileFolder(system) {
                    override fun subfolder(
                        name: String,
                        create: Boolean,
                    ) = psp
                },
            )
        assertTrue(session.leave() is SaveWrite.Failed)
        broken = false
        assertEquals(SaveWrite.Written, session.leave())
        assertEquals(listOf("one"), archived(backupsDir))
    }

    @Test
    fun `an app version that cannot be set aside is not replaced`() {
        put(inApp, "mine")
        put(inFolder, "theirs")
        assertThrows(IOException::class.java) { sync(aside = FaultyFolder(FileFolder(asideDir), failAt = 1)) }
        assertEquals("mine", data(inApp))
        assertEquals("theirs", data(inFolder))
    }

    @Test
    fun `an unreadable record stops the start`() {
        put(inApp, "mine")
        put(inFolder, "theirs")
        val unreadable =
            AppSaveData(FileFolder(inApp), FaultyFolder(FileFolder(core), listingFails = true)) { folderId }
        assertThrows(IOException::class.java) { sync(app = unreadable) }
        assertEquals("mine", data(inApp))
        assertEquals("theirs", data(inFolder))
    }

    @Test
    fun `a save removed on both sides is forgotten, not taken for one the game deleted`() {
        put(inFolder, "afar")
        sync()
        File(inApp, SAVE).deleteRecursively()
        File(inFolder, SAVE).deleteRecursively()
        sync()
        assertEquals(SaveWrite.Skipped, session().leave())
    }

    @Test
    fun `the save of a game is the one it wrote, not those of other games`() {
        put(inFolder, "other", save = "UCES00001")
        assertEquals(SaveRead.Missing, sync().save)
        play("one")
        val read = sync().save as SaveRead.Loaded
        assertEquals(setOf(SAVE), unpackSaveData(read.bytes).keys)
        assertArrayEquals(read.bytes, session().packSaves())
    }

    @Test
    fun `a session moved to another folder writes there, but not over a save of that folder`() {
        sync()
        val session = session()
        put(inApp, "one")
        val other = tmp.newFolder("other")
        val moved = session.movedTo(FileFolder(other))
        assertEquals(SaveWrite.Written, moved.leave())
        assertEquals("one", data(File(other, "PSP/SAVEDATA")))
        put(inApp, "two")
        val taken = tmp.newFolder("taken")
        put(File(taken, "PSP/SAVEDATA"), "theirs")
        assertEquals(SaveWrite.Conflict, moved.movedTo(FileFolder(taken)).leave())
        assertEquals("theirs", data(File(taken, "PSP/SAVEDATA")))
    }

    @Test
    fun `a backup is put back in the folder and reaches the app at the next start`() {
        sync()
        play("one")
        play("two")
        val backups = FileFolder(backupsDir)
        val backup = listBackups(backups, "$GAME.zip").single().name
        assertEquals(
            SaveRestore.Restored,
            restoreSaveData(
                FileFolder(inFolder),
                backups,
                "$GAME.zip",
                backup,
                START + 5000,
            ),
        )
        assertEquals("one", data(inFolder))
        assertEquals(listOf("one", "two"), archived(backupsDir))
        sync()
        assertEquals("one", data(inApp))
    }

    @Test
    fun `a backup of another game or a damaged one changes nothing`() {
        sync()
        play("one")
        File(backupsDir, "Other.20010909-014640.zip").writeText("x")
        File(backupsDir, "$GAME.20010909-014640.zip").writeText("not a zip")
        val backups = FileFolder(backupsDir)
        for (name in backupsDir.list()!!) {
            assertTrue(restoreSaveData(FileFolder(inFolder), backups, "$GAME.zip", name, START) is SaveRestore.Failed)
        }
        assertEquals("one", data(inFolder))
    }

    @Test
    fun `an archive that is damaged or names a file outside a save folder is refused`() {
        assertThrows(IOException::class.java) { unpackSaveData(ByteArray(0)) }
        assertThrows(IOException::class.java) { unpackSaveData(ByteArray(50) { 7 }) }
        for (name in listOf("../PARAM.SFO", "a/../../b", "/etc/x", "lonely")) {
            val file = tmp.newFile()
            ZipOutputStream(file.outputStream()).use {
                it.putNextEntry(ZipEntry(name))
                it.write(1)
            }
            assertThrows(name, IOException::class.java) { unpackSaveData(file.readBytes()) }
        }
    }

    @Test
    fun `the same saves give the same archive in every time zone`() {
        val saves = mapOf(SAVE to mapOf("DATA.BIN" to ByteArray(5000) { 7 }))
        val before = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            val tokyo = packSaveData(saves)
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertArrayEquals(tokyo, packSaveData(saves))
        } finally {
            TimeZone.setDefault(before)
        }
    }

    @Test
    fun `the record is read back, and unknown lines are skipped`() {
        val record =
            SaveDataRecord(
                folderId = "content://saves",
                agreed = mapOf("A" to AgreedSave("12", "DATA.BIN:12/PARAM.SFO:13"), "B" to AgreedSave("34")),
                copying = mapOf("B" to CopyDirection.ToApp),
                byGame = mapOf("Game (USA)" to setOf("A", "B")),
                playedUnsaved = true,
            )
        assertEquals(
            record,
            decodeRecord(
                encodeRecord(record) + "garbage\nNew\tkind\tx\nCopying\tC\tNowhere\nAgreed\tD\n",
            ),
        )
    }
}

private class Countdown(
    private var left: Int,
    private val failure: Exception = Crash(),
) {
    fun step() {
        left--
        if (left == 0) {
            throw failure
        }
    }
}

/** [inner] and the folders in it, whose changes are counted together by [countdown]. */
private class DyingFolder(
    private val inner: Folder,
    private val countdown: Countdown,
) : Folder by inner {
    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? = inner.subfolder(name, create)?.let { DyingFolder(it, countdown) }

    override fun folders() = inner.folders().mapValues { DyingFolder(it.value, countdown) }

    override fun create(name: String) = countdown.step().let { inner.create(name) }

    override fun rename(
        entry: Entry,
        name: String,
    ) = countdown.step().let { inner.rename(entry, name) }

    override fun delete(entry: Entry) = countdown.step().let { inner.delete(entry) }

    override fun writeSynced(
        entry: Entry,
        bytes: ByteArray,
    ) = countdown.step().let { inner.writeSynced(entry, bytes) }
}

private class UndatedFolder(
    private val inner: Folder,
) : Folder by inner {
    override fun entries() = inner.entries().map { Entry(it.name, it.id) }

    override fun folders() = inner.folders().mapValues { UndatedFolder(it.value) }
}
