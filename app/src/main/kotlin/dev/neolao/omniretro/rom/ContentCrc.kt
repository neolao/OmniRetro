package dev.neolao.omniretro.rom

import java.io.InputStream
import java.util.zip.CRC32

internal const val SNES = "snes"
private const val COPIER_HEADER_SIZE = 512
private const val COPIER_BLOCK = 1024
private const val BUFFER_SIZE = 64 * 1024

/** The bytes to leave out of the content CRC: the 512-byte copier header of a SNES dump, whose size is 512 plus whole kilobytes. */
fun copierHeaderSize(
    system: String?,
    size: Long,
): Int {
    if (system == SNES && size % COPIER_BLOCK == COPIER_HEADER_SIZE.toLong()) {
        return COPIER_HEADER_SIZE
    }
    return 0
}

/** The unsigned CRC32 of everything [input] holds; the caller closes it. */
fun crcOf(input: InputStream): Long = contentCrc(input, null)

/**
 * The CRC32 database CRCs are made of: the whole content, or for a [system] with a copier header the content after it.
 * Streams once and decides from the number of bytes actually read, whatever size a provider reports; the caller closes it.
 */
fun contentCrc(
    input: InputStream,
    system: String?,
): Long {
    val whole = CRC32()
    val afterHeader = CRC32()
    val buffer = ByteArray(BUFFER_SIZE)
    var total = 0L
    var toSkip = COPIER_HEADER_SIZE
    while (true) {
        val count = input.read(buffer)
        if (count < 0) {
            break
        }
        whole.update(buffer, 0, count)
        val skip = minOf(toSkip, count)
        afterHeader.update(buffer, skip, count - skip)
        toSkip -= skip
        total += count
    }
    if (copierHeaderSize(system, total) > 0) {
        return afterHeader.value
    }
    return whole.value
}
