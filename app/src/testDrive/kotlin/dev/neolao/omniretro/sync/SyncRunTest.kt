package dev.neolao.omniretro.sync

import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import dev.neolao.omniretro.save.SaveLock
import dev.neolao.omniretro.save.listBackups
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

private const val NOW = 1_800_000_000_000L

class SyncRunTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var saves: File
    private lateinit var backups: File
    private val drive = FakeRemote()
    private val record = SyncRecord()

    @Before
    fun prepare() {
        saves = temporary.newFolder("saves")
        backups = temporary.newFolder("backups")
    }

    private fun local(root: Folder = FileFolder(saves)) =
        LocalSaves(root, listOf("gba", "snes"), SaveLock(), now = { NOW }) { FileFolder(backups).subfolder(it, true)!! }

    private fun sync(
        game: GameFiles? = null,
        root: Folder = FileFolder(saves),
        stopped: () -> Boolean = { false },
    ): SyncReport = runBlocking { runSync(drive, local(root), record, game, stopped) }

    private fun write(
        path: String,
        content: String,
        modified: Long = NOW,
    ) {
        val file = File(saves, path)
        file.parentFile!!.mkdirs()
        file.writeText(content)
        file.setLastModified(modified)
    }

    private fun read(path: String) = File(saves, path).readText()

    @Test
    fun `sends the saves and states of this device and fetches those of Drive`() {
        write("gba/Zelda.srm", "here")
        write("gba/Zelda.slot1.omstate", "state")
        drive.put("snes", "Mario.srm", "there", NOW)

        val report = sync()

        assertEquals("here", drive.text("gba", "Zelda.srm"))
        assertEquals("state", drive.text("gba", "Zelda.slot1.omstate"))
        assertEquals("there", read("snes/Mario.srm"))
        assertEquals(emptyList<SavePath>(), report.conflicts + report.failed)
    }

    @Test
    fun `sends only saves and states, never scratch files, conflict copies or empty files`() {
        write("gba/.syncthing.omniretro-1234.tmp", "x")
        write("gba/Zelda.sync-conflict-20261222-101010.srm", "x")
        write("gba/notes.txt", "x")
        write("gba/Empty.srm", "")
        write("other/Zelda.srm", "x")

        sync()

        assertEquals(0, drive.files.size)
    }

    @Test
    fun `moves nothing at the second sync`() {
        write("gba/Zelda.srm", "here")
        drive.put("snes", "Mario.srm", "there", NOW)
        sync()
        drive.transfers = 0

        sync()

        assertEquals(0, drive.transfers)
    }

    @Test
    fun `fetches a newer save and keeps the one it replaces as a previous save`() {
        write("gba/Zelda.srm", "old")
        sync()
        drive.put("gba", "Zelda.srm", "new", NOW + 1000)

        val report = sync()

        assertEquals("new", read("gba/Zelda.srm"))
        assertEquals(listOf("old"), previousSaves("Zelda.srm"))
        assertEquals(emptyList<SavePath>(), report.conflicts)
    }

    @Test
    fun `keeps the most recent save when both sides changed, and the older one as a previous save`() {
        write("gba/Zelda.srm", "base")
        sync()
        write("gba/Zelda.srm", "here", modified = NOW + 5000)
        drive.put("gba", "Zelda.srm", "there", NOW + 1000)

        val report = sync()

        assertEquals("here", read("gba/Zelda.srm"))
        assertEquals("here", drive.text("gba", "Zelda.srm"))
        assertEquals(listOf("there"), previousSaves("Zelda.srm"))
        assertEquals(listOf(SavePath("gba", "Zelda.srm")), report.conflicts)
    }

    @Test
    fun `keeps the save of Drive when it is the most recent, and the local one as a previous save`() {
        write("gba/Zelda.srm", "here", modified = NOW)
        drive.put("gba", "Zelda.srm", "there", NOW + 1000)

        val report = sync()

        assertEquals("there", read("gba/Zelda.srm"))
        assertEquals("there", drive.text("gba", "Zelda.srm"))
        assertEquals(listOf("here"), previousSaves("Zelda.srm"))
        assertEquals(listOf(SavePath("gba", "Zelda.srm")), report.conflicts)
    }

    @Test
    fun `keeps the losing save state as a conflict copy that is never synced`() {
        write("gba/Zelda.auto.omstate", "here", modified = NOW)
        drive.put("gba", "Zelda.auto.omstate", "there", NOW + 1000)

        sync()
        sync()

        assertEquals("there", read("gba/Zelda.auto.omstate"))
        assertEquals("here", read("gba/Zelda.auto.sync-conflict-20270115-080000.omstate"))
        assertEquals(1, drive.files.size)
    }

    @Test
    fun `overwrites neither side when the losing save cannot be kept`() {
        write("gba/Zelda.srm", "here", modified = NOW)
        drive.put("gba", "Zelda.srm", "there", NOW + 1000)
        backups.deleteRecursively()
        backups.writeText("not a folder")

        val report = sync()

        assertEquals("here", read("gba/Zelda.srm"))
        assertEquals("there", drive.text("gba", "Zelda.srm"))
        assertEquals(listOf(SavePath("gba", "Zelda.srm")), report.failed)
    }

    @Test
    fun `never replaces a save written while the newer one was downloading`() {
        write("gba/Zelda.srm", "old")
        sync()
        drive.put("gba", "Zelda.srm", "new", NOW + 1000)
        drive.onDownload = { write("gba/Zelda.srm", "played meanwhile", modified = NOW + 2000) }

        sync()

        assertEquals("played meanwhile", read("gba/Zelda.srm"))
        assertEquals("new", drive.text("gba", "Zelda.srm"))
    }

    @Test
    fun `refuses a damaged download`() {
        write("gba/Zelda.srm", "old")
        sync()
        drive.put("gba", "Zelda.srm", "new", NOW + 1000)
        drive.damaged = true

        assertEquals(DriveProblem.DriveError, assertThrows(DriveException::class.java) { sync() }.problem)
        assertEquals("old", read("gba/Zelda.srm"))
    }

    @Test
    fun `changes no local save when Drive cannot be reached, and remembers what was synced before the failure`() {
        write("gba/A.srm", "a")
        write("gba/B.srm", "b")
        drive.failAfter = 1

        assertThrows(IOException::class.java) { sync() }

        assertEquals("a", read("gba/A.srm"))
        assertEquals("b", read("gba/B.srm"))
        assertEquals(setOf(SavePath("gba", "A.srm")), record.paths())
    }

    @Test
    fun `keeps nothing of the losing state once stopped`() {
        write("gba/Zelda.auto.omstate", "here", modified = NOW)
        drive.put("gba", "Zelda.auto.omstate", "there", NOW + 1000)
        var stop = false
        drive.onDownload = { stop = true }

        sync(stopped = { stop })

        assertEquals("here", read("gba/Zelda.auto.omstate"))
        assertEquals(setOf("Zelda.auto.omstate"), File(saves, "gba").list()!!.toSet())
    }

    @Test
    fun `finds the files of a game by the names the game writes`() {
        val game = GameFiles("gba", "Zelda")
        assertTrue(
            game.holds(
                SavePath(
                    "gba",
                    dev.neolao.omniretro.save
                        .saveFileName("Zelda", "gba"),
                ),
            ),
        )
        for (kind in listOf(
            dev.neolao.omniretro.state.StateKind.Auto,
            dev.neolao.omniretro.state.StateKind.Quick,
            dev.neolao.omniretro.state.StateKind
                .Slot(2),
        )) {
            assertTrue(
                game.holds(
                    SavePath(
                        "gba",
                        dev.neolao.omniretro.state
                            .stateFileName("Zelda", kind),
                    ),
                ),
            )
        }
        assertFalse(game.holds(SavePath("snes", "Zelda.srm")))
    }

    @Test
    fun `syncs only the files of the game that starts`() {
        write("gba/Zelda.srm", "z")
        write("gba/Zelda.auto.omstate", "s")
        write("gba/Zelda II.srm", "other")
        write("snes/Zelda.srm", "other")

        sync(GameFiles("gba", "Zelda"))

        assertEquals(
            setOf("gba/Zelda.srm", "gba/Zelda.auto.omstate"),
            drive.files.map { "${it.system}/${it.name}" }.toSet(),
        )
    }

    @Test
    fun `does not bring back a state deleted on this device`() {
        write("gba/Zelda.slot1.omstate", "s")
        sync()
        File(saves, "gba/Zelda.slot1.omstate").delete()

        sync()

        assertFalse(File(saves, "gba/Zelda.slot1.omstate").exists())
        assertEquals("s", drive.text("gba", "Zelda.slot1.omstate"))
    }

    @Test
    fun `stops before the next file once asked to`() {
        write("gba/A.srm", "a")
        write("gba/B.srm", "b")

        val report = sync(stopped = { drive.files.isNotEmpty() })

        assertEquals(1, drive.files.size)
        assertFalse(report.complete)
    }

    @Test
    fun `writes nothing on this device when stopped during a download`() {
        var stop = false
        drive.put("gba", "Zelda.srm", "new", NOW)
        drive.onDownload = { stop = true }

        sync(stopped = { stop })

        assertFalse(File(saves, "gba/Zelda.srm").exists())
        assertNull(record.known(SavePath("gba", "Zelda.srm")))
    }

    @Test
    fun `reports a save it cannot read and goes on with the others`() {
        write("gba/A.srm", "a")
        write("gba/B.srm", "b")

        val report = sync(root = UnreadableFile(FileFolder(saves), "A.srm"))

        assertEquals(listOf(SavePath("gba", "A.srm")), report.failed)
        assertEquals("b", drive.text("gba", "B.srm"))
    }

    @Test
    fun `the record survives being written and read, and a garbled one is empty`() {
        write("gba/Zelda.srm", "here")
        sync()

        val again = decodeSyncRecord(encodeSyncRecord("folder", record), "folder")
        assertArrayEquals(record.paths().toTypedArray(), again.paths().toTypedArray())
        assertEquals(record.known(SavePath("gba", "Zelda.srm")), again.known(SavePath("gba", "Zelda.srm")))
        assertTrue(decodeSyncRecord("{oops", "folder").paths().isEmpty())
    }

    @Test
    fun `the record of another save folder is not used`() {
        write("gba/Zelda.srm", "here")
        sync()

        assertTrue(decodeSyncRecord(encodeSyncRecord("folder", record), "other").paths().isEmpty())
    }

    private fun previousSaves(name: String): List<String> {
        val folder = FileFolder(File(backups, "gba"))
        return listBackups(folder, name).map { folder.read(folder.find(it.name)!!).decodeToString() }
    }
}

private class UnreadableFile(
    private val inner: Folder,
    private val broken: String,
) : Folder by inner {
    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? = inner.subfolder(name, create)?.let { UnreadableFile(it, broken) }

    override fun read(entry: Entry): ByteArray {
        if (entry.name == broken) {
            throw IOException("Broken")
        }
        return inner.read(entry)
    }
}

private class FakeRemote : RemoteSaves {
    val files = mutableListOf<RemoteFile>()
    private val contents = mutableMapOf<String, ByteArray>()
    var transfers = 0
    var failAfter = Int.MAX_VALUE
    var damaged = false
    var onDownload: () -> Unit = {}

    fun put(
        system: String,
        name: String,
        text: String,
        modified: Long,
    ) {
        store(system, name, text.toByteArray(), modified)
    }

    fun text(
        system: String,
        name: String,
    ): String? =
        files
            .firstOrNull {
                it.system == system && it.name == name
            }?.let { contents.getValue(it.id).decodeToString() }

    private fun store(
        system: String,
        name: String,
        bytes: ByteArray,
        modified: Long,
    ) {
        files.removeAll { it.system == system && it.name == name }
        val id = "$system/$name"
        files.add(RemoteFile(id, system, name, md5Of(bytes), modified))
        contents[id] = bytes
    }

    private fun transfer() {
        if (transfers >= failAfter) {
            throw IOException("No network")
        }
        transfers++
    }

    override fun list(): List<RemoteFile> = files.toList()

    override fun download(file: RemoteFile): ByteArray {
        transfer()
        onDownload()
        if (damaged) {
            return byteArrayOf(0)
        }
        return contents.getValue(file.id)
    }

    override fun upload(
        path: SavePath,
        bytes: ByteArray,
        modified: Long?,
        replaced: RemoteFile?,
    ) {
        transfer()
        store(path.system, path.name, bytes, modified ?: NOW)
    }
}
