package dev.neolao.omniretro.library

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
