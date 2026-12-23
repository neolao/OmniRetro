package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.CUE
import dev.neolao.omniretro.rom.DISC_IMAGE_EXTENSIONS
import dev.neolao.omniretro.rom.discSerial
import dev.neolao.omniretro.rom.extensionOf
import dev.neolao.omniretro.rom.openDiscImage
import java.io.IOException

/**
 * The serial of the disc game [entry] of [node], read from the header of its image; null when it cannot be read now.
 * A `.cue` is read through the first file it lists, looked up in [siblings] (the files of its folder by lowercase
 * name, the first of two names kept, as the launch does) with the name as written; empty when it lists none, null
 * while that file is not there yet. A `.chd` or `.iso` is read itself. Any other file (an `.m3u`, whose first disc
 * has an entry of its own, a `.pbp`, a `.cso`) has no serial the app reads: empty.
 * Fails with an end of file when the image ends before the bytes it needs: it may still be copied.
 */
@Throws(IOException::class)
fun readDiscSerial(
    tree: ReadTree,
    node: TreeNode,
    entry: LibraryEntry,
    siblings: Map<String, TreeNode>,
): String? {
    val system = checkNotNull(entry.system)
    val extension = extensionOf(node.name)
    if (extension == CUE) {
        val listed = entry.references.firstOrNull() ?: return ""
        val track = siblings[listed.lowercase()] ?: return null
        return serialOf(tree, track, system)
    }
    if (extension in DISC_IMAGE_EXTENSIONS) {
        return serialOf(tree, node, system)
    }
    return ""
}

private fun serialOf(
    tree: ReadTree,
    file: TreeNode,
    system: String,
): String {
    val image = openDiscImage(file.name) { tree.open(file.id) } ?: return ""
    return discSerial(system, image)
}
