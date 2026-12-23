package dev.neolao.omniretro.home

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private const val CHUNK_BYTES = 64 * 1024

/** The bytes of the document the player picked, or null when it cannot be read or holds more than [limit] bytes. */
fun readPickedDocument(
    resolver: ContentResolver,
    uri: Uri,
    limit: Int,
): ByteArray? {
    try {
        val stream = resolver.openInputStream(uri)
        if (stream == null) {
            return null
        }
        return stream.use { readWithin(it, limit) }
    } catch (_: IOException) {
        return null
    } catch (_: SecurityException) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    } catch (_: IllegalStateException) {
        return null
    } catch (_: UnsupportedOperationException) {
        return null
    }
}

/** All of [stream], or null as soon as it goes over [limit] bytes. */
internal fun readWithin(
    stream: InputStream,
    limit: Int,
): ByteArray? {
    val read = ByteArrayOutputStream()
    val chunk = ByteArray(CHUNK_BYTES)
    var count = stream.read(chunk)
    while (count >= 0) {
        if (read.size() + count > limit) {
            return null
        }
        read.write(chunk, 0, count)
        count = stream.read(chunk)
    }
    return read.toByteArray()
}
