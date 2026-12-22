package dev.neolao.omniretro.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST_URL = "https://api.github.com/repos/neolao/OmniRetro/releases/latest"
private const val TIMEOUT_MS = 15_000
private const val BUFFER_BYTES = 64 * 1024

/** What asking GitHub for the latest release gave. */
sealed interface Fetch {
    /** GitHub answered: [release] is null when there is no installable final release. */
    data class Fetched(
        val release: Release?,
    ) : Fetch

    data object Unreachable : Fetch
}

/** Null when [address] cannot even be opened. */
private fun open(address: String): HttpURLConnection? {
    val connection: HttpURLConnection
    try {
        connection = URL(address).openConnection() as HttpURLConnection
    } catch (_: IOException) {
        return null
    }
    connection.connectTimeout = TIMEOUT_MS
    connection.readTimeout = TIMEOUT_MS
    connection.setRequestProperty("User-Agent", "OmniRetro")
    return connection
}

/** Maps the HTTP [status] of the latest-release call to its result; [readBody] is only called on a 200. */
fun fetchResult(
    status: Int,
    abi: DeviceAbi,
    readBody: () -> String,
): Fetch {
    if (status == HttpURLConnection.HTTP_NOT_FOUND) {
        return Fetch.Fetched(null)
    }
    if (status != HttpURLConnection.HTTP_OK) {
        return Fetch.Unreachable
    }
    try {
        return Fetch.Fetched(parseLatestRelease(readBody(), abi))
    } catch (_: IOException) {
        return Fetch.Unreachable
    }
}

/** Asks GitHub for the latest final release; any network failure or refusal is [Fetch.Unreachable]. */
suspend fun fetchLatest(): Fetch =
    withContext(Dispatchers.IO) {
        val connection = open(LATEST_URL)
        if (connection == null) {
            return@withContext Fetch.Unreachable
        }
        try {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            fetchResult(
                connection.responseCode,
                deviceAbi(),
            ) { connection.inputStream.bufferedReader().use { it.readText() } }
        } catch (_: IOException) {
            Fetch.Unreachable
        } finally {
            connection.disconnect()
        }
    }

/**
 * Downloads the APK of [release] to [target], reporting the bytes received; false when it fails or is incomplete.
 * Nothing is left behind on failure or cancellation.
 */
suspend fun download(
    release: Release,
    target: File,
    onProgress: (Long) -> Unit,
): Boolean =
    withContext(Dispatchers.IO) {
        target.delete()
        val connection = open(release.apkUrl)
        if (connection == null) {
            return@withContext false
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext false
            }
            saveStream(connection.inputStream, release.apkSize, target, onProgress)
        } catch (_: IOException) {
            false
        } finally {
            connection.disconnect()
        }
    }

/**
 * Copies [input] to [target] through a temporary file of its own, renamed once exactly [size] bytes came;
 * false otherwise. An older [target] is removed first; the temporary file never outlives the call.
 */
suspend fun saveStream(
    input: InputStream,
    size: Long,
    target: File,
    onProgress: (Long) -> Unit,
): Boolean {
    target.delete()
    val folder = target.absoluteFile.parentFile
    folder.mkdirs()
    val part = File.createTempFile("OmniRetro-update", ".part", folder)
    try {
        val received = copy(input, part, onProgress)
        return received == size && part.renameTo(target)
    } catch (_: IOException) {
        return false
    } finally {
        part.delete()
    }
}

private suspend fun copy(
    input: InputStream,
    part: File,
    onProgress: (Long) -> Unit,
): Long {
    var received = 0L
    val buffer = ByteArray(BUFFER_BYTES)
    input.use {
        part.outputStream().use { output ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) {
                    break
                }
                output.write(buffer, 0, count)
                received += count
                onProgress(received)
            }
        }
    }
    return received
}
