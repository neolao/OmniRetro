package dev.neolao.omniretro.folder

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/** A child of a folder; [size] and [lastModified] (milliseconds) are 0 when the provider does not say. */
internal class Document(
    val id: String,
    val name: String,
    val isFolder: Boolean,
    val size: Long = 0,
    val lastModified: Long = 0,
)

/** Runs a provider call; whatever a provider throws surfaces as an [IOException]. */
internal fun <T> guarded(block: () -> T): T {
    try {
        return block()
    } catch (e: RuntimeException) {
        throw IOException(e)
    }
}

/**
 * The calls [TreeFolder] makes on a documents provider, on document ids only so that its name checks
 * and error mapping can be tested without Android. A null answer means the provider refused; the
 * implementation may also throw what the provider throws.
 */
internal interface DocumentStore {
    fun children(folderId: String): List<Document>?

    fun displayName(id: String): String?

    /** The id of the created document, whatever name the provider gave it. */
    fun create(
        folderId: String,
        mime: String,
        name: String,
    ): String?

    /** The id of the renamed document, which a provider may change. */
    fun rename(
        id: String,
        name: String,
    ): String?

    fun delete(id: String): Boolean

    fun read(id: String): ByteArray?

    /** A stream on the content, to read as it comes; the caller closes it. */
    fun open(id: String): InputStream?

    /** Replaces the content, flushed to storage before returning. */
    fun writeSynced(
        id: String,
        bytes: ByteArray,
    )
}

/** A [DocumentStore] over the documents of the folder picked as [tree], through [DocumentsContract]. */
internal class ResolverDocumentStore(
    private val resolver: ContentResolver,
    private val tree: Uri,
) : DocumentStore {
    private fun documentUri(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    override fun children(folderId: String): List<Document>? {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folderId)
        val columns =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
        val cursor = resolver.query(uri, columns, null, null, null)
        if (cursor == null) {
            return null
        }
        cursor.use {
            val found = mutableListOf<Document>()
            while (it.moveToNext()) {
                val isFolder = it.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR
                val size = if (it.isNull(3)) 0 else it.getLong(3)
                val lastModified = if (it.isNull(4)) 0 else it.getLong(4)
                found.add(Document(it.getString(0), it.getString(1).orEmpty(), isFolder, size, lastModified))
            }
            return found
        }
    }

    override fun displayName(id: String): String? {
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val cursor = resolver.query(documentUri(id), columns, null, null, null)
        if (cursor == null) {
            return null
        }
        cursor.use {
            if (!it.moveToFirst()) {
                return null
            }
            return it.getString(0).orEmpty()
        }
    }

    override fun create(
        folderId: String,
        mime: String,
        name: String,
    ): String? {
        val created = DocumentsContract.createDocument(resolver, documentUri(folderId), mime, name)
        if (created == null) {
            return null
        }
        return DocumentsContract.getDocumentId(created)
    }

    override fun rename(
        id: String,
        name: String,
    ): String? {
        val renamed = DocumentsContract.renameDocument(resolver, documentUri(id), name)
        if (renamed == null) {
            return null
        }
        return DocumentsContract.getDocumentId(renamed)
    }

    override fun delete(id: String): Boolean = DocumentsContract.deleteDocument(resolver, documentUri(id))

    override fun read(id: String): ByteArray? {
        val input = resolver.openInputStream(documentUri(id))
        if (input == null) {
            return null
        }
        return input.use { it.readBytes() }
    }

    override fun open(id: String): InputStream? = resolver.openInputStream(documentUri(id))

    override fun writeSynced(
        id: String,
        bytes: ByteArray,
    ) {
        val descriptor = resolver.openFileDescriptor(documentUri(id), "w")
        if (descriptor == null) {
            throw IOException("Cannot open $id for writing")
        }
        // The stream is not closed on its own: closing it would close the descriptor the `use` closes.
        descriptor.use {
            val out = FileOutputStream(it.fileDescriptor)
            out.write(bytes)
            out.flush()
            it.fileDescriptor.sync()
        }
    }
}
