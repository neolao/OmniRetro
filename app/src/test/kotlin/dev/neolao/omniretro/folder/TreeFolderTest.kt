package dev.neolao.omniretro.folder

import android.provider.DocumentsContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

private class Node(
    var parent: String,
    var name: String,
    val isFolder: Boolean,
    var bytes: ByteArray = ByteArray(0),
    val lastModified: Long = 0,
)

/** A provider over a small tree of documents, whose answers and failures the tests choose. */
private class FakeStore : DocumentStore {
    val nodes = linkedMapOf<String, Node>()
    var failure: Exception? = null
    var nullAnswers = false
    var nameGivenOnCreate: ((String) -> String)? = null
    var nameGivenOnRename: ((String) -> String)? = null
    private var nextId = 1

    fun add(
        id: String,
        name: String,
        parent: String = "root",
        isFolder: Boolean = false,
        bytes: ByteArray = ByteArray(0),
        lastModified: Long = 0,
    ) {
        nodes[id] = Node(parent, name, isFolder, bytes, lastModified)
    }

    private fun check() {
        val failure = failure
        if (failure != null) {
            throw failure
        }
    }

    override fun children(folderId: String): List<Document>? {
        check()
        if (nullAnswers) {
            return null
        }
        return nodes
            .filter {
                it.value.parent == folderId
            }.map { Document(it.key, it.value.name, it.value.isFolder, lastModified = it.value.lastModified) }
    }

    override fun displayName(id: String): String? {
        check()
        return nodes[id]?.name
    }

    override fun create(
        folderId: String,
        mime: String,
        name: String,
    ): String? {
        check()
        if (nullAnswers) {
            return null
        }
        val id = "doc${nextId++}"
        val isFolder = mime == DocumentsContract.Document.MIME_TYPE_DIR
        nodes[id] = Node(folderId, nameGivenOnCreate?.invoke(name) ?: name, isFolder)
        return id
    }

    override fun rename(
        id: String,
        name: String,
    ): String? {
        check()
        if (nullAnswers) {
            return null
        }
        nodes.getValue(id).name = nameGivenOnRename?.invoke(name) ?: name
        return id
    }

    override fun delete(id: String): Boolean {
        check()
        return nodes.remove(id) != null
    }

    override fun read(id: String): ByteArray? {
        check()
        return nodes[id]?.bytes
    }

    override fun writeSynced(
        id: String,
        bytes: ByteArray,
    ) {
        check()
        nodes.getValue(id).bytes = bytes
    }

    override fun open(id: String): InputStream? {
        check()
        return nodes[id]?.let { ByteArrayInputStream(it.bytes) }
    }
}

class TreeFolderTest {
    private val store = FakeStore()
    private val folder = TreeFolder(store, "root")

    @Test
    fun `finds a file by its exact name and returns null for another`() {
        store.add("a", "game.srm")
        assertEquals("a", folder.find("game.srm")?.id)
        assertNull(folder.find("game.SRM"))
    }

    @Test
    fun `find gives the modification time, null when the provider does not say`() {
        store.add("a", "known.srm", lastModified = 1_700_000_000_000L)
        store.add("b", "unknown.srm")
        assertEquals(1_700_000_000_000L, folder.find("known.srm")?.modified)
        assertNull(folder.find("unknown.srm")?.modified)
    }

    @Test
    fun `a document created under another name is deleted and the creation fails`() {
        store.nameGivenOnCreate = { "$it (1)" }
        try {
            folder.create("game.srm")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("game.srm (1)"))
        }
        assertTrue(store.nodes.isEmpty())
    }

    @Test
    fun `creates a document under the asked name`() {
        val entry = folder.create("game.srm")
        assertEquals("game.srm", store.nodes[entry.id]?.name)
    }

    @Test
    fun `rename returns the name the provider actually gave`() {
        store.add("a", "old.srm")
        store.nameGivenOnRename = { "$it (1)" }
        assertEquals("new.srm (1)", folder.rename(Entry("old.srm", "a"), "new.srm"))
    }

    @Test
    fun `rename returns the asked name when the provider keeps it`() {
        store.add("a", "old.srm")
        assertEquals("new.srm", folder.rename(Entry("old.srm", "a"), "new.srm"))
    }

    @Test
    fun `every provider failure surfaces as an IOException with its cause`() {
        val failures =
            listOf(
                SecurityException("revoked"),
                IllegalArgumentException("bad uri"),
                IllegalStateException("provider died"),
                UnsupportedOperationException("no rename"),
                NullPointerException("provider bug"),
                RuntimeException("anything else"),
            )
        for (failure in failures) {
            store.failure = failure
            val calls =
                listOf<() -> Any?>(
                    { folder.find("a") },
                    { folder.create("a") },
                    { folder.delete(Entry("a", "x")) },
                    { folder.rename(Entry("a", "x"), "b") },
                    { folder.names() },
                    { folder.read(Entry("a", "x")) },
                    { folder.writeSynced(Entry("a", "x"), byteArrayOf(1)) },
                    { folder.subfolder("a", create = true) },
                    { folder.displayName() },
                )
            for (call in calls) {
                try {
                    call()
                    fail("expected an IOException for $failure")
                } catch (expected: IOException) {
                    assertSame(failure, expected.cause)
                }
            }
        }
    }

    @Test
    fun `a listing the provider cannot answer is an IOException`() {
        store.nullAnswers = true
        try {
            folder.names()
            fail("expected an IOException")
        } catch (expected: IOException) {
            // the listing must never look empty
        }
    }

    @Test
    fun `a creation or rename the provider refuses is an IOException`() {
        store.nullAnswers = true
        for (call in listOf({ folder.create("a") }, { folder.rename(Entry("a", "x"), "b") })) {
            try {
                call()
                fail("expected an IOException")
            } catch (expected: IOException) {
                // refused
            }
        }
    }

    @Test
    fun `delete of a document that is gone is an IOException`() {
        try {
            folder.delete(Entry("a", "missing"))
            fail("expected an IOException")
        } catch (expected: IOException) {
            // not deleted
        }
    }

    @Test
    fun `subfolder returns an existing folder of that name`() {
        store.add("sub", "gba", isFolder = true)
        store.add("file", "other.srm")
        val sub = folder.subfolder("gba", create = false)
        store.add("inner", "a.srm", parent = "sub")
        assertEquals("inner", sub?.find("a.srm")?.id)
        assertNull(sub?.find("other.srm"))
    }

    @Test
    fun `subfolder refuses a file of that name`() {
        store.add("file", "gba")
        try {
            folder.subfolder("gba", create = true)
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("not a folder"))
        }
    }

    @Test
    fun `subfolder creates a folder when asked and checks its name`() {
        val sub = folder.subfolder("gba", create = true)
        assertTrue(sub != null)
        val created = store.nodes.values.single()
        assertEquals("gba", created.name)
        assertTrue(created.isFolder)
        store.nameGivenOnCreate = { "$it (1)" }
        try {
            folder.subfolder("snes", create = true)
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("snes (1)"))
        }
    }

    @Test
    fun `subfolder returns null when absent and not asked to create`() {
        assertNull(folder.subfolder("gba", create = false))
        assertTrue(store.nodes.isEmpty())
    }

    @Test
    fun `names lists the files of this folder only, not folders`() {
        store.add("f1", "a.srm")
        store.add("d1", "gba", isFolder = true)
        store.add("f2", "b.srm", parent = "d1")
        assertEquals(listOf("a.srm"), folder.names())
        assertEquals(listOf("a.srm"), folder.entries().map { it.name })
        assertEquals(listOf("b.srm"), folder.folders().getValue("gba").names())
    }

    @Test
    fun `read returns the bytes writeSynced wrote`() {
        val entry = folder.create("game.srm")
        folder.writeSynced(entry, byteArrayOf(4, 5, 6))
        assertTrue(byteArrayOf(4, 5, 6).contentEquals(folder.read(entry)))
    }

    @Test
    fun `reading a document the provider cannot open is an IOException`() {
        try {
            folder.read(Entry("a", "missing"))
            fail("expected an IOException")
        } catch (expected: IOException) {
            // not readable
        }
    }

    @Test
    fun `displayName gives the name of this folder`() {
        store.add("root", "Saves", parent = "")
        assertEquals("Saves", folder.displayName())
    }
}
