package dev.neolao.omniretro.rom

/** Bytes. */
internal const val CHD_HEADER_SIZE = 124

/** The bytes of one frame of a CD in a CHD: 2352 of sector and 96 of subcode. */
internal const val CHD_FRAME_BYTES = 2448

/** The codec tags a CHD lists in its header; a list that starts with [CODEC_NONE] has an uncompressed map. */
internal const val CODEC_NONE = "\u0000\u0000\u0000\u0000"
internal const val CODEC_CDLZ = "cdlz"
internal const val CODEC_CDZL = "cdzl"

private const val VERSION = 5
private const val MAX_HUNK_BYTES = 1 shl 20
private const val MAX_HUNKS = 1 shl 20
private const val CODEC_COUNT = 4
private const val CODEC_TAG_SIZE = 4
private const val CODECS_OFFSET = 16
private const val LOGICAL_BYTES_OFFSET = 32
private const val MAP_OFFSET = 40
private const val METADATA_OFFSET = 48
private const val HUNK_BYTES_OFFSET = 56
private const val UNIT_BYTES_OFFSET = 60
private val MAGIC = "MComprHD".toByteArray()

/**
 * The fields of the 124-byte header of a CHD v5 of a CD that the readers use, each bounded: [hunkCount] is at most
 * 2^20 and [hunkBytes] at most 1 MiB, whole frames. [codecs] are the four codec tags, [frameCount] the frames of the
 * disc, [mapOffset] and [metadataOffset] file offsets (the metadata one is 0 without metadata).
 */
internal class ChdHeader private constructor(
    val codecs: List<String>,
    val hunkBytes: Int,
    val frameCount: Long,
    val hunkCount: Int,
    val mapOffset: Long,
    val metadataOffset: Long,
) {
    companion object {
        /** The header in [bytes] (at least [CHD_HEADER_SIZE]); null when it is not the header of a v5 CHD of CD frames within the bounds. */
        fun parse(bytes: ByteArray): ChdHeader? {
            if (bytes.size < CHD_HEADER_SIZE || !bytes.copyOf(MAGIC.size).contentEquals(MAGIC)) {
                return null
            }
            if (bigEndian(bytes, 8, 4) != CHD_HEADER_SIZE.toLong() || bigEndian(bytes, 12, 4) != VERSION.toLong()) {
                return null
            }
            val hunkBytes = bigEndian(bytes, HUNK_BYTES_OFFSET, 4)
            val logicalBytes = bigEndian(bytes, LOGICAL_BYTES_OFFSET, 8)
            val mapOffset = bigEndian(bytes, MAP_OFFSET, 8)
            val wholeFrames = hunkBytes in CHD_FRAME_BYTES..MAX_HUNK_BYTES && hunkBytes % CHD_FRAME_BYTES == 0L
            if (bigEndian(bytes, UNIT_BYTES_OFFSET, 4) != CHD_FRAME_BYTES.toLong() || !wholeFrames) {
                return null
            }
            // Checked before any division: a size near the limits of a Long would overflow the hunk count.
            if (logicalBytes <= 0 || logicalBytes > MAX_HUNKS * hunkBytes || mapOffset < CHD_HEADER_SIZE) {
                return null
            }
            val hunkCount = ((logicalBytes + hunkBytes - 1) / hunkBytes).toInt()
            val codecs =
                (0 until CODEC_COUNT).map {
                    String(bytes, CODECS_OFFSET + it * CODEC_TAG_SIZE, CODEC_TAG_SIZE, Charsets.ISO_8859_1)
                }
            val frameCount = logicalBytes / CHD_FRAME_BYTES
            return ChdHeader(
                codecs,
                hunkBytes.toInt(),
                frameCount,
                hunkCount,
                mapOffset,
                bigEndian(bytes, METADATA_OFFSET, 8),
            )
        }
    }
}
