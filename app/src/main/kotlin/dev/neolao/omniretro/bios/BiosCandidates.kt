package dev.neolao.omniretro.bios

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.SCRATCH_PREFIX
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.library.LibraryIndex
import dev.neolao.omniretro.rom.crcOf
import java.io.IOException

/** The candidates among the files the scan indexed in the ROM folders, that may be a BIOS; an unreachable folder keeps its previous entries. */
fun romFolderCandidates(
    index: LibraryIndex,
    catalog: List<BiosEntry>,
): List<BiosCandidate> {
    val candidates = ArrayList<BiosCandidate>()
    for ((folderId, folder) in index.folders) {
        for ((path, entry) in folder.entries) {
            if (mayBeBios(catalog, path.substringAfterLast('/'), entry.size)) {
                candidates +=
                    BiosCandidate(
                        BiosSource.RomFolder(folderId, path),
                        path.substringAfterLast('/'),
                        entry.size,
                        entry.crc,
                    )
            }
        }
    }
    return candidates
}

/** The outcome of reading the BIOS folder: [Unreachable] means nothing is known, keep the previous statuses. */
sealed interface BiosFolderPass {
    data class Listed(
        val candidates: List<BiosCandidate>,
    ) : BiosFolderPass

    data object Unreachable : BiosFolderPass
}

/**
 * Reads the files of [tree], subfolders included, that may be a BIOS of [catalog]. A folder that cannot be listed or a file
 * that cannot be read makes the whole pass [BiosFolderPass.Unreachable]: a partial answer could look like a removed BIOS.
 */
fun scanBiosFolder(
    tree: ReadTree,
    catalog: List<BiosEntry>,
): BiosFolderPass {
    val candidates = ArrayList<BiosCandidate>()
    try {
        collect(tree, tree.rootId, catalog, candidates)
    } catch (e: IOException) {
        return BiosFolderPass.Unreachable
    }
    return BiosFolderPass.Listed(candidates)
}

private fun collect(
    tree: ReadTree,
    dirId: String,
    catalog: List<BiosEntry>,
    candidates: MutableList<BiosCandidate>,
) {
    for (node in tree.children(dirId)) {
        if (node.name.startsWith(SCRATCH_PREFIX)) {
            continue
        }
        if (node.isFolder) {
            collect(tree, node.id, catalog, candidates)
        } else if (mayBeBios(catalog, node.name, node.size)) {
            candidates +=
                BiosCandidate(BiosSource.BiosFolder(node.id), node.name, node.size, crcOfNode(tree, node, catalog))
        }
    }
}

/** The CRC of the file; one that has no catalog size, nor the name of an entry without size, is not read, it is no BIOS: [NO_CRC] matches nothing. */
private fun crcOfNode(
    tree: ReadTree,
    node: TreeNode,
    catalog: List<BiosEntry>,
): Long {
    if (catalog.none {
            it.size == node.size ||
                (
                    it.size == null &&
                        it.fileName.equals(
                            node.name,
                            ignoreCase = true,
                        )
                )
        }
    ) {
        return NO_CRC
    }
    return tree.open(node.id).use { crcOf(it) }
}

private const val NO_CRC = -1L
