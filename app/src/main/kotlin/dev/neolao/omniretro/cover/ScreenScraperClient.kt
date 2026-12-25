package dev.neolao.omniretro.cover

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

private const val CONNECT_TIMEOUT_MS = 15_000

// The service takes 10 s for a refusal, seen 2026-12-25.
private const val READ_TIMEOUT_MS = 30_000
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
    connection.connectTimeout = CONNECT_TIMEOUT_MS
    connection.readTimeout = READ_TIMEOUT_MS
    connection.setRequestProperty("User-Agent", "OmniRetro")
    return connection
}

/** All of [input], closed at the end; an [IOException] past 5 MiB, a [SocketTimeoutException] past [DEADLINE_NANOS] of reading. */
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
                throw SocketTimeoutException("The answer is too slow")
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
            lookupResultOf(connection)
        } finally {
            connection.disconnect()
        }
    }

private fun lookupResultOf(connection: HttpURLConnection): ScreenScraperResult {
    // Connected first, so that a connect timeout is no connection and a read timeout is no answer.
    try {
        connection.connect()
    } catch (_: IOException) {
        return ScreenScraperResult.Unreachable
    }
    try {
        return resultOfLookup(connection.responseCode) { readCapped(connection.inputStream).toString(Charsets.UTF_8) }
    } catch (failure: IOException) {
        return resultOfReadFailure(failure)
    }
}

/** Downloads the image at the HTTPS [address]; any failure is a result. */
suspend fun downloadImage(address: String): ImageResult =
    withContext(Dispatchers.IO) {
        val connection = open(address)
        if (connection == null) {
            return@withContext ImageResult.Failed
        }
        try {
            resultOfImage(connection.responseCode) { readCapped(connection.inputStream) }
        } catch (_: IOException) {
            ImageResult.Failed
        } finally {
            connection.disconnect()
        }
    }
