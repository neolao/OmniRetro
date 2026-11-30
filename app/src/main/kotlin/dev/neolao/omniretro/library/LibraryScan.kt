package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.isZip
import dev.neolao.omniretro.rom.platformOf
import dev.neolao.omniretro.rom.platformOfZipEntry
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** A ROM folder to scan: its [id] and its [tree], null when it cannot be reached. */
class RomFolderSource(val id: String, val tree: ReadTree?)

private const val BUFFER_SIZE = 64 * 1024
private const val NO_CRC = -1L

/**
 * Scans every folder of [folders] and returns the new index; a folder absent from [folders] is dropped.
 * A file with the size and date it had in [previous] is not read again. A file that cannot be read is
 * left out of the index so the next scan tries it again. A folder or subfolder that cannot be listed
 * keeps its previous entries: a failed listing never means the files are gone.
 */
fun scanLibrary(
    folders: List<RomFolderSource>,
    previous: LibraryIndex,
): LibraryIndex {
    val result = LinkedHashMap<String, FolderIndex>()
    for (folder in folders) {
        val before = previous.folders[folder.id]?.entries.orEmpty()
        result[folder.id] = scanFolder(folder.tree, before)
    }
    return LibraryIndex(result)
}

private fun scanFolder(
    tree: ReadTree?,
    before: Map<String, LibraryEntry>,
): FolderIndex {
    if (tree == null) {
        return FolderIndex(false, before)
    }
    val rootChildren =
        try {
            tree.children(tree.rootId)
        } catch (e: IOException) {
            return FolderIndex(false, before)
        }
    val entries = LinkedHashMap<String, LibraryEntry>()
    scanChildren(tree, rootChildren, "", before, entries)
    return FolderIndex(true, entries)
}

private fun scanChildren(
    tree: ReadTree,
    children: List<TreeNode>,
    prefix: String,
    before: Map<String, LibraryEntry>,
    entries: MutableMap<String, LibraryEntry>,
) {
    for (node in children) {
        if (isIgnored(node.name)) {
            continue
        }
        val path = prefix + node.name
        if (node.isFolder) {
            scanSubfolder(tree, node, path, before, entries)
        } else if (isCandidate(node.name)) {
            scanFile(tree, node, path, before, entries)
        }
    }
}

private fun scanSubfolder(
    tree: ReadTree,
    node: TreeNode,
    path: String,
    before: Map<String, LibraryEntry>,
    entries: MutableMap<String, LibraryEntry>,
) {
    val children =
        try {
            tree.children(node.id)
        } catch (e: IOException) {
            val folderPrefix = "$path/"
            entries.putAll(before.filterKeys { it.startsWith(folderPrefix) })
            return
        }
    scanChildren(tree, children, "$path/", before, entries)
}

private fun scanFile(
    tree: ReadTree,
    node: TreeNode,
    path: String,
    before: Map<String, LibraryEntry>,
    entries: MutableMap<String, LibraryEntry>,
) {
    val known = before[path]
    if (known != null && known.size == node.size && known.lastModified == node.lastModified) {
        entries[path] = known
        return
    }
    try {
        entries[path] = readEntry(tree, node)
    } catch (e: IOException) {
        // Left out on purpose: the next scan tries this file again.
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
    val noGame = LibraryEntry(node.size, node.lastModified, 0, null, node.name)
    try {
        val zip = ZipInputStream(input)
        while (true) {
            val entry = zip.nextEntry
            if (entry == null) {
                return noGame
            }
            val platform = platformOfZipEntry(entry)
            if (platform != null) {
                val crc = if (entry.crc == NO_CRC) crcOf(zip) else entry.crc
                return LibraryEntry(node.size, node.lastModified, crc, platform.system, node.name)
            }
        }
    } catch (e: ZipException) {
        return noGame
    } catch (e: EOFException) {
        return noGame
    }
}

private fun crcOf(input: InputStream): Long {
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
