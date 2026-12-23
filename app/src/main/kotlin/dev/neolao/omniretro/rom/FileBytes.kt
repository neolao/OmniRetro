package dev.neolao.omniretro.rom

import java.io.EOFException
import java.io.IOException
import java.io.InputStream

/** Opens the file again from its start each time it is called; the caller closes the stream. */
typealias OpenFile = () -> InputStream

private const val MAX_DISCARDED = 4L * 1024 * 1024
private const val DISCARD_BUFFER = 8 * 1024

/**
 * The bytes [length] at [offset] of the file, or null when [offset] or [length] is negative or a stream that cannot
 * skip would have to read more than 4 MiB to reach [offset]. Fails with [EOFException] when the file ends before the
 * bytes: it may be a copy still going on, which the caller reads again later.
 * Reads from a new stream, skipping to the offset: a provider may skip less than asked, or nothing, in which case
 * the bytes are read and dropped.
 */
@Throws(IOException::class)
fun readAt(
    open: OpenFile,
    offset: Long,
    length: Int,
): ByteArray? {
    if (offset < 0 || length < 0) {
        return null
    }
    open().use { input ->
        if (!skipTo(input, offset)) {
            return null
        }
        return readExactly(input, length)
    }
}

private fun skipTo(
    input: InputStream,
    offset: Long,
): Boolean {
    var remaining = offset
    var discarded = 0L
    val scratch = ByteArray(DISCARD_BUFFER)
    while (remaining > 0) {
        val skipped = input.skip(remaining)
        if (skipped > 0) {
            remaining -= skipped
            continue
        }
        if (discarded >= MAX_DISCARDED) {
            return false
        }
        val count = input.read(scratch, 0, minOf(remaining, scratch.size.toLong()).toInt())
        if (count < 0) {
            throw EOFException("The file ends before offset $offset")
        }
        if (count == 0) {
            return false
        }
        remaining -= count
        discarded += count
    }
    return true
}

private fun readExactly(
    input: InputStream,
    length: Int,
): ByteArray? {
    val bytes = ByteArray(length)
    var done = 0
    while (done < length) {
        val count = input.read(bytes, done, length - done)
        if (count < 0) {
            throw EOFException("The file ends before $length bytes")
        }
        if (count == 0) {
            return null
        }
        done += count
    }
    return bytes
}
