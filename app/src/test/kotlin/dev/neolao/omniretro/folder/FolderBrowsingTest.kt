package dev.neolao.omniretro.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FolderBrowsingTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val internal: File by lazy { File(tmp.root, "internal").apply { mkdirs() } }
    private val volumes by lazy { listOf(StorageVolume("primary", "Internal storage", internal)) }
    private val documents by lazy { DirectoryDocuments(volumes) }

    @Test
    fun `waits while the volumes are not loaded, even for a saved folder`() {
        assertEquals(BrowserPlace.LoadingVolumes, browserPlace(null, "primary:Games"))
        assertEquals(BrowserPlace.LoadingVolumes, browserPlace(null, null))
    }

    @Test
    fun `shows the volumes when no folder is open`() {
        assertEquals(BrowserPlace.Volumes, browserPlace(volumes, null))
    }

    @Test
    fun `falls back to the volumes when the saved folder is on a volume that is gone`() {
        assertEquals(BrowserPlace.Volumes, browserPlace(volumes, "1234-5678:Games"))
        assertEquals(BrowserPlace.Volumes, browserPlace(volumes, "garbage"))
    }

    @Test
    fun `opens a saved folder of a loaded volume with its path`() {
        val place = browserPlace(volumes, "primary:Games/ROMs") as BrowserPlace.Folder
        assertEquals("primary:Games/ROMs", place.id)
        assertEquals("Internal storage/Games/ROMs", place.path)
    }

    @Test
    fun `gives the same place for the same folder, so the browser does not list it again`() {
        assertEquals(browserPlace(volumes, "primary:Games"), browserPlace(volumes, "primary:Games"))
    }

    @Test
    fun `lists only the folders to browse`() {
        File(internal, "Zed").mkdirs()
        File(internal, "alpha").mkdirs()
        File(internal, ".hidden").mkdirs()
        File(internal, "file.txt").writeText("x")
        val listing = listingOf(documents, "primary:") as Listing.Folders
        assertEquals(listOf("alpha", "Zed"), listing.folders.map { it.name })
    }

    @Test
    fun `lists an empty folder as no folder`() {
        File(internal, "Empty").mkdirs()
        assertTrue((listingOf(documents, "primary:Empty") as Listing.Folders).folders.isEmpty())
    }

    @Test
    fun `reports a folder that vanished or is not a folder as unreadable`() {
        File(internal, "plain.txt").writeText("x")
        assertEquals(Listing.Unreadable, listingOf(documents, "primary:ghost"))
        assertEquals(Listing.Unreadable, listingOf(documents, "primary:plain.txt"))
    }
}
