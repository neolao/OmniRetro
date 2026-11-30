package dev.neolao.omniretro.folder

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException
import java.io.InputStream

/** A [ReadTree] over a folder picked with the system folder picker, through a [DocumentStore]. */
class StoreReadTree internal constructor(
    private val store: DocumentStore,
    override val rootId: String,
) : ReadTree {
    override fun children(dirId: String): List<TreeNode> {
        val found = guarded { store.children(dirId) }
        if (found == null) {
            throw IOException("Cannot list $dirId")
        }
        return found.map { TreeNode(it.name, it.id, it.isFolder, it.size, it.lastModified) }
    }

    override fun open(id: String): InputStream {
        val input = guarded { store.open(id) }
        if (input == null) {
            throw IOException("Cannot open $id")
        }
        return input
    }

    companion object {
        /** The tree rooted at the picked folder [tree]. */
        fun root(
            resolver: ContentResolver,
            tree: Uri,
        ): StoreReadTree =
            StoreReadTree(
                ResolverDocumentStore(resolver, tree),
                DocumentsContract.getTreeDocumentId(tree),
            )
    }
}
