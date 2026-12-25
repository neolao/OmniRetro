package dev.neolao.omniretro.cover

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val CHECK_TIMEOUT_MS = 5_000

/** Whether libretro-thumbnails holds the box art at an address. */
enum class LibretroCover {
    Present,
    Absent,

    /** The server did not say: a network failure or another status. */
    Unknown,
}

fun libretroCoverOf(status: Int): LibretroCover =
    when (status) {
        HttpURLConnection.HTTP_OK -> LibretroCover.Present
        HttpURLConnection.HTTP_NOT_FOUND -> LibretroCover.Absent
        else -> LibretroCover.Unknown
    }

/** Asks GitHub, not ScreenScraper, whether the image at [address] exists: a HEAD request, no body read. */
suspend fun checkLibretroCover(address: String): LibretroCover =
    withContext(Dispatchers.IO) {
        try {
            libretroCoverOf(headStatus(address))
        } catch (_: IOException) {
            LibretroCover.Unknown
        }
    }

/**
 * A HEAD that was answered leaves its connection open: it goes back to the pool and the check of the next game reuses
 * it. One that failed is closed.
 */
private fun headStatus(address: String): Int {
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "HEAD"
        connection.connectTimeout = CHECK_TIMEOUT_MS
        connection.readTimeout = CHECK_TIMEOUT_MS
        return connection.responseCode
    } catch (failure: IOException) {
        connection.disconnect()
        throw failure
    }
}
