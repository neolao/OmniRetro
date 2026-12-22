package dev.neolao.omniretro.folder

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider

private const val FILE_MIME = "application/octet-stream"

private val DOCUMENT_COLUMNS =
    arrayOf(
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
        Document.COLUMN_FLAGS,
    )

private val ROOT_COLUMNS = arrayOf(Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_FLAGS)

private const val FILE_FLAGS =
    Document.FLAG_SUPPORTS_WRITE or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
private const val FOLDER_FLAGS =
    Document.FLAG_DIR_SUPPORTS_CREATE or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME

/**
 * The folders the app browses itself, served as documents so that every folder of the app is a document tree whatever
 * picked it (ADR 042). It lists no root: it is never offered in a system picker, which also finds providers by an
 * intent filter this one does not declare. Every call is refused while storage access is not granted.
 */
class FolderDocumentsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    private fun documents(): DirectoryDocuments {
        val context = requireNotNull(context)
        if (!hasStorageAccess(context)) {
            throw SecurityException("Storage access is not granted")
        }
        return DirectoryDocuments(storageVolumes(context))
    }

    override fun queryRoots(projection: Array<String>?): Cursor = MatrixCursor(projection ?: ROOT_COLUMNS)

    override fun queryDocument(
        documentId: String,
        projection: Array<String>?,
    ): Cursor {
        val document = documents().documentOf(documentId)
        val cursor = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
        addRow(cursor, document)
        return cursor
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
        for (child in documents().children(parentDocumentId)) {
            addRow(cursor, child)
        }
        return cursor
    }

    private fun addRow(
        cursor: MatrixCursor,
        document: DocumentChild,
    ) {
        var mime = FILE_MIME
        var flags = FILE_FLAGS
        if (document.isFolder) {
            mime = Document.MIME_TYPE_DIR
            flags = FOLDER_FLAGS
        }
        var modified: Long? = null
        if (document.lastModified != 0L) {
            modified = document.lastModified
        }
        val values =
            mapOf(
                Document.COLUMN_DOCUMENT_ID to document.id,
                Document.COLUMN_DISPLAY_NAME to document.name,
                Document.COLUMN_MIME_TYPE to mime,
                Document.COLUMN_SIZE to document.size,
                Document.COLUMN_LAST_MODIFIED to modified,
                Document.COLUMN_FLAGS to flags,
            )
        cursor.addRow(cursor.columnNames.map { values[it] })
    }

    override fun isChildDocument(
        parentDocumentId: String,
        documentId: String,
    ): Boolean = documents().isSameOrDescendant(parentDocumentId, documentId)

    /** Seekable: a descriptor on the file itself. "w" truncates, as the provider contract says for a write. */
    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val file = documents().openableFile(documentId)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String = documents().create(parentDocumentId, displayName, mimeType == Document.MIME_TYPE_DIR)

    override fun renameDocument(
        documentId: String,
        displayName: String,
    ): String = documents().rename(documentId, displayName)

    override fun deleteDocument(documentId: String) {
        documents().delete(documentId)
    }
}
