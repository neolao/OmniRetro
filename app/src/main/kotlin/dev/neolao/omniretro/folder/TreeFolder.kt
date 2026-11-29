package dev.neolao.omniretro.folder

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.FileOutputStream
import java.io.IOException

private const val FILE_MIME = "application/octet-stream"

/**
 * A [Folder] over a folder picked with the system folder picker, through [DocumentsContract]
 * (no `moveDocument` and no `DocumentFile`: minSdk 23). [documentId] identifies the folder in [tree].
 * Providers fail in many ways: every one surfaces as an [IOException].
 */
class TreeFolder(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val documentId: String,
) : Folder {
    private class Child(val id: String, val name: String, val isFolder: Boolean)

    private fun documentUri(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    private fun <T> guarded(block: () -> T): T {
        try {
            return block()
        } catch (e: SecurityException) {
            throw IOException(e)
        } catch (e: IllegalArgumentException) {
            throw IOException(e)
        } catch (e: IllegalStateException) {
            throw IOException(e)
        } catch (e: UnsupportedOperationException) {
            throw IOException(e)
        }
    }

    private fun children(): List<Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
        val columns =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
        val cursor = guarded { resolver.query(uri, columns, null, null, null) }
        if (cursor == null) {
            throw IOException("Cannot list $uri")
        }
        cursor.use {
            val found = mutableListOf<Child>()
            while (it.moveToNext()) {
                val isFolder = it.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR
                found.add(Child(it.getString(0), it.getString(1).orEmpty(), isFolder))
            }
            return found
        }
    }

    /** The display name of this folder, for showing the user which folder was chosen. */
    fun displayName(): String = displayNameOf(documentUri(documentId))

    private fun displayNameOf(uri: Uri): String {
        val cursor =
            guarded {
                resolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            }
        if (cursor == null) {
            throw IOException("Cannot query $uri")
        }
        cursor.use {
            if (!it.moveToFirst()) {
                throw IOException("No document at $uri")
            }
            return it.getString(0).orEmpty()
        }
    }

    override fun find(name: String): Entry? {
        val child = children().firstOrNull { it.name == name }
        if (child == null) {
            return null
        }
        return Entry(name, child.id)
    }

    override fun names(): List<String> = children().filter { !it.isFolder }.map { it.name }

    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? {
        val child = children().firstOrNull { it.name == name }
        if (child != null && child.isFolder) {
            return TreeFolder(resolver, tree, child.id)
        }
        if (child != null) {
            throw IOException("$name is not a folder")
        }
        if (!create) {
            return null
        }
        val id = createNamed(DocumentsContract.Document.MIME_TYPE_DIR, name)
        return TreeFolder(resolver, tree, id)
    }

    override fun create(name: String): Entry = Entry(name, createNamed(FILE_MIME, name))

    /** Creates a document and checks the provider kept [name]: it may pick another one, which would break the protocol. */
    private fun createNamed(
        mime: String,
        name: String,
    ): String {
        val created = guarded { DocumentsContract.createDocument(resolver, documentUri(documentId), mime, name) }
        if (created == null) {
            throw IOException("Cannot create $name")
        }
        val given = displayNameOf(created)
        if (given != name) {
            guarded { DocumentsContract.deleteDocument(resolver, created) }
            throw IOException("Created as $given instead of $name")
        }
        return DocumentsContract.getDocumentId(created)
    }

    override fun rename(
        entry: Entry,
        name: String,
    ): String {
        val renamed = guarded { DocumentsContract.renameDocument(resolver, documentUri(entry.id), name) }
        if (renamed == null) {
            throw IOException("Cannot rename ${entry.id} to $name")
        }
        return displayNameOf(renamed)
    }

    override fun delete(entry: Entry) {
        val deleted = guarded { DocumentsContract.deleteDocument(resolver, documentUri(entry.id)) }
        if (!deleted) {
            throw IOException("Cannot delete ${entry.id}")
        }
    }

    override fun read(entry: Entry): ByteArray {
        val input = guarded { resolver.openInputStream(documentUri(entry.id)) }
        if (input == null) {
            throw IOException("Cannot open ${entry.id}")
        }
        return input.use { it.readBytes() }
    }

    override fun writeSynced(
        entry: Entry,
        bytes: ByteArray,
    ) {
        val descriptor = guarded { resolver.openFileDescriptor(documentUri(entry.id), "w") }
        if (descriptor == null) {
            throw IOException("Cannot open ${entry.id} for writing")
        }
        // The stream is not closed on its own: closing it would close the descriptor the `use` closes.
        descriptor.use {
            val out = FileOutputStream(it.fileDescriptor)
            out.write(bytes)
            out.flush()
            it.fileDescriptor.sync()
        }
    }

    companion object {
        /** The folder at the root of the picked [tree]. */
        fun root(
            resolver: ContentResolver,
            tree: Uri,
        ): TreeFolder = TreeFolder(resolver, tree, DocumentsContract.getTreeDocumentId(tree))
    }
}
