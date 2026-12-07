package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.ZipGame
import dev.neolao.omniretro.rom.isZip
import dev.neolao.omniretro.rom.platformOf
import dev.neolao.omniretro.rom.readZipGame
import java.io.IOException
import java.io.InputStream
import java.util.zip.CRC32

/** A ROM folder to scan: its [id] and its [tree], null when it cannot be reached. */
class RomFolderSource(
    val id: String,
    val tree: ReadTree?,
)

/** A file of the pass that is a known entry: [read] is true when the scan read it, false when it reused [entry]. */
class FoundEntry(
    val folderId: String,
    val path: String,
    val entry: LibraryEntry,
    val read: Boolean,
)

private const val BUFFER_SIZE = 64 * 1024
private const val NO_CRC = -1L

/**
 * Scans every folder of [folders] and returns the new index; a folder absent from [folders] is dropped.
 * A file with the size and date it had in [previous] is not read again. A file that cannot be read keeps its
 * previous entry, which the next scan reads again since its size or date differ; a new file that cannot be read
 * is left out so the next scan tries it again. A folder or subfolder that cannot be listed
 * keeps its previous entries: a failed listing never means the files are gone.
 * [onEntry] gets each entry found or reused by this pass, not the ones carried over from a failed listing or read.
 * A file that is not a ROM candidate is also read and indexed (null system) when [alsoRead] accepts its name and size.
 */
fun scanLibrary(
    folders: List<RomFolderSource>,
    previous: LibraryIndex,
    alsoRead: (name: String, size: Long) -> Boolean = { _, _ -> false },
    onEntry: (FoundEntry) -> Unit,
): LibraryIndex {
    val result = LinkedHashMap<String, FolderIndex>()
    for (folder in folders) {
        val before = previous.folders[folder.id]?.entries.orEmpty()
        result[folder.id] = scanFolder(folder, before, alsoRead, onEntry)
    }
    return LibraryIndex(result)
}

private fun scanFolder(
    folder: RomFolderSource,
    before: Map<String, LibraryEntry>,
    alsoRead: (String, Long) -> Boolean,
    onEntry: (FoundEntry) -> Unit,
): FolderIndex {
    val tree = folder.tree
    if (tree == null) {
        return FolderIndex(false, before)
    }
    val rootChildren =
        try {
            tree.children(tree.rootId)
        } catch (e: IOException) {
            return FolderIndex(false, before)
        }
    val scan = FolderScan(tree, folder.id, before, alsoRead, onEntry)
    scan.scanChildren(rootChildren, "")
    return FolderIndex(true, scan.entries)
}

/** The scan of one reachable folder: [entries] fills up as files are found. */
private class FolderScan(
    private val tree: ReadTree,
    private val folderId: String,
    private val before: Map<String, LibraryEntry>,
    private val alsoRead: (String, Long) -> Boolean,
    private val onEntry: (FoundEntry) -> Unit,
) {
    val entries = LinkedHashMap<String, LibraryEntry>()

    fun scanChildren(
        children: List<TreeNode>,
        prefix: String,
    ) {
        for (node in children) {
            if (isIgnored(node.name)) {
                continue
            }
            val path = prefix + node.name
            if (node.isFolder) {
                scanSubfolder(node, path)
            } else if (isCandidate(node.name) || alsoRead(node.name, node.size)) {
                scanFile(node, path)
            }
        }
    }

    private fun scanSubfolder(
        node: TreeNode,
        path: String,
    ) {
        val children =
            try {
                tree.children(node.id)
            } catch (e: IOException) {
                val folderPrefix = "$path/"
                entries.putAll(before.filterKeys { it.startsWith(folderPrefix) })
                return
            }
        scanChildren(children, "$path/")
    }

    private fun scanFile(
        node: TreeNode,
        path: String,
    ) {
        // Size and date are trusted as given: a provider that reports none (0 and 0) hides a same-size edit.
        val known = before[path]
        if (known != null && known.size == node.size && known.lastModified == node.lastModified) {
            found(path, known, read = false)
            return
        }
        try {
            found(path, readEntry(tree, node), read = true)
        } catch (e: IOException) {
            // The previous entry stays: its size or date differ, so the next scan tries this file again.
            if (known != null) {
                entries[path] = known
            }
        }
    }

    private fun found(
        path: String,
        entry: LibraryEntry,
        read: Boolean,
    ) {
        entries[path] = entry
        onEntry(FoundEntry(folderId, path, entry, read))
    }
}

private fun readEntry(
    tree: ReadTree,
    node: TreeNode,
): LibraryEntry {
    if (isZip(node.name)) {
        return tree.open(node.id).use { readZip(it, node) }
    }
    val platform = platformOf(node.name)
    val crc = tree.open(node.id).use { crcOf(it) }
    return LibraryEntry(node.size, node.lastModified, crc, platform?.system, node.name)
}

/** The game of a zip, chosen as the launch does; a corrupt zip or one without a game gets a null system. */
private fun readZip(
    input: InputStream,
    node: TreeNode,
): LibraryEntry {
    val outcome =
        readZipGame(input) { entry, platform, zip ->
            val crc = if (entry.crc == NO_CRC) crcOf(zip) else entry.crc
            LibraryEntry(node.size, node.lastModified, crc, platform.system, node.name)
        }
    if (outcome is ZipGame.Found) {
        return outcome.value
    }
    return LibraryEntry(node.size, node.lastModified, 0, null, node.name)
}

/** The unsigned CRC32 of everything [input] holds; the caller closes it. */
internal fun crcOf(input: InputStream): Long {
    val crc = CRC32()
    val buffer = ByteArray(BUFFER_SIZE)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) {
            return crc.value
        }
        crc.update(buffer, 0, count)
    }
}

private fun isIgnored(name: String): Boolean = name.startsWith(".") || name == "@eaDir" || name.contains(CONFLICT_MARK)

private fun isCandidate(name: String): Boolean = isZip(name) || platformOf(name) != null
