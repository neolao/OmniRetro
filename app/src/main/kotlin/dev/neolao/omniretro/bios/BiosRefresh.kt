package dev.neolao.omniretro.bios

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.library.FolderIndex
import dev.neolao.omniretro.library.LibraryIndex
import dev.neolao.omniretro.rom.crcOf
import java.io.File
import java.io.IOException
import java.io.InputStream

/** What a refresh found: the status of each catalog entry and the entries whose copy to the system directory failed. */
data class BiosOutcome(
    val statuses: Map<BiosEntry, BiosStatus>,
    val copyFailed: Set<BiosEntry>,
)

/**
 * Matches the BIOS files seen in the BIOS folder ([folderPass], null when no folder is set) and in the ROM folders of
 * [index], then makes [systemDir] hold the found ones. When the BIOS folder could not be read, an entry that was found
 * there ([previous]), or whose copy in [systemDir] has the catalog size (and CRC when the entry has one), keeps being found there unless a ROM folder has it. Nothing is deleted from [systemDir] while a source
 * could not be read: a ROM folder that was not reachable only has its previous entries in [index].
 */
fun refreshBios(
    catalog: List<BiosEntry>,
    index: LibraryIndex,
    folderPass: BiosFolderPass?,
    previous: Map<BiosEntry, BiosStatus>,
    systemDir: File,
    open: (BiosSource) -> InputStream,
): BiosOutcome {
    val candidates = romFolderCandidates(index, catalog) + folderCandidates(folderPass)
    val copies = copyCrcs(catalog, systemDir)
    var statuses = matchBios(catalog, candidates)
    if (folderPass == BiosFolderPass.Unreachable) {
        statuses = keepFoundInBiosFolder(statuses, previous, copies, systemDir)
    }
    val sourcesReachable = folderPass != BiosFolderPass.Unreachable && index.folders.values.all { it.reachable }
    val plan = planBiosSync(statuses, copies, sourceCrcs(statuses, candidates), sourcesReachable)
    val failed = applyBiosSync(plan, systemDir, open).filterIsInstance<BiosCopyResult.Failed>()
    return BiosOutcome(statuses, failed.map { it.entry }.toSet())
}

private fun folderCandidates(pass: BiosFolderPass?): List<BiosCandidate> {
    if (pass is BiosFolderPass.Listed) {
        return pass.candidates
    }
    return emptyList()
}

private fun keepFoundInBiosFolder(
    statuses: Map<BiosEntry, BiosStatus>,
    previous: Map<BiosEntry, BiosStatus>,
    copies: Map<String, Long>,
    systemDir: File,
): Map<BiosEntry, BiosStatus> {
    val kept = LinkedHashMap<BiosEntry, BiosStatus>()
    for ((entry, status) in statuses) {
        val before = previous[entry]
        if (status is BiosStatus.Found) {
            kept[entry] = status
        } else if (before is BiosStatus.Found && before.source is BiosSource.BiosFolder) {
            kept[entry] = before
        } else if (hasRightCopy(entry, copies[entry.fileName], systemDir)) {
            kept[entry] = BiosStatus.Found(BiosSource.BiosFolder(null))
        } else {
            kept[entry] = status
        }
    }
    return kept
}

private fun hasRightCopy(
    entry: BiosEntry,
    copyCrc: Long?,
    systemDir: File,
): Boolean {
    if (!entry.isCopiedAs(copyCrc, null)) {
        return false
    }
    return entry.size == null || File(systemDir, entry.fileName).length() == entry.size
}

/** The CRC32 of the file each found entry is copied from, by catalog file name. */
private fun sourceCrcs(
    statuses: Map<BiosEntry, BiosStatus>,
    candidates: List<BiosCandidate>,
): Map<String, Long> {
    val crcs = LinkedHashMap<String, Long>()
    for ((entry, status) in statuses) {
        if (status is BiosStatus.Found) {
            val source = candidates.firstOrNull { it.source == status.source }
            if (source != null && hasFileCrc(entry, source)) {
                crcs[entry.fileName] = source.crc
            }
        }
    }
    return crcs
}

/** The CRC32 of each catalog file name present in [directory]; a file that cannot be read counts as absent. */
internal fun copyCrcs(
    catalog: List<BiosEntry>,
    directory: File,
): Map<String, Long> {
    val crcs = LinkedHashMap<String, Long>()
    for (entry in catalog) {
        val file = File(directory, entry.fileName)
        if (file.isFile) {
            try {
                crcs[entry.fileName] = file.inputStream().use { crcOf(it) }
            } catch (e: IOException) {
                continue
            }
        }
    }
    return crcs
}

/** Opens a candidate file: a BIOS folder file by its node id, a ROM folder file by its path in [romTree]'s folder. */
fun biosOpener(
    biosTree: ReadTree?,
    romTree: (folderId: String) -> ReadTree?,
): (BiosSource) -> InputStream =
    { source ->
        when (source) {
            is BiosSource.BiosFolder -> openNode(biosTree, source.nodeId)
            is BiosSource.RomFolder -> openPath(romTree(source.folderId), source.path)
        }
    }

private fun openNode(
    tree: ReadTree?,
    nodeId: String?,
): InputStream {
    if (tree == null || nodeId == null) {
        throw IOException("The BIOS folder is gone")
    }
    return tree.open(nodeId)
}

private fun openPath(
    tree: ReadTree?,
    path: String,
): InputStream {
    if (tree == null) {
        throw IOException("The ROM folder is gone")
    }
    var dirId = tree.rootId
    val segments = path.split('/')
    for (name in segments.dropLast(1)) {
        dirId = child(tree, dirId, name).id
    }
    return tree.open(child(tree, dirId, segments.last()).id)
}

private fun child(
    tree: ReadTree,
    dirId: String,
    name: String,
): TreeNode {
    val found = tree.children(dirId).firstOrNull { it.name == name }
    if (found == null) {
        throw IOException("$name is not there")
    }
    return found
}

/**
 * [stored] limited to the ROM folders of [folderIds]. A folder the stored index has no entry for, as after a lost
 * index, counts as unreachable: nothing proves its files are gone.
 */
fun indexForBios(
    stored: LibraryIndex,
    folderIds: Set<String>,
): LibraryIndex {
    val folders = LinkedHashMap<String, FolderIndex>()
    for (id in folderIds) {
        folders[id] = stored.folders[id] ?: FolderIndex(false, emptyMap())
    }
    return LibraryIndex(folders)
}

/**
 * False for a ROM-folder candidate of an entry known by name only (neogeo.zip): the library keys an arcade file by
 * romset name, so its [BiosCandidate.crc] is not the CRC of the file and proves nothing about a copy.
 */
private fun hasFileCrc(
    entry: BiosEntry,
    candidate: BiosCandidate,
): Boolean = candidate.source !is BiosSource.RomFolder || entry.size != null || entry.crcs.isNotEmpty()
