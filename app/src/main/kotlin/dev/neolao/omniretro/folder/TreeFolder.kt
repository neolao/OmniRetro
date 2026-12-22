package dev.neolao.omniretro.folder

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

private const val FILE_MIME = "application/octet-stream"

/**
 * A [Folder] over a folder picked with the system folder picker, through a [DocumentStore] (no
 * `moveDocument`: API 24, minSdk 23). [documentId] identifies the folder.
 * Providers fail in many ways: every one surfaces as an [IOException].
 */
class TreeFolder internal constructor(
    private val store: DocumentStore,
    private val documentId: String,
) : Folder {
    private fun children(): List<Document> {
        val found = guarded { store.children(documentId) }
        if (found == null) {
            throw IOException("Cannot list $documentId")
        }
        return found
    }

    /** The display name of this folder, for showing the user which folder was chosen. */
    fun displayName(): String = displayNameOf(documentId)

    private fun displayNameOf(id: String): String {
        val name = guarded { store.displayName(id) }
        if (name == null) {
            throw IOException("Cannot query $id")
        }
        return name
    }

    override fun find(name: String): Entry? {
        val child = children().firstOrNull { it.name == name }
        if (child == null) {
            return null
        }
        return entryOf(child)
    }

    private fun entryOf(file: Document): Entry {
        if (file.lastModified == 0L) {
            return Entry(file.name, file.id)
        }
        return Entry(file.name, file.id, file.lastModified)
    }

    override fun names(): List<String> = children().filter { !it.isFolder }.map { it.name }

    override fun entries(): List<Entry> = children().filter { !it.isFolder }.map { entryOf(it) }

    override fun folders(): Map<String, Folder> =
        children().filter { it.isFolder }.associate { it.name to TreeFolder(store, it.id) }

    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? {
        val child = children().firstOrNull { it.name == name }
        if (child != null && child.isFolder) {
            return TreeFolder(store, child.id)
        }
        if (child != null) {
            throw IOException("$name is not a folder")
        }
        if (!create) {
            return null
        }
        val id = createNamed(DocumentsContract.Document.MIME_TYPE_DIR, name)
        return TreeFolder(store, id)
    }

    override fun create(name: String): Entry = Entry(name, createNamed(FILE_MIME, name))

    /** Creates a document and checks the provider kept [name]: it may pick another one, which would break the protocol. */
    private fun createNamed(
        mime: String,
        name: String,
    ): String {
        val created = guarded { store.create(documentId, mime, name) }
        if (created == null) {
            throw IOException("Cannot create $name")
        }
        val given = displayNameOf(created)
        if (given != name) {
            guarded { store.delete(created) }
            throw IOException("Created as $given instead of $name")
        }
        return created
    }

    override fun rename(
        entry: Entry,
        name: String,
    ): String {
        val renamed = guarded { store.rename(entry.id, name) }
        if (renamed == null) {
            throw IOException("Cannot rename ${entry.id} to $name")
        }
        return displayNameOf(renamed)
    }

    override fun delete(entry: Entry) {
        val deleted = guarded { store.delete(entry.id) }
        if (!deleted) {
            throw IOException("Cannot delete ${entry.id}")
        }
    }

    override fun read(entry: Entry): ByteArray {
        val bytes = guarded { store.read(entry.id) }
        if (bytes == null) {
            throw IOException("Cannot open ${entry.id}")
        }
        return bytes
    }

    override fun writeSynced(
        entry: Entry,
        bytes: ByteArray,
    ) {
        guarded { store.writeSynced(entry.id, bytes) }
    }

    companion object {
        /** The folder at the root of the picked [tree]. */
        fun root(
            resolver: ContentResolver,
            tree: Uri,
        ): TreeFolder = TreeFolder(ResolverDocumentStore(resolver, tree), DocumentsContract.getTreeDocumentId(tree))
    }
}
