package dev.neolao.omniretro.settings

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import dev.neolao.omniretro.folder.StoreReadTree
import dev.neolao.omniretro.folder.TreeFolder
import dev.neolao.omniretro.library.RomFolderSource
import dev.neolao.omniretro.library.addRomFolder
import dev.neolao.omniretro.library.isGrantUnused
import dev.neolao.omniretro.library.replaceRomFolder
import java.io.IOException

private const val LOG_TAG = "OmniRetro"
private const val READ = Intent.FLAG_GRANT_READ_URI_PERMISSION

/** Serializes the changes of the ROM folder list, a read then a write of the preferences. */
private val romFoldersLock = Any()

enum class RomFolderResult { Done, Overlaps, NoAccess }

/** The identity of the tree behind a ROM folder URI, the same whatever the URI looks like. */
fun romFolderId(uri: String): String {
    val tree = Uri.parse(uri)
    return "${tree.authority}|${DocumentsContract.getTreeDocumentId(tree)}"
}

fun romFolderSource(
    resolver: ContentResolver,
    uri: String,
): RomFolderSource = RomFolderSource(romFolderId(uri), StoreReadTree.root(resolver, Uri.parse(uri)))

/** The name to show for a ROM folder; blocking, call off the main thread. */
fun romFolderName(
    resolver: ContentResolver,
    uri: String,
): String {
    try {
        return TreeFolder.root(resolver, Uri.parse(uri)).displayName()
    } catch (e: IOException) {
        return DocumentsContract.getTreeDocumentId(Uri.parse(uri))
    }
}

/**
 * Adds the picked [tree] to the ROM folders, or makes it replace the folder [replacing] in place.
 * Files are only ever read.
 */
fun chooseRomFolder(
    context: Context,
    tree: Uri,
    replacing: String?,
): RomFolderResult {
    synchronized(romFoldersLock) {
        val settings = Settings(context)
        val current = settings.romFolderUris
        val added = tree.toString()
        val updated =
            if (replacing == null) {
                addRomFolder(current, added, ::romFolderId)
            } else {
                replaceRomFolder(current, replacing, added, ::romFolderId)
            }
        if (updated == null) {
            return RomFolderResult.Overlaps
        }
        try {
            context.contentResolver.takePersistableUriPermission(tree, READ)
        } catch (e: SecurityException) {
            Log.w(LOG_TAG, "Cannot keep access to $tree", e)
            return RomFolderResult.NoAccess
        }
        settings.romFolderUris = updated
        if (replacing != null) {
            releaseIfUnused(context, replacing, updated)
        }
        return RomFolderResult.Done
    }
}

/** Forgets a ROM folder; its files are not touched. */
fun removeRomFolder(
    context: Context,
    uri: String,
) {
    synchronized(romFoldersLock) {
        val settings = Settings(context)
        val remaining = settings.romFolderUris - uri
        settings.romFolderUris = remaining
        releaseIfUnused(context, uri, remaining)
    }
}

private fun releaseIfUnused(
    context: Context,
    removed: String,
    remaining: List<String>,
) {
    val settings = Settings(context)
    if (!isGrantUnused(removed, remaining, settings.saveFolderUri, ::romFolderId)) {
        return
    }
    val config = settings.configFolderUri
    if (config != null && romFolderId(config) == romFolderId(removed)) {
        return
    }
    try {
        context.contentResolver.releasePersistableUriPermission(Uri.parse(removed), READ)
    } catch (e: SecurityException) {
        Log.w(LOG_TAG, "Cannot release access to $removed", e)
    }
}
