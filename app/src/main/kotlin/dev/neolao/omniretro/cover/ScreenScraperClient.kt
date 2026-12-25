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
): ScreenScraperResult {
    val address = lookupAddress(access, system, crc)
    if (address == null) {
        return ScreenScraperResult.Unreachable
    }
    return ask(address, { it }, ::lookupResultOf)
}

/** Asks ScreenScraper for the games of [system] called [text], on every system when it has no id; any failure is a result. */
suspend fun searchGames(
    access: ScreenScraperAccess,
    system: String,
    text: String,
): SearchResult = ask(searchAddress(access, system, text), ::searchEnded, ::searchResultOf)

/**
 * The answer at [address], by [parse] of its text or by [ended] of the result of any failure. The address holds the
 * passwords: no redirect may carry them elsewhere.
 */
private suspend fun <T> ask(
    address: String,
    ended: (ScreenScraperResult) -> T,
    parse: (String) -> T,
): T =
    withContext(Dispatchers.IO) {
        val connection = open(address)
        if (connection == null) {
            return@withContext ended(ScreenScraperResult.Unreachable)
        }
        connection.instanceFollowRedirects = false
        try {
            if (!tryConnect(connection)) {
                return@withContext ended(ScreenScraperResult.Unreachable)
            }
            try {
                val status = connection.responseCode
                answerOf(status, { readCapped(connection.inputStream).toString(Charsets.UTF_8) }, ended, parse)
            } catch (failure: IOException) {
                ended(resultOfReadFailure(failure))
            }
        } finally {
            connection.disconnect()
        }
    }

// Connected first, so that a connect timeout is no connection and a read timeout is no answer.
private fun tryConnect(connection: HttpURLConnection): Boolean {
    try {
        connection.connect()
    } catch (_: IOException) {
        return false
    }
    return true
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
