package dev.neolao.omniretro.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.TreeFolder
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.save.CopyReport
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.SaveRoot
import dev.neolao.omniretro.save.chooseFolder
import dev.neolao.omniretro.save.copyAllSaves
import dev.neolao.omniretro.save.countSaves
import dev.neolao.omniretro.save.resolveSaveRoot
import java.io.File
import java.io.IOException

private const val LOG_TAG = "OmniRetro"
private const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

private fun appSaves(context: Context) = FileFolder(File(context.filesDir, "saves"))

/**
 * Where saves go now. Blocking: call off the main thread, under the save lock when about to read
 * or write a save.
 */
fun saveRoot(context: Context): SaveRoot {
    val stored = Settings(context).saveFolderUri
    val resolver = context.contentResolver
    val permitted =
        resolver.persistedUriPermissions.any {
            it.uri.toString() == stored && it.isReadPermission && it.isWritePermission
        }
    return resolveSaveRoot(stored, appSaves(context), permitted) { uri ->
        val root = TreeFolder.root(resolver, Uri.parse(uri))
        SaveRoot.Chosen(root, root.displayName())
    }
}

/**
 * Adopts the folder picked as [tree] for saves, if it passes the write probe; the previous folder's
 * saves are not touched. Blocking: call off the main thread, under the save lock.
 */
fun chooseSaveFolder(
    context: Context,
    tree: Uri,
): FolderChoice {
    val resolver = context.contentResolver
    val settings = Settings(context)
    try {
        resolver.takePersistableUriPermission(tree, READ_WRITE)
    } catch (e: SecurityException) {
        Log.w(LOG_TAG, "Cannot keep access to $tree", e)
        return FolderChoice.Refused
    }
    return chooseFolder(
        TreeFolder.root(resolver, tree),
        tree.toString(),
        settings.saveFolderUri,
        { settings.saveFolderUri = it },
        { releaseGrant(context, it) },
    )
}

private fun releaseGrant(
    context: Context,
    uri: String,
) {
    // A ROM folder on the same tree still needs the read grant.
    val settings = Settings(context)
    val config = settings.configFolderUri
    if (config != null && romFolderId(config) == romFolderId(uri)) {
        return
    }
    val isRomFolder = settings.romFolderUris.any { romFolderId(it) == romFolderId(uri) }
    val flags = if (isRomFolder) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else READ_WRITE
    try {
        context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), flags)
    } catch (e: SecurityException) {
        Log.w(LOG_TAG, "Cannot release access to $uri", e)
    }
}

/** How many saves app storage holds; 0 when they cannot be listed. Blocking, under the save lock. */
fun countAppSaves(context: Context): Int {
    try {
        return countSaves(appSaves(context), KNOWN_SYSTEMS)
    } catch (e: IOException) {
        Log.w(LOG_TAG, "Cannot count the app storage saves", e)
        return 0
    }
}

/**
 * Copies the app storage saves into the chosen folder; null when it cannot be reached or a source
 * cannot be listed. Blocking, under the save lock.
 */
fun copyAppSavesToChosenFolder(context: Context): CopyReport? {
    val root = saveRoot(context)
    if (root !is SaveRoot.Chosen) {
        return null
    }
    try {
        return copyAllSaves(appSaves(context), root.folder, KNOWN_SYSTEMS)
    } catch (e: IOException) {
        Log.w(LOG_TAG, "Cannot copy the app storage saves", e)
        return null
    }
}
