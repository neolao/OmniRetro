package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.CONFLICT_MARK
import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import java.io.IOException

/**
 * The file at [path] (names joined by `/`, relative to the root of [tree]), found by walking the
 * names whatever the provider's ids are; null when a segment is missing or a file stands for a folder.
 */
@Throws(IOException::class)
fun findGame(
    tree: ReadTree,
    path: String,
): TreeNode? {
    val names = path.split('/')
    var dirId = tree.rootId
    for ((position, name) in names.withIndex()) {
        val child = tree.children(dirId).firstOrNull { it.name == name }
        if (child == null) {
            return null
        }
        val isLast = position == names.lastIndex
        if (child.isFolder == isLast) {
            return null
        }
        if (isLast) {
            return child
        }
        dirId = child.id
    }
    return null
}

/** The files and folders next to the file at [path] (see [findGame]); empty when a folder of the path is missing. */
@Throws(IOException::class)
fun siblingsOf(
    tree: ReadTree,
    path: String,
): List<TreeNode> {
    var dirId = tree.rootId
    for (name in path.split('/').dropLast(1)) {
        val folder = tree.children(dirId).firstOrNull { it.name == name && it.isFolder }
        if (folder == null) {
            return emptyList()
        }
        dirId = folder.id
    }
    return tree.children(dirId)
}

/** Whether the library skips [name]: a hidden file, a Synology `@eaDir`, or a Syncthing conflict copy. */
fun isIgnoredName(name: String): Boolean = name.startsWith(".") || name == "@eaDir" || name.contains(CONFLICT_MARK)
