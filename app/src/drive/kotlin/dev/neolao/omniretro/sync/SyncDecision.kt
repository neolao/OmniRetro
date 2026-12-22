package dev.neolao.omniretro.sync

import java.security.MessageDigest

enum class SyncAction { Skip, Upload, Download, ConflictKeepLocal, ConflictKeepRemote }

/**
 * What to do with one file, from the MD5 of its [local] and [remote] contents (null when absent) and the one both had
 * after the last sync ([known], null when never synced). A deletion is neither carried to the other side nor undone.
 */
fun decideSync(
    local: String?,
    localModified: Long?,
    remote: String?,
    remoteModified: Long,
    known: String?,
): SyncAction {
    if (local == remote) {
        return SyncAction.Skip
    }
    val localChanged = local != null && local != known
    val remoteChanged = remote != null && remote != known
    if (localChanged && remoteChanged) {
        if (localModified != null && localModified >= remoteModified) {
            return SyncAction.ConflictKeepLocal
        }
        return SyncAction.ConflictKeepRemote
    }
    if (localChanged) {
        return SyncAction.Upload
    }
    if (remoteChanged) {
        return SyncAction.Download
    }
    return SyncAction.Skip
}

/** The digest Drive gives of a file, as lowercase hexadecimal. */
fun md5Of(bytes: ByteArray): String =
    MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
