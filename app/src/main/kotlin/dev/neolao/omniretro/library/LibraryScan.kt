package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.ARCADE_SYSTEM
import dev.neolao.omniretro.rom.Platform
import dev.neolao.omniretro.rom.SERIAL_SYSTEMS
import dev.neolao.omniretro.rom.ZipGame
import dev.neolao.omniretro.rom.contentCrc
import dev.neolao.omniretro.rom.folderNamesOf
import dev.neolao.omniretro.rom.inArcadeFolder
import dev.neolao.omniretro.rom.isDiscSheet
import dev.neolao.omniretro.rom.isZip
import dev.neolao.omniretro.rom.mayHaveHeader
import dev.neolao.omniretro.rom.namesByLowercase
import dev.neolao.omniretro.rom.platformOf
import dev.neolao.omniretro.rom.readZipGame
import dev.neolao.omniretro.rom.sheetReferences
import java.io.IOException
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry

/**
 * A ROM folder to scan: its [id], its [tree] (null when it cannot be reached) and the [rootName] it is called by,
 * asked only when a scan needs it.
 */
class RomFolderSource(
    val id: String,
    val tree: ReadTree?,
    val rootName: () -> String,
)

/** A file of the pass that is a known entry: [read] is true when the scan read it, false when it reused [entry]. */
class FoundEntry(
    val folderId: String,
    val path: String,
    val entry: LibraryEntry,
    val read: Boolean,
)

private const val NO_CRC = -1L
private const val MAX_SHEET_SIZE = 64 * 1024

/**
 * Scans every folder of [folders] and returns the new index; a folder absent from [folders] is dropped.
 * A file with the size and date it had in [previous] is not read again. A file that cannot be read keeps its
 * previous entry, which the next scan reads again since its size or date differ; a new file that cannot be read
 * is left out so the next scan tries it again. A folder or subfolder that cannot be listed
 * keeps its previous entries: a failed listing never means the files are gone.
 * [onEntry] gets each entry found or reused by this pass, not the ones carried over from a failed listing or read.
 * A file that is not a ROM candidate is also read and indexed (null system) when [alsoRead] accepts its name and size.
 * A zip is an arcade game (ADR 033) when it sits under an arcade folder, or holds no playable ROM and [isArcadeGame]
 * accepts its key (see [arcadeKey]); a corrupt zip is none.
 */
fun scanLibrary(
    folders: List<RomFolderSource>,
    previous: LibraryIndex,
    alsoRead: (name: String, size: Long) -> Boolean = { _, _ -> false },
    isArcadeGame: (key: Long) -> Boolean = { false },
    onEntry: (FoundEntry) -> Unit,
): LibraryIndex {
    val result = LinkedHashMap<String, FolderIndex>()
    for (folder in folders) {
        val before = previous.folders[folder.id]?.entries.orEmpty()
        result[folder.id] = scanFolder(folder, before, alsoRead, isArcadeGame, onEntry)
    }
    return LibraryIndex(result)
}

private fun scanFolder(
    folder: RomFolderSource,
    before: Map<String, LibraryEntry>,
    alsoRead: (String, Long) -> Boolean,
    isArcadeGame: (Long) -> Boolean,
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
    val scan = FolderScan(tree, folder.id, folder.rootName, before, alsoRead, isArcadeGame, onEntry)
    scan.scanChildren(rootChildren, "")
    return FolderIndex(true, scan.entries)
}

/** The scan of one reachable folder: [entries] fills up as files are found. */
private class FolderScan(
    private val tree: ReadTree,
    private val folderId: String,
    rootNameOf: () -> String,
    private val before: Map<String, LibraryEntry>,
    private val alsoRead: (String, Long) -> Boolean,
    private val isArcadeGame: (Long) -> Boolean,
    private val onEntry: (FoundEntry) -> Unit,
) {
    private val rootName by lazy(rootNameOf)
    val entries = LinkedHashMap<String, LibraryEntry>()

    fun scanChildren(
        children: List<TreeNode>,
        prefix: String,
    ) {
        val files = children.filter { !it.isFolder }.associateBy { it.name }
        val siblings = namesByLowercase(files.keys.toList()).mapValues { files.getValue(it.value) }
        for (node in children) {
            if (isIgnoredName(node.name)) {
                continue
            }
            val path = prefix + node.name
            if (node.isFolder) {
                scanSubfolder(node, path)
            } else if (isCandidate(node.name, path) || alsoRead(node.name, node.size)) {
                scanFile(node, path, siblings)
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
        siblings: Map<String, TreeNode>,
    ) {
        // Size and date are trusted as given: a provider that reports none (0 and 0) hides a same-size edit.
        val known = before[path]
        if (known != null && known.size == node.size && known.lastModified == node.lastModified) {
            found(path, withSerial(known, node, siblings), read = false)
            return
        }
        try {
            val entry = readEntry(tree, node, folderNamesOf(rootName, path), isArcadeGame)
            found(path, withSerial(entry, node, siblings), read = true)
        } catch (e: IOException) {
            // The previous entry stays: its size or date differ, so the next scan tries this file again.
            if (known != null) {
                entries[path] = known
            }
        }
    }

    /**
     * [entry] with the serial of its disc image when its system has serials and none was read yet. A read that
     * fails or finds the image unfinished leaves it null so the next scan tries again; any other error of a reader
     * gives the empty serial, so one disc never costs the scan. The entry is never dropped.
     */
    private fun withSerial(
        entry: LibraryEntry,
        node: TreeNode,
        siblings: Map<String, TreeNode>,
    ): LibraryEntry {
        if (entry.system !in SERIAL_SYSTEMS || entry.serial != null) {
            return entry
        }
        try {
            return entry.copy(serial = readDiscSerial(tree, node, entry, siblings))
        } catch (e: IOException) {
            return entry
        } catch (e: RuntimeException) {
            return entry.copy(serial = "")
        }
    }

    private fun isCandidate(
        name: String,
        path: String,
    ): Boolean = isZip(name) || platformOf(name, folderNamesOf(rootName, path)) != null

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
    folderNames: List<String>,
    isArcadeGame: (Long) -> Boolean,
): LibraryEntry {
    if (isZip(node.name)) {
        return tree.open(node.id).use { readZip(it, node, folderNames, isArcadeGame) }
    }
    val platform = platformOf(node.name, folderNames)
    if (isDiscSheet(node.name)) {
        return tree.open(node.id).use { readSheet(it, node, platform?.system) }
    }
    val crc = tree.open(node.id).use { contentCrc(it, platform?.system) }
    return LibraryEntry(node.size, node.lastModified, crc, platform?.system, node.name)
}

/** The entry of a `.cue` or `.m3u`: its CRC is the one of the sheet itself, whose bins and discs are never read. */
private fun readSheet(
    input: InputStream,
    node: TreeNode,
    system: String?,
): LibraryEntry {
    val bytes = readSheetBytes(input, node.name)
    val crc = CRC32().apply { update(bytes) }.value
    val references = sheetReferences(node.name, String(bytes, Charsets.UTF_8))
    return LibraryEntry(node.size, node.lastModified, crc, system, node.name, references)
}

/** The bytes of the disc sheet [name]; a file larger than a sheet can be is refused. */
@Throws(IOException::class)
fun readSheetBytes(
    input: InputStream,
    name: String,
): ByteArray {
    val buffer = ByteArray(MAX_SHEET_SIZE + 1)
    var size = 0
    while (size < buffer.size) {
        val count = input.read(buffer, size, buffer.size - size)
        if (count < 0) {
            break
        }
        size += count
    }
    if (size > MAX_SHEET_SIZE) {
        throw IOException("$name is larger than a disc sheet")
    }
    return buffer.copyOf(size)
}

/**
 * The game of a zip, chosen as the launch does; a zip without a playable ROM is an arcade game when [isArcadeGame]
 * knows it, and under an arcade folder every readable zip is one. A corrupt zip gets a null system.
 */
private fun readZip(
    input: InputStream,
    node: TreeNode,
    folderNames: List<String>,
    isArcadeGame: (Long) -> Boolean,
): LibraryEntry {
    val arcadeFolder = inArcadeFolder(folderNames)
    val outcome =
        readZipGame(input, { zipEntryPlatform(it, folderNames) }) { entry, platform, zip ->
            val crc = zipEntryCrc(entry, platform.system, zip)
            LibraryEntry(node.size, node.lastModified, crc, platform.system, node.name)
        }
    if (outcome is ZipGame.Found && !arcadeFolder) {
        return outcome.value
    }
    if (outcome !is ZipGame.Corrupt && (arcadeFolder || isArcadeGame(arcadeKey(node.name)))) {
        return LibraryEntry(node.size, node.lastModified, arcadeKey(node.name), ARCADE_SYSTEM, node.name)
    }
    return LibraryEntry(node.size, node.lastModified, 0, null, node.name)
}

/** The platform of a zip entry; a zipped disc sheet is not a game, its files are not read from a zip. */
private fun zipEntryPlatform(
    entry: ZipEntry,
    folderNames: List<String>,
): Platform? {
    if (isDiscSheet(entry.name)) {
        return null
    }
    return platformOf(entry.name, folderNames)
}

/** The stored CRC of a zip entry, usable only for a system that never has a header; otherwise streamed. */
private fun zipEntryCrc(
    entry: ZipEntry,
    system: String,
    zip: InputStream,
): Long {
    if (entry.crc != NO_CRC && !mayHaveHeader(system)) {
        return entry.crc
    }
    return contentCrc(zip, system)
}
