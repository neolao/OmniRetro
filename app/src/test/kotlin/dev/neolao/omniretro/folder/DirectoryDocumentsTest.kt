package dev.neolao.omniretro.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileNotFoundException
import java.nio.file.Files

class DirectoryDocumentsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val internal: File by lazy { File(tmp.root, "internal").apply { mkdirs() } }
    private val card: File by lazy { File(tmp.root, "1234-5678").apply { mkdirs() } }
    private val documents by lazy {
        DirectoryDocuments(
            listOf(
                StorageVolume("primary", "Internal storage", internal),
                StorageVolume("1234-5678", "SD card", card),
            ),
        )
    }

    private fun folder(path: String): File = File(internal, path).apply { mkdirs() }

    private fun refused(block: () -> Unit) {
        try {
            block()
        } catch (_: FileNotFoundException) {
            return
        }
        throw AssertionError("expected a FileNotFoundException")
    }

    @Test
    fun `lists files and folders with their ids, names, kinds and sizes`() {
        val games = folder("Games")
        File(games, "sonic.md").writeBytes(ByteArray(7))
        folder("Games/Saves")
        val children = documents.children("primary:Games").sortedBy { it.name }
        assertEquals(listOf("Saves", "sonic.md"), children.map { it.name })
        assertEquals(listOf("primary:Games/Saves", "primary:Games/sonic.md"), children.map { it.id })
        assertEquals(listOf(true, false), children.map { it.isFolder })
        assertEquals(7L, children.last().size)
    }

    @Test
    fun `lists the files that start with a dot`() {
        val saves = folder("Saves")
        File(saves, ".syncthing.omniretro-0a1b2c3d.tmp").writeText("x")
        assertEquals(listOf(".syncthing.omniretro-0a1b2c3d.tmp"), documents.children("primary:Saves").map { it.name })
    }

    @Test
    fun `lists the root of a volume`() {
        folder("Games")
        assertEquals(listOf("primary:Games"), documents.children("primary:").map { it.id })
        assertEquals(emptyList<String>(), documents.children("1234-5678:").map { it.id })
    }

    @Test
    fun `names with spaces, accents, hash and percent survive a create and a listing`() {
        val names = listOf("Pokémon Émeraude #1.gba", "100% Sonic.md", "a b  c.srm", "日本.nes")
        for (name in names) {
            val id = documents.create("primary:", name, isFolder = false)
            assertEquals("primary:$name", id)
            assertEquals(name, documents.fileOf(id).name)
        }
        assertEquals(names.sorted(), documents.children("primary:").map { it.name }.sorted())
    }

    @Test
    fun `refuses ids that climb out with dot dot or hide empty segments`() {
        File(tmp.root, "secret.txt").writeText("s")
        val ids =
            listOf(
                "primary:..",
                "primary:../secret.txt",
                "primary:a/../../secret.txt",
                "primary:./a",
                "primary:a//b",
                "primary:/etc",
            )
        for (id in ids) {
            refused { documents.fileOf(id) }
        }
    }

    @Test
    fun `refuses an id without a known volume`() {
        for (id in listOf("", "primary", "other:Games", ":Games")) {
            refused { documents.fileOf(id) }
        }
    }

    @Test
    fun `refuses a symbolic link that leaves the volume, even to a sibling that shares its name prefix`() {
        val sibling = File(tmp.root, "internal-evil").apply { mkdirs() }
        File(sibling, "loot.txt").writeText("x")
        Files.createSymbolicLink(File(internal, "link").toPath(), sibling.toPath())
        refused { documents.fileOf("primary:link") }
        refused { documents.fileOf("primary:link/loot.txt") }
        refused { documents.children("primary:link") }
    }

    @Test
    fun `follows a symbolic link that stays inside the volume`() {
        File(folder("Real"), "game.nes").writeText("x")
        Files.createSymbolicLink(File(internal, "Alias").toPath(), File(internal, "Real").toPath())
        assertEquals(listOf("game.nes"), documents.children("primary:Alias").map { it.name })
    }

    @Test
    fun `creates a folder and a file and refuses a name that is taken, leaving it untouched`() {
        val saves = documents.create("primary:", "Saves", isFolder = true)
        assertTrue(File(internal, "Saves").isDirectory)
        val file = documents.create(saves, "a.srm", isFolder = false)
        documents.fileOf(file).writeText("kept")
        refused { documents.create(saves, "a.srm", isFolder = false) }
        refused { documents.create("primary:", "Saves", isFolder = true) }
        refused { documents.create("primary:", "Saves", isFolder = false) }
        assertEquals("kept", documents.fileOf(file).readText())
    }

    @Test
    fun `refuses to create under a folder that is gone or is a file`() {
        File(internal, "plain.txt").writeText("x")
        refused { documents.create("primary:missing", "a", isFolder = false) }
        refused { documents.create("primary:plain.txt", "a", isFolder = false) }
    }

    @Test
    fun `refuses names that are paths or dots`() {
        for (name in listOf("", ".", "..", "a/b", "../a", "a\u0000b")) {
            refused { documents.create("primary:", name, isFolder = false) }
        }
        assertEquals(0, internal.list()!!.size)
    }

    @Test
    fun `renames a file and gives its new id`() {
        File(folder("Saves"), "a.tmp").writeText("data")
        val renamed = documents.rename("primary:Saves/a.tmp", "a.new")
        assertEquals("primary:Saves/a.new", renamed)
        assertFalse(File(internal, "Saves/a.tmp").exists())
        assertEquals("data", File(internal, "Saves/a.new").readText())
    }

    @Test
    fun `never replaces a name already taken when renaming`() {
        val saves = folder("Saves")
        File(saves, "a.srm").writeText("old")
        File(saves, "a.new").writeText("new")
        refused { documents.rename("primary:Saves/a.new", "a.srm") }
        assertEquals("old", File(saves, "a.srm").readText())
        assertEquals("new", File(saves, "a.new").readText())
    }

    @Test
    fun `never replaces a dangling symbolic link when renaming`() {
        val saves = folder("Saves")
        File(saves, "a.new").writeText("new")
        Files.createSymbolicLink(File(saves, "a.srm").toPath(), File(saves, "nowhere").toPath())
        refused { documents.rename("primary:Saves/a.new", "a.srm") }
        assertTrue(File(saves, "a.new").exists())
        assertTrue(Files.isSymbolicLink(File(saves, "a.srm").toPath()))
    }

    @Test
    fun `refuses to rename a volume root, a missing document or to a path`() {
        folder("Saves")
        refused { documents.rename("primary:", "x") }
        refused { documents.rename("primary:ghost", "x") }
        refused { documents.rename("primary:Saves", "a/b") }
    }

    @Test
    fun `deletes a file and an empty folder and refuses a root or a folder with content`() {
        File(folder("Saves"), "a.srm").writeText("x")
        folder("Empty")
        documents.delete("primary:Saves/a.srm")
        documents.delete("primary:Empty")
        assertFalse(File(internal, "Saves/a.srm").exists())
        assertFalse(File(internal, "Empty").exists())
        File(folder("Full"), "b").writeText("x")
        refused { documents.delete("primary:Full") }
        refused { documents.delete("primary:") }
        refused { documents.delete("primary:ghost") }
        assertTrue(File(internal, "Full/b").exists())
    }

    @Test
    fun `refuses to list a folder that is gone or is a file`() {
        File(internal, "plain.txt").writeText("x")
        refused { documents.children("primary:ghost") }
        refused { documents.children("primary:plain.txt") }
    }

    @Test
    fun `refuses to list a folder the process cannot read`() {
        val locked = folder("Locked")
        locked.setReadable(false)
        Assume.assumeFalse("running as a user that ignores permissions", locked.canRead())
        try {
            refused { documents.children("primary:Locked") }
        } finally {
            locked.setReadable(true)
        }
    }

    @Test
    fun `opens only an existing regular file`() {
        File(internal, "a.srm").writeText("x")
        folder("Dir")
        assertEquals(File(internal.canonicalFile, "a.srm"), documents.openableFile("primary:a.srm"))
        refused { documents.openableFile("primary:Dir") }
        refused { documents.openableFile("primary:ghost") }
    }

    @Test
    fun `knows a descendant from a sibling that shares a name prefix`() {
        folder("ab/c")
        folder("abc")
        assertTrue(documents.isSameOrDescendant("primary:ab", "primary:ab/c"))
        assertTrue(documents.isSameOrDescendant("primary:", "primary:ab/c"))
        assertTrue(documents.isSameOrDescendant("primary:ab", "primary:ab"))
        assertFalse(documents.isSameOrDescendant("primary:ab", "primary:abc"))
        assertFalse(documents.isSameOrDescendant("primary:ab/c", "primary:ab"))
        assertFalse(documents.isSameOrDescendant("primary:ab", "1234-5678:ab/c"))
    }

    @Test
    fun `knows no child behind a dot dot or a link that leaves the volume`() {
        val outside = File(tmp.root, "outside").apply { mkdirs() }
        Files.createSymbolicLink(File(internal, "link").toPath(), outside.toPath())
        folder("ab")
        assertFalse(documents.isSameOrDescendant("primary:ab", "primary:ab/../../x"))
        assertFalse(documents.isSameOrDescendant("primary:", "primary:link"))
    }

    @Test
    fun `describes a volume root by its title and a folder by its file name`() {
        File(folder("Games/Mega Drive"), "a.md").writeBytes(ByteArray(3))
        val root = documents.documentOf("primary:")
        assertEquals("Internal storage", root.name)
        assertTrue(root.isFolder)
        assertEquals("SD card", documents.documentOf("1234-5678:").name)
        val folder = documents.documentOf("primary:Games/Mega Drive")
        assertEquals("Mega Drive", folder.name)
        assertEquals("primary:Games/Mega Drive", folder.id)
        val file = documents.documentOf("primary:Games/Mega Drive/a.md")
        assertEquals(3L, file.size)
        assertFalse(file.isFolder)
    }

    @Test
    fun `refuses to describe a document that is gone, a folder deleted or renamed outside the app`() {
        folder("Games")
        refused { documents.documentOf("primary:ghost") }
        refused { documents.documentOf("primary:Games/ghost") }
        File(internal, "Games").renameTo(File(internal, "Renamed"))
        refused { documents.documentOf("primary:Games") }
    }

    @Test
    fun `shows the path as the volume title then the folders`() {
        val volumes =
            listOf(StorageVolume("primary", "Internal storage", internal), StorageVolume("1234-5678", "SD card", card))
        assertEquals("Internal storage", pathLabelOf("primary:", volumes))
        assertEquals("SD card/Games/ROMs", pathLabelOf("1234-5678:Games/ROMs", volumes))
        assertNull(pathLabelOf("9999-9999:Games", volumes))
        assertNull(pathLabelOf("nocolon", volumes))
    }

    @Test
    fun `serves the other volumes when one volume path cannot be resolved`() {
        val broken = StorageVolume("bad", "Bad", File("a\u0000b"))
        val served = DirectoryDocuments(listOf(broken, StorageVolume("primary", "Internal storage", internal)))
        folder("Games")
        assertEquals(listOf("primary:Games"), served.children("primary:").map { it.id })
        refused { served.fileOf("bad:") }
    }

    @Test
    fun `builds the id of a volume root`() {
        assertEquals("1234-5678:", rootIdOf("1234-5678"))
    }

    @Test
    fun `goes up one folder, then to the volume root, then to the list of volumes`() {
        assertEquals("primary:Games", parentIdOf("primary:Games/ROMs"))
        assertEquals("primary:", parentIdOf("primary:Games"))
        assertNull(parentIdOf("primary:"))
    }

    @Test
    fun `offers only folders, without dot folders, sorted ignoring case`() {
        val children =
            listOf(
                DocumentChild("a", "zelda", true, 0, 0),
                DocumentChild("b", "Alpha", true, 0, 0),
                DocumentChild("c", "readme.txt", false, 0, 0),
                DocumentChild("d", ".thumbnails", true, 0, 0),
                DocumentChild("e", "beta", true, 0, 0),
            )
        assertEquals(listOf("Alpha", "beta", "zelda"), browsableFolders(children).map { it.name })
    }

    @Test
    fun `offers no folder for an empty listing`() {
        assertEquals(emptyList<DocumentChild>(), browsableFolders(emptyList()))
    }

    @Test
    fun `finds the primary volume and the removable ones from the app directories`() {
        val primary = File("/storage/emulated/0")
        val appDirs =
            listOf(
                File("/storage/emulated/0/Android/data/dev.neolao.omniretro/files"),
                File("/storage/1234-5678/Android/data/dev.neolao.omniretro/files"),
                null,
                File("/storage/ABCD-EF01/Android/data/dev.neolao.omniretro/files"),
            )
        val volumes = volumesOf(primary, appDirs, "Internal", { "Card $it" })
        assertEquals(listOf("primary", "1234-5678", "ABCD-EF01"), volumes.map { it.id })
        assertEquals(listOf("Internal", "Card 1234-5678", "Card ABCD-EF01"), volumes.map { it.title })
        assertEquals(File("/storage/1234-5678"), volumes[1].root)
    }

    @Test
    fun `ignores an app directory outside Android data and a repeated volume`() {
        val appDirs =
            listOf(
                File("/storage/1234-5678/somewhere/else"),
                File("/storage/1234-5678/Android/data/x/files"),
                File("/storage/1234-5678/Android/data/x/cache"),
            )
        val volumes = volumesOf(File("/storage/emulated/0"), appDirs, "Internal", { it })
        assertEquals(listOf("primary", "1234-5678"), volumes.map { it.id })
    }
}
