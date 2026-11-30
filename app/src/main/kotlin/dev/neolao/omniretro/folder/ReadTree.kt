package dev.neolao.omniretro.folder

import java.io.IOException
import java.io.InputStream

/** A file or folder of a [ReadTree]; [id] is opaque to callers. [lastModified] is in milliseconds. */
class TreeNode(
    val name: String,
    val id: String,
    val isFolder: Boolean,
    val size: Long,
    val lastModified: Long,
)

/** A read-only folder tree, free of Android types. Every failure, whatever the provider, is an [IOException]. */
interface ReadTree {
    val rootId: String

    /** The files and folders directly inside [dirId]. */
    @Throws(IOException::class)
    fun children(dirId: String): List<TreeNode>

    @Throws(IOException::class)
    fun open(id: String): InputStream
}
