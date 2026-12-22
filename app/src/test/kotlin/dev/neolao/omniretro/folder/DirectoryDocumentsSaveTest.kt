package dev.neolao.omniretro.folder

import android.provider.DocumentsContract
import dev.neolao.omniretro.save.SaveRead
import dev.neolao.omniretro.save.SaveWrite
import dev.neolao.omniretro.save.probeFolder
import dev.neolao.omniretro.save.readSave
import dev.neolao.omniretro.save.writeSave
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream

/** The calls of the documents provider, answered by [DirectoryDocuments] the way the provider answers them. */
private class DirectoryStore(
    private val documents: DirectoryDocuments,
) : DocumentStore {
    override fun children(folderId: String): List<Document>? =
        try {
            documents.children(folderId).map { Document(it.id, it.name, it.isFolder, it.size, it.lastModified) }
        } catch (_: FileNotFoundException) {
            null
        }

    override fun displayName(id: String): String? = documents.documentOf(id).name

    override fun create(
        folderId: String,
        mime: String,
        name: String,
    ): String? =
        try {
            documents.create(folderId, name, mime == DocumentsContract.Document.MIME_TYPE_DIR)
        } catch (_: FileNotFoundException) {
            null
        }

    override fun rename(
        id: String,
        name: String,
    ): String? =
        try {
            documents.rename(id, name)
        } catch (_: FileNotFoundException) {
            null
        }

    override fun delete(id: String): Boolean =
        try {
            documents.delete(id)
            true
        } catch (_: FileNotFoundException) {
            false
        }

    override fun read(id: String): ByteArray? = documents.openableFile(id).readBytes()

    override fun open(id: String): InputStream? = documents.openableFile(id).inputStream()

    override fun writeSynced(
        id: String,
        bytes: ByteArray,
    ) {
        FileOutputStream(documents.openableFile(id)).use {
            it.write(bytes)
            it.fd.sync()
        }
    }
}

/** The crash-safe save protocol, run through the folder adapter of a picked tree over the directory model. */
class DirectoryDocumentsSaveTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val volume by lazy { File(tmp.root, "storage").apply { mkdirs() } }
    private val documents by lazy { DirectoryDocuments(listOf(StorageVolume("primary", "Internal", volume))) }

    private fun saves(): TreeFolder =
        TreeFolder(DirectoryStore(documents), "primary:Saves").also {
            File(volume, "Saves").mkdirs()
        }

    private fun filesOnDisk(): Set<String> = File(volume, "Saves").list()!!.toSet()

    @Test
    fun `writes a save, replaces it and reads the latest bytes, leaving no scratch file`() {
        val folder = saves()
        assertEquals(SaveWrite.Written, writeSave(folder, "game.srm", byteArrayOf(1, 1, 1)))
        assertEquals(SaveWrite.Written, writeSave(folder, "game.srm", byteArrayOf(2, 2)))
        assertArrayEquals(byteArrayOf(2, 2), (readSave(folder, "game.srm") as SaveRead.Loaded).bytes)
        assertEquals(setOf("game.srm"), filesOnDisk())
    }

    @Test
    fun `keeps a save whose name has spaces, accents, hash and percent`() {
        val folder = saves()
        val name = "Pokémon #3 100%.srm"
        assertEquals(SaveWrite.Written, writeSave(folder, name, byteArrayOf(9)))
        assertArrayEquals(byteArrayOf(9), (readSave(folder, name) as SaveRead.Loaded).bytes)
        assertTrue(File(volume, "Saves/$name").isFile)
    }

    @Test
    fun `passes the write probe and leaves nothing behind`() {
        assertTrue(probeFolder(saves()))
        assertEquals(emptySet<String>(), filesOnDisk())
    }

    @Test
    fun `reports a missing save as missing`() {
        assertEquals(SaveRead.Missing, readSave(saves(), "none.srm"))
    }
}
