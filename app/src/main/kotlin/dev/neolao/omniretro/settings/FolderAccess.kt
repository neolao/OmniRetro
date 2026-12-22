package dev.neolao.omniretro.settings

import android.content.Context
import android.net.Uri
import android.util.Log
import dev.neolao.omniretro.folder.FOLDER_AUTHORITY_SUFFIX
import dev.neolao.omniretro.folder.hasStorageAccess

private const val LOG_TAG = "OmniRetro"

/** The authority of the app's own documents provider, the one of the folders chosen in its folder browser. */
fun folderAuthority(packageName: String): String = packageName + FOLDER_AUTHORITY_SUFFIX

/**
 * Keeps access to the tree whose authority is [authority]: an own tree needs no grant, it is kept while
 * [storageGranted]; any other asks the system with [takeGrant], which says whether it accepted.
 */
internal fun keepAccessRule(
    authority: String?,
    ownAuthority: String,
    storageGranted: () -> Boolean,
    takeGrant: () -> Boolean,
): Boolean {
    if (authority == ownAuthority) {
        return storageGranted()
    }
    return takeGrant()
}

/** Whether access to a tree is held: for an own tree while [storageGranted], else when the system [holdsGrant]. */
internal fun hasAccessRule(
    authority: String?,
    ownAuthority: String,
    storageGranted: () -> Boolean,
    holdsGrant: () -> Boolean,
): Boolean {
    if (authority == null) {
        return false
    }
    if (authority == ownAuthority) {
        return storageGranted()
    }
    return holdsGrant()
}

/** Whether [tree] is a folder of the app's own browser, which no system grant covers. */
fun isOwnTree(
    context: Context,
    tree: Uri,
): Boolean = tree.authority == folderAuthority(context.packageName)

/**
 * Keeps the access to the picked [tree] over restarts, with the grant [flags]; false when it is refused, or when
 * the storage access behind an own tree is not granted.
 */
fun keepAccess(
    context: Context,
    tree: Uri,
    flags: Int,
): Boolean =
    keepAccessRule(tree.authority, folderAuthority(context.packageName), { hasStorageAccess(context) }) {
        try {
            context.contentResolver.takePersistableUriPermission(tree, flags)
            true
        } catch (e: SecurityException) {
            Log.w(LOG_TAG, "Cannot keep access to $tree", e)
            false
        }
    }

/** Whether the app still has read access, and [write] access too when asked, to the stored folder [uri]. */
fun hasAccess(
    context: Context,
    uri: String?,
    write: Boolean,
): Boolean {
    var authority: String? = null
    if (uri != null) {
        authority = Uri.parse(uri).authority
    }
    return hasAccessRule(authority, folderAuthority(context.packageName), { hasStorageAccess(context) }) {
        context.contentResolver.persistedUriPermissions.any {
            it.uri.toString() == uri && it.isReadPermission && (!write || it.isWritePermission)
        }
    }
}
