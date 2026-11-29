package dev.neolao.omniretro.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** A provider over a map of documents, whose answers and failures the tests choose. */
private class FakeStore : DocumentStore {
    val names = linkedMapOf<String, String>()
    var failure: Exception? = null
    var nullAnswers = false
    var nameGivenOnCreate: ((String) -> String)? = null
    var nameGivenOnRename: ((String) -> String)? = null
    private var nextId = 1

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
        return names.map { Document(it.key, it.value, isFolder = false) }
    }

    override fun displayName(id: String): String? {
        check()
        return names[id]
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
        names[id] = nameGivenOnCreate?.invoke(name) ?: name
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
        names[id] = nameGivenOnRename?.invoke(name) ?: name
        return id
    }

    override fun delete(id: String): Boolean {
        check()
        return names.remove(id) != null
    }

    override fun read(id: String): ByteArray? {
        check()
        return null
    }

    override fun writeSynced(
        id: String,
        bytes: ByteArray,
    ) {
        check()
    }
}

class TreeFolderTest {
    private val store = FakeStore()
    private val folder = TreeFolder(store, "root")

    @Test
    fun `finds a file by its exact name and returns null for another`() {
        store.names["a"] = "game.srm"
        assertEquals("a", folder.find("game.srm")?.id)
        assertNull(folder.find("game.SRM"))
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
        assertTrue(store.names.isEmpty())
    }

    @Test
    fun `creates a document under the asked name`() {
        val entry = folder.create("game.srm")
        assertEquals("game.srm", store.names[entry.id])
    }

    @Test
    fun `rename returns the name the provider actually gave`() {
        store.names["a"] = "old.srm"
        store.nameGivenOnRename = { "$it (1)" }
        assertEquals("new.srm (1)", folder.rename(Entry("old.srm", "a"), "new.srm"))
    }

    @Test
    fun `rename returns the asked name when the provider keeps it`() {
        store.names["a"] = "old.srm"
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
            )
        for (failure in failures) {
            store.failure = failure
            for (call in listOf({ folder.find("a") }, { folder.create("a") }, { folder.delete(Entry("a", "x")) })) {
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
}
