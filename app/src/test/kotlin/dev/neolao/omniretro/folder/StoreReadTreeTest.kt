package dev.neolao.omniretro.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

private class ReadStore : DocumentStore {
    var listing: List<Document>? = emptyList()
    var content: ByteArray? = null
    var failure: RuntimeException? = null
    val listed = mutableListOf<String>()

    override fun children(folderId: String): List<Document>? {
        listed += folderId
        failure?.let { throw it }
        return listing
    }

    override fun open(id: String): InputStream? {
        failure?.let { throw it }
        return content?.let { ByteArrayInputStream(it) }
    }

    override fun displayName(id: String): String? = null

    override fun create(
        folderId: String,
        mime: String,
        name: String,
    ): String? = null

    override fun rename(
        id: String,
        name: String,
    ): String? = null

    override fun delete(id: String): Boolean = false

    override fun read(id: String): ByteArray? = null

    override fun writeSynced(
        id: String,
        bytes: ByteArray,
    ) = Unit
}

class StoreReadTreeTest {
    private val store = ReadStore()
    private val tree = StoreReadTree(store, "primary:roms")

    @Test
    fun `lists the children of a folder with their size and date`() {
        store.listing =
            listOf(
                Document("primary:roms/a.gba", "a.gba", false, 1234L, 1700000000000L),
                Document("primary:roms/sub", "sub", true),
            )
        val nodes = tree.children("primary:roms")
        assertEquals(listOf("primary:roms"), store.listed)
        assertEquals(listOf("a.gba", "sub"), nodes.map { it.name })
        assertEquals(listOf("primary:roms/a.gba", "primary:roms/sub"), nodes.map { it.id })
        assertEquals(listOf(false, true), nodes.map { it.isFolder })
        assertEquals(1234L, nodes[0].size)
        assertEquals(1700000000000L, nodes[0].lastModified)
        assertEquals(0L, nodes[1].size)
        assertEquals(0L, nodes[1].lastModified)
    }

    @Test
    fun `exposes the picked folder as its root`() {
        assertEquals("primary:roms", tree.rootId)
    }

    @Test
    fun `opens a file and gives its bytes`() {
        store.content = byteArrayOf(1, 2, 3)
        assertEquals(listOf<Byte>(1, 2, 3), tree.open("x").use { it.readBytes() }.toList())
    }

    @Test
    fun `a revoked permission when listing is an IOException`() {
        store.failure = SecurityException("revoked")
        try {
            tree.children("primary:roms")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.cause is SecurityException)
        }
    }

    @Test
    fun `a deleted folder when listing is an IOException`() {
        store.failure = IllegalArgumentException("gone")
        try {
            tree.children("primary:roms")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.cause is IllegalArgumentException)
        }
    }

    @Test
    fun `a provider that refuses to list is an IOException`() {
        store.listing = null
        try {
            tree.children("primary:roms")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertFalse(expected.message.isNullOrEmpty())
        }
    }

    @Test
    fun `a provider that gives no stream is an IOException`() {
        store.content = null
        try {
            tree.open("x")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("x"))
        }
    }

    @Test
    fun `a provider failure when opening is an IOException`() {
        store.failure = SecurityException("revoked")
        try {
            tree.open("x")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertTrue(expected.cause is SecurityException)
        }
    }
}
