package dev.neolao.omniretro.cover

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TIMEOUT_MS = 15_000
private const val MAX_BYTES = 5 * 1024 * 1024
private const val BUFFER_BYTES = 16 * 1024
private const val DEADLINE_NANOS = 60_000_000_000L
private const val HTTPS_PREFIX = "https://"

/** Null when [address] is not an HTTPS address or cannot be opened. Nothing here logs: addresses hold passwords. */
private fun open(address: String): HttpURLConnection? {
    if (!address.startsWith(HTTPS_PREFIX)) {
        return null
    }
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

/** All of [input], closed at the end; an [IOException] past 5 MiB or [DEADLINE_NANOS] of reading. */
internal fun readCapped(input: InputStream): ByteArray {
    val deadline = System.nanoTime() + DEADLINE_NANOS
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_BYTES)
    input.use {
        while (true) {
            val count = it.read(buffer)
            if (count < 0) {
                return output.toByteArray()
            }
            output.write(buffer, 0, count)
            if (output.size() > MAX_BYTES) {
                throw IOException("The answer is too large")
            }
            if (System.nanoTime() > deadline) {
                throw IOException("The answer is too slow")
            }
        }
    }
}

/** Asks ScreenScraper for the cover of the game of [system] with content CRC [crc]; any failure is a result. */
suspend fun lookupCover(
    access: ScreenScraperAccess,
    system: String,
    crc: Long,
): ScreenScraperResult =
    withContext(Dispatchers.IO) {
        val address = lookupAddress(access, system, crc)
        if (address == null) {
            return@withContext ScreenScraperResult.Unreachable
        }
        val connection = open(address)
        if (connection == null) {
            return@withContext ScreenScraperResult.Unreachable
        }
        // The address holds the passwords: no redirect may carry them elsewhere.
        connection.instanceFollowRedirects = false
        try {
            resultOfLookup(connection.responseCode) { readCapped(connection.inputStream).toString(Charsets.UTF_8) }
        } catch (_: IOException) {
            ScreenScraperResult.Unreachable
        } finally {
            connection.disconnect()
        }
    }

/** The bytes of the image at the HTTPS [address]; null when it fails, is not an image or is over 5 MiB. */
suspend fun downloadImage(address: String): ByteArray? =
    withContext(Dispatchers.IO) {
        val connection = open(address)
        if (connection == null) {
            return@withContext null
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }
            val bytes = readCapped(connection.inputStream)
            if (!isImage(bytes)) {
                return@withContext null
            }
            bytes
        } catch (_: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }
