package dev.neolao.omniretro.rom

import java.io.InputStream
import java.util.zip.CRC32

private const val BUFFER_SIZE = 64 * 1024

/** What a header of a dump looks like: how many leading bytes it may take from [head], and whether it really is one. */
private sealed interface HeaderRule {
    /** The bytes to leave out at the start, given the first bytes [head] of the file. */
    fun candidateSize(head: ByteArray): Int

    /** Whether the [candidate] bytes are a header, once the file's [total] size is known. */
    fun isHeader(
        candidate: Int,
        total: Long,
    ): Boolean

    /** No header: nothing is left out. */
    data object None : HeaderRule {
        override fun candidateSize(head: ByteArray): Int = 0

        override fun isHeader(
            candidate: Int,
            total: Long,
        ): Boolean = false
    }

    /** A copier header: the file is [size] bytes more than whole [block]s. */
    data class Copier(
        val size: Int,
        val block: Int,
    ) : HeaderRule {
        override fun candidateSize(head: ByteArray): Int = size

        override fun isHeader(
            candidate: Int,
            total: Long,
        ): Boolean = total % block == size.toLong()
    }

    /** A header of [size] bytes that starts with [text] at [offset]. */
    data class Signature(
        val size: Int,
        val text: String,
        val offset: Int,
    ) : HeaderRule {
        override fun candidateSize(head: ByteArray): Int {
            if (head.toString(Charsets.ISO_8859_1).startsWith(text, offset)) {
                return size
            }
            return 0
        }

        override fun isHeader(
            candidate: Int,
            total: Long,
        ): Boolean = candidate > 0
    }
}

/** The systems whose dumps may carry a header the database leaves out (ADR 025), with how to tell it. */
private val HEADER_RULES: Map<String, HeaderRule> =
    mapOf(
        "snes" to HeaderRule.Copier(512, 1024),
        "pce" to HeaderRule.Copier(512, 8192),
        "atari7800" to HeaderRule.Signature(128, "ATARI7800", 1),
        "lynx" to HeaderRule.Signature(64, "LYNX", 0),
    )

/** How many leading bytes tell a signature header. */
private val PROBE_SIZE: Int =
    HEADER_RULES.values.filterIsInstance<HeaderRule.Signature>().maxOf { it.offset + it.text.length }

/** True for a system whose dumps may carry a header the database leaves out, so a stored zip CRC cannot stand for the content. */
fun mayHaveHeader(system: String): Boolean = system in HEADER_RULES

/** The first bytes of [input], fewer when it ends sooner; read in a loop because a stream may return fewer than asked. */
private fun readProbe(input: InputStream): ByteArray {
    val probe = ByteArray(PROBE_SIZE)
    var filled = 0
    while (filled < probe.size) {
        val count = input.read(probe, filled, probe.size - filled)
        if (count < 0) {
            break
        }
        filled += count
    }
    return probe.copyOf(filled)
}

/** The unsigned CRC32 of everything [input] holds; the caller closes it. */
fun crcOf(input: InputStream): Long = contentCrc(input, null)

/**
 * The CRC32 database CRCs are made of: the whole content, or for a [system] with a header the content after it
 * (a SNES or PC Engine copier header, a 7800 or Lynx header). Streams once and decides from the bytes actually read, whatever size
 * a provider reports; the caller closes it.
 */
fun contentCrc(
    input: InputStream,
    system: String?,
): Long {
    val whole = CRC32()
    val afterHeader = CRC32()
    val rule = HEADER_RULES[system] ?: HeaderRule.None
    val head = readProbe(input)
    val headerSize = rule.candidateSize(head)
    var toSkip = headerSize
    var total = 0L

    fun feed(
        bytes: ByteArray,
        count: Int,
    ) {
        whole.update(bytes, 0, count)
        val skip = minOf(toSkip, count)
        afterHeader.update(bytes, skip, count - skip)
        toSkip -= skip
        total += count
    }

    feed(head, head.size)
    val buffer = ByteArray(BUFFER_SIZE)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) {
            break
        }
        feed(buffer, count)
    }
    if (rule.isHeader(headerSize, total)) {
        return afterHeader.value
    }
    return whole.value
}
