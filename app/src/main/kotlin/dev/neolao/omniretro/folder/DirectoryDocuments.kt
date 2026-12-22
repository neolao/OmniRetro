package dev.neolao.omniretro.folder

import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** A storage volume whose folders are served: [id] is the first part of a document id, [root] its top folder. */
class StorageVolume(
    val id: String,
    val title: String,
    val root: File,
)

/** A child of a folder; [lastModified] is 0 when unknown. */
class DocumentChild(
    val id: String,
    val name: String,
    val isFolder: Boolean,
    val size: Long,
    val lastModified: Long,
)

/** The end of the authority of the documents provider after the application id; the manifest carries the same text. */
const val FOLDER_AUTHORITY_SUFFIX = ".folders"

private const val PRIMARY_VOLUME = "primary"
private const val APP_DATA_DIR = "/Android/data/"

/**
 * The storage volumes from the primary root and the app directories Android gives on each volume (null for an
 * unmounted one): a removable volume is the folder above `Android/data`, named by that folder. [primaryTitle] and
 * [removableTitle] (given the volume id) name them.
 */
fun volumesOf(
    primaryRoot: File,
    appDirectories: List<File?>,
    primaryTitle: String,
    removableTitle: (String) -> String,
): List<StorageVolume> {
    val volumes = mutableListOf(StorageVolume(PRIMARY_VOLUME, primaryTitle, primaryRoot))
    for (directory in appDirectories) {
        val path = directory?.path
        if (path == null || !path.contains(APP_DATA_DIR)) {
            continue
        }
        val root = File(path.substringBefore(APP_DATA_DIR))
        if (volumes.none { it.root == root || it.id == root.name }) {
            volumes.add(StorageVolume(root.name, removableTitle(root.name), root))
        }
    }
    return volumes
}

/** A document id: the volume, then the path under its root with `/` between names, empty for the root. */
private class DocumentId(
    val volume: String,
    val path: String,
) {
    val text: String get() = "$volume:$path"

    fun child(name: String): DocumentId {
        if (path.isEmpty()) {
            return DocumentId(volume, name)
        }
        return DocumentId(volume, "$path/$name")
    }

    /** The folder above, null for a volume root. */
    fun parent(): DocumentId? {
        if (path.isEmpty()) {
            return null
        }
        return DocumentId(volume, path.substringBeforeLast('/', ""))
    }

    companion object {
        fun parse(text: String): DocumentId? {
            val separator = text.indexOf(':')
            if (separator < 0) {
                return null
            }
            return DocumentId(text.substring(0, separator), text.substring(separator + 1))
        }
    }
}

/** The id of the root of volume [volumeId]. */
fun rootIdOf(volumeId: String): String = DocumentId(volumeId, "").text

/** The folder that holds [id], null for a volume root: the step up of the folder browser, which then lists the volumes. */
fun parentIdOf(id: String): String? = DocumentId.parse(id)?.parent()?.text

/** The volume title then the folder names of [id], null when it is no id of one of [volumes]. */
fun pathLabelOf(
    id: String,
    volumes: List<StorageVolume>,
): String? {
    val parsed = DocumentId.parse(id)
    if (parsed == null) {
        return null
    }
    val volume = volumes.firstOrNull { it.id == parsed.volume }
    if (volume == null) {
        return null
    }
    if (parsed.path.isEmpty()) {
        return volume.title
    }
    return "${volume.title}/${parsed.path}"
}

/** The folders the browser shows: no file, no dot folder, sorted without regard to case. */
fun browsableFolders(children: List<DocumentChild>): List<DocumentChild> =
    children
        .filter { it.isFolder && !it.name.startsWith(".") }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

/**
 * Plain directories as documents. An id is `volume:path`, the path relative to the volume root with `/` between
 * names; an id that leaves the volume, by a dot segment or a symbolic link, is refused as a missing document.
 * Nothing here replaces an existing name or deletes recursively. Every failure is a [FileNotFoundException].
 * A volume whose path cannot be resolved is not served.
 */
class DirectoryDocuments(
    private val volumes: List<StorageVolume>,
) {
    // Resolved on first use, so building this on the main thread does no file access.
    private val roots by lazy {
        volumes.mapNotNull { volume -> canonicalOrNull(volume.root)?.let { volume.id to it } }.toMap()
    }

    private fun canonicalOrNull(file: File): File? {
        try {
            return file.canonicalFile
        } catch (e: IOException) {
            return null
        }
    }

    private fun parse(documentId: String): DocumentId {
        val parsed = DocumentId.parse(documentId)
        if (parsed == null) {
            throw FileNotFoundException("Bad id $documentId")
        }
        return parsed
    }

    /** The file of [documentId], a link at its last name left as it is; refused when it leads out of the volume. */
    fun fileOf(documentId: String): File = fileOf(parse(documentId))

    private fun fileOf(id: DocumentId): File {
        val root = roots[id.volume]
        if (root == null) {
            throw FileNotFoundException("No volume ${id.volume}")
        }
        if (id.path.isEmpty()) {
            return root
        }
        if (id.path.split('/').any { it.isEmpty() || it == "." || it == ".." }) {
            throw FileNotFoundException("Bad path ${id.text}")
        }
        val file = File(root, id.path)
        if (!canonical(file).startsWith(root)) {
            throw FileNotFoundException("${id.text} leaves its volume")
        }
        return file
    }

    private fun canonical(file: File): File {
        val resolved = canonicalOrNull(file)
        if (resolved == null) {
            throw FileNotFoundException("Cannot resolve $file")
        }
        return resolved
    }

    /** The existing document [documentId]: a volume root is named by its title, anything else by its file name. */
    fun documentOf(documentId: String): DocumentChild {
        val id = parse(documentId)
        val file = fileOf(id)
        if (!file.exists()) {
            throw FileNotFoundException("No document $documentId")
        }
        return describe(id, file)
    }

    private fun describe(
        id: DocumentId,
        file: File,
    ): DocumentChild {
        var name = file.name
        if (id.path.isEmpty()) {
            name = volumes.first { it.id == id.volume }.title
        }
        return DocumentChild(id.text, name, file.isDirectory, file.length(), file.lastModified())
    }

    fun children(folderId: String): List<DocumentChild> {
        val id = parse(folderId)
        val files = fileOf(id).listFiles()
        if (files == null) {
            throw FileNotFoundException("Cannot list $folderId")
        }
        return files.map { describe(id.child(it.name), it) }
    }

    /** The id of the new file or folder [name] in [parentId]; refused when the name is taken. */
    fun create(
        parentId: String,
        name: String,
        isFolder: Boolean,
    ): String {
        checkName(name)
        val parent = parse(parentId)
        if (!fileOf(parent).isDirectory) {
            throw FileNotFoundException("$parentId is not a folder")
        }
        val id = parent.child(name)
        if (!createdNew(fileOf(id), isFolder)) {
            throw FileNotFoundException("Cannot create ${id.text}")
        }
        return id.text
    }

    private fun createdNew(
        target: File,
        isFolder: Boolean,
    ): Boolean {
        if (isFolder) {
            return target.mkdir()
        }
        try {
            return target.createNewFile()
        } catch (e: IOException) {
            return false
        }
    }

    /** The id of [documentId] once renamed to [name] in the same folder; refused when the name is taken. */
    fun rename(
        documentId: String,
        name: String,
    ): String {
        checkName(name)
        val id = parse(documentId)
        val source = fileOf(id)
        val parent = id.parent()
        if (parent == null || !source.exists()) {
            throw FileNotFoundException("Cannot rename $documentId")
        }
        val renamed = parent.child(name)
        val target = fileOf(renamed)
        if (isTaken(target) || !source.renameTo(target)) {
            throw FileNotFoundException("Cannot rename $documentId to $name")
        }
        return renamed.text
    }

    /** A name is taken by a file, a folder or a link, working or not: only the listing shows a dangling link. */
    private fun isTaken(file: File): Boolean {
        if (file.exists()) {
            return true
        }
        return file.parentFile.list()?.contains(file.name) == true
    }

    /** Deletes a file or an empty folder, never a volume root. */
    fun delete(documentId: String) {
        val id = parse(documentId)
        val file = fileOf(id)
        if (id.parent() == null || !file.delete()) {
            throw FileNotFoundException("Cannot delete $documentId")
        }
    }

    /** The file of [documentId] to open, which must be a regular file. */
    fun openableFile(documentId: String): File {
        val file = fileOf(documentId)
        if (!file.isFile) {
            throw FileNotFoundException("$documentId is not a file")
        }
        return file
    }

    /** Whether [documentId] is [parentId] or lies below it, both being documents of a volume. */
    fun isSameOrDescendant(
        parentId: String,
        documentId: String,
    ): Boolean {
        try {
            return fileOf(documentId).startsWith(fileOf(parentId))
        } catch (e: FileNotFoundException) {
            return false
        }
    }

    private fun checkName(name: String) {
        if (name.isEmpty() || name == "." || name == ".." || name.contains('/') || name.contains('\u0000')) {
            throw FileNotFoundException("Bad name $name")
        }
    }
}
