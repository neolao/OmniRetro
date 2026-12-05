package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class FakeFile(
    val bytes: ByteArray,
    val lastModified: Long = 1L,
)

/** In-memory tree: node ids are slash paths, the root is "". Counts every [open]. */
class FakeReadTree(
    val files: MutableMap<String, FakeFile> = mutableMapOf(),
) : ReadTree {
    val opened = mutableListOf<String>()
    val unreadable = mutableSetOf<String>()
    val unlistable = mutableSetOf<String>()

    /** Files whose stream throws an IOException after this many bytes. */
    val breaksAfter = mutableMapOf<String, Int>()

    override val rootId = ""

    fun put(
        path: String,
        bytes: ByteArray,
        lastModified: Long = 1L,
    ) {
        files[path] = FakeFile(bytes, lastModified)
    }

    override fun children(dirId: String): List<TreeNode> {
        if (dirId in unlistable) {
            throw IOException("cannot list $dirId")
        }
        val prefix = if (dirId.isEmpty()) "" else "$dirId/"
        val nodes = LinkedHashMap<String, TreeNode>()
        for ((path, file) in files) {
            if (!path.startsWith(prefix)) continue
            val rest = path.removePrefix(prefix)
            val name = rest.substringBefore('/')
            if (rest.contains('/')) {
                nodes[name] = TreeNode(name, prefix + name, true, 0, 0)
            } else {
                nodes[name] = TreeNode(name, path, false, file.bytes.size.toLong(), file.lastModified)
            }
        }
        return nodes.values.toList()
    }

    override fun open(id: String): InputStream {
        opened += id
        if (id in unreadable) {
            throw IOException("cannot read $id")
        }
        val bytes = files.getValue(id).bytes
        val limit = breaksAfter[id]
        if (limit == null) {
            return ByteArrayInputStream(bytes)
        }
        return BreakingStream(bytes, limit)
    }
}

private class BreakingStream(
    bytes: ByteArray,
    private val limit: Int,
) : InputStream() {
    private val source = ByteArrayInputStream(bytes)
    private var count = 0

    override fun read(): Int {
        if (count >= limit) {
            throw IOException("stream broken")
        }
        count++
        return source.read()
    }
}
