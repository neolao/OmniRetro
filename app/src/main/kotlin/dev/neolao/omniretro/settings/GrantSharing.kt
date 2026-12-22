package dev.neolao.omniretro.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/** The grants other folder roles still need on a tree: [read] alone, or [write] too (which implies read). */
data class GrantNeeds(
    val read: Boolean,
    val write: Boolean,
)

/**
 * What the other roles still need of the tree [releasedId] once a role releases it. The save and config folders
 * hold read and write grants, the ROM and BIOS folders hold read grants. Each argument is a tree id, null when
 * the role has no folder; the released role must already be absent from them.
 */
fun grantsStillNeeded(
    releasedId: String,
    saveId: String?,
    configId: String?,
    romIds: List<String>,
    biosId: String?,
): GrantNeeds {
    val write = saveId == releasedId || configId == releasedId
    val read = write || biosId == releasedId || romIds.contains(releasedId)
    return GrantNeeds(read, write)
}

private const val READ_FLAG = Intent.FLAG_GRANT_READ_URI_PERMISSION
private const val WRITE_FLAG = Intent.FLAG_GRANT_WRITE_URI_PERMISSION

/**
 * Releases the grants of [uri] that [held] names and that no other folder role needs. The role that releases
 * [uri] must already be gone from the settings.
 */
fun releaseUnneededGrant(
    context: Context,
    uri: String,
    held: Int,
) {
    // An own tree holds no system grant: its access is the storage access of the app.
    if (isOwnTree(context, Uri.parse(uri))) {
        return
    }
    val settings = Settings(context)
    val id = romFolderId(uri)
    val needed =
        grantsStillNeeded(
            id,
            settings.saveFolderUri?.let(::romFolderId),
            settings.configFolderUri?.let(::romFolderId),
            settings.romFolderUris.map(::romFolderId),
            settings.biosFolderUri?.let(::romFolderId),
        )
    var flags = 0
    if (!needed.read) {
        flags = flags or READ_FLAG
    }
    if (!needed.write) {
        flags = flags or WRITE_FLAG
    }
    flags = flags and held
    if (flags == 0) {
        return
    }
    try {
        context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), flags)
    } catch (e: SecurityException) {
        Log.w("OmniRetro", "Cannot release access to $uri", e)
    }
}
