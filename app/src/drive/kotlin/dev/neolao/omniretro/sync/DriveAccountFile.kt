package dev.neolao.omniretro.sync

import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException

private const val REFRESH_TOKEN = "refresh_token"
private const val LAST_SYNC = "last_sync"

/** The player's sign-in; [lastSyncAt] is null before the first complete sync. */
data class DriveAccount(
    val refreshToken: String,
    val lastSyncAt: Long? = null,
)

/** The sign-in and the [SyncRecord] of this device, in [dir] of the private storage, which no Android backup copies. Blocking. */
class DriveFiles(
    private val dir: File,
) {
    private val accountFile = File(dir, "account.json")
    private val recordFile = File(dir, "record.json")

    /** Null when signed out, or when the file is garbled: the player signs in again. */
    fun account(): DriveAccount? {
        val text = read(accountFile)
        if (text == null) {
            return null
        }
        try {
            val json = JSONObject(text)
            var lastSync: Long? = null
            if (json.has(LAST_SYNC)) {
                lastSync = json.getLong(LAST_SYNC)
            }
            return DriveAccount(json.getString(REFRESH_TOKEN), lastSync)
        } catch (e: JSONException) {
            return null
        }
    }

    /** Throws [IOException] when it cannot be written. */
    fun keepAccount(account: DriveAccount) {
        val json = JSONObject().put(REFRESH_TOKEN, account.refreshToken)
        if (account.lastSyncAt != null) {
            json.put(LAST_SYNC, account.lastSyncAt)
        }
        write(accountFile, json.toString())
    }

    /** Forgets the sign-in and the record: another account may hold other files. */
    fun clear() {
        accountFile.delete()
        recordFile.delete()
    }

    fun record(folder: String): SyncRecord = decodeSyncRecord(read(recordFile).orEmpty(), folder)

    fun keepRecord(
        folder: String,
        record: SyncRecord,
    ) = write(recordFile, encodeSyncRecord(folder, record))

    private fun read(file: File): String? {
        try {
            if (file.exists()) {
                return file.readText()
            }
            return null
        } catch (e: IOException) {
            return null
        }
    }

    private fun write(
        file: File,
        text: String,
    ) {
        dir.mkdirs()
        val part = File(dir, "${file.name}.part")
        part.writeText(text)
        if (!part.renameTo(file)) {
            throw IOException("Cannot write $file")
        }
    }
}
