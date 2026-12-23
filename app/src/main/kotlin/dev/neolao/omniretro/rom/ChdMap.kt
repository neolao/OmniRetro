package dev.neolao.omniretro.rom

/** How a hunk is stored; the first four are the codecs of the header, in its order. */
internal object ChdHunkType {
    const val LAST_CODEC = 3
    const val UNCOMPRESSED = 4
    const val SELF = 5
    const val PARENT = 6
}

/** Where each hunk of a CHD is: [types] the [ChdHunkType], [offsets] the file offset (the hunk number for SELF), [lengths] the stored size. */
internal class ChdMap(
    val types: ByteArray,
    val offsets: LongArray,
    val lengths: IntArray,
) {
    val hunkCount: Int get() = types.size
}

private const val RLE_SMALL = 7
private const val RLE_LARGE = 8

// The two compressed-map types that repeat the last referred hunk: the same one, or the next one.
private const val SELF_SAME = 9
private const val SELF_NEXT = 10
private const val CODE_COUNT = 16
private const val CODE_KEY_SHIFT = 16

// A long run of one type is its two extra codes as a number of 0 to 255, plus the 18 that a short run cannot reach.
private const val LONG_RUN_BASE = 18
private const val LONG_RUN_HIGH_SHIFT = 4
private const val MAX_CODE_BITS = 8
private const val CODE_LENGTH_BITS = 4
private const val MAX_FIELD_BITS = 31
private const val CRC_BITS = 16

/** The map is not what a CHD writes: a code table that cannot exist, a field too wide, a stream that ends early. */
private class CorruptMap : Exception()

/** The uncompressed map of a CHD v5 whose codecs list is empty: one big-endian number of hunks from the start of the file per hunk. */
internal fun uncompressedChdMap(
    bytes: ByteArray,
    hunkBytes: Int,
): ChdMap {
    val count = bytes.size / 4
    val offsets = LongArray(count)
    for (hunk in 0 until count) {
        offsets[hunk] = bigEndian(bytes, hunk * 4, 4) * hunkBytes
    }
    return ChdMap(ByteArray(count) { ChdHunkType.UNCOMPRESSED.toByte() }, offsets, IntArray(count) { hunkBytes })
}

/** The size of the header of a compressed map; its first four bytes tell the size of the data after it. */
internal const val CHD_MAP_HEADER_SIZE = 16

/** The compressed map of [hunkCount] hunks: [bytes] is the 16-byte map header then its Huffman-coded data. Null when it is corrupt. */
internal fun compressedChdMap(
    bytes: ByteArray,
    hunkCount: Int,
    hunkBytes: Int,
): ChdMap? {
    try {
        return decodeMap(bytes, hunkCount, hunkBytes)
    } catch (e: CorruptMap) {
        return null
    }
}

private fun decodeMap(
    bytes: ByteArray,
    hunkCount: Int,
    hunkBytes: Int,
): ChdMap {
    val lengthBits = bytes[12].toInt() and 0xFF
    val selfBits = bytes[13].toInt() and 0xFF
    val parentBits = bytes[14].toInt() and 0xFF
    if (lengthBits > MAX_FIELD_BITS || selfBits > MAX_FIELD_BITS || parentBits > MAX_FIELD_BITS) {
        throw CorruptMap()
    }
    val bits = MapBits(bytes, CHD_MAP_HEADER_SIZE)
    val tree = HuffmanTree.read(bits)
    val types = typeList(bits, tree, hunkCount)
    val offsets = LongArray(hunkCount)
    val lengths = IntArray(hunkCount)
    var current = bigEndian(bytes, 4, 6)
    var lastSelf = 0L
    for (hunk in 0 until hunkCount) {
        when (val type = types[hunk].toInt()) {
            in 0..ChdHunkType.LAST_CODEC -> {
                val length = bits.read(lengthBits)
                offsets[hunk] = current
                lengths[hunk] = length
                current += length
                bits.read(CRC_BITS)
            }
            ChdHunkType.UNCOMPRESSED -> {
                offsets[hunk] = current
                lengths[hunk] = hunkBytes
                current += hunkBytes
                bits.read(CRC_BITS)
            }
            ChdHunkType.SELF -> {
                lastSelf = bits.read(selfBits).toLong()
                offsets[hunk] = lastSelf
            }
            SELF_SAME, SELF_NEXT -> {
                if (type == SELF_NEXT) {
                    lastSelf++
                }
                types[hunk] = ChdHunkType.SELF.toByte()
                offsets[hunk] = lastSelf
            }
            ChdHunkType.PARENT -> bits.read(parentBits)
            else -> types[hunk] = ChdHunkType.PARENT.toByte()
        }
    }
    return ChdMap(types, offsets, lengths)
}

/** The type of each hunk: a Huffman code each, a run of the last one when the code is one of the two run lengths. */
private fun typeList(
    bits: MapBits,
    tree: HuffmanTree,
    hunkCount: Int,
): ByteArray {
    val types = ByteArray(hunkCount)
    var last = 0
    var repeat = 0
    for (hunk in 0 until hunkCount) {
        if (repeat > 0) {
            repeat--
        } else {
            val code = tree.decode(bits)
            if (code == RLE_SMALL) {
                repeat = 2 + tree.decode(bits)
            } else if (code == RLE_LARGE) {
                repeat = LONG_RUN_BASE + (tree.decode(bits) shl LONG_RUN_HIGH_SHIFT) + tree.decode(bits)
            } else {
                last = code
            }
        }
        types[hunk] = last.toByte()
    }
    return types
}

/** Big-endian bits, most significant first, over the map bytes; reading past the end is corrupt. */
private class MapBits(
    private val bytes: ByteArray,
    start: Int,
) {
    private var bitPosition = start.toLong() * 8

    fun read(count: Int): Int {
        var value = 0
        repeat(count) {
            value = (value shl 1) or readBit()
        }
        return value
    }

    fun readBit(): Int {
        val index = (bitPosition shr 3).toInt()
        if (index >= bytes.size) {
            throw CorruptMap()
        }
        val bit = (bytes[index].toInt() shr (7 - (bitPosition and 7).toInt())) and 1
        bitPosition++
        return bit
    }
}

/** The canonical Huffman code of the 16 type numbers, read as a run-length coded list of code lengths. */
private class HuffmanTree private constructor(
    private val symbols: Map<Int, Int>,
) {
    fun decode(bits: MapBits): Int {
        var code = 0
        for (length in 1..MAX_CODE_BITS) {
            code = (code shl 1) or bits.readBit()
            val symbol = symbols[(length shl CODE_KEY_SHIFT) or code]
            if (symbol != null) {
                return symbol
            }
        }
        throw CorruptMap()
    }

    companion object {
        fun read(bits: MapBits): HuffmanTree = of(readLengths(bits))

        private fun readLengths(bits: MapBits): IntArray {
            val lengths = IntArray(CODE_COUNT)
            var node = 0
            while (node < CODE_COUNT) {
                val first = bits.read(CODE_LENGTH_BITS)
                var value = first
                var run = 1
                if (first == 1) {
                    value = bits.read(CODE_LENGTH_BITS)
                    if (value != 1) {
                        run = bits.read(CODE_LENGTH_BITS) + 3
                    }
                }
                if (node + run > CODE_COUNT) {
                    throw CorruptMap()
                }
                lengths.fill(value, node, node + run)
                node += run
            }
            return lengths
        }

        /** Codes numbered from the longest length to the shortest, as the CHD encoder does. */
        private fun of(lengths: IntArray): HuffmanTree {
            if (lengths.any { it > MAX_CODE_BITS }) {
                throw CorruptMap()
            }
            val count = IntArray(MAX_CODE_BITS + 1)
            for (length in lengths) {
                count[length]++
            }
            val next = IntArray(MAX_CODE_BITS + 1)
            var start = 0
            for (length in MAX_CODE_BITS downTo 1) {
                val following = (start + count[length]) shr 1
                if (length != 1 && following * 2 != start + count[length]) {
                    throw CorruptMap()
                }
                next[length] = start
                start = following
            }
            val symbols = HashMap<Int, Int>()
            for (symbol in 0 until CODE_COUNT) {
                val length = lengths[symbol]
                if (length > 0) {
                    symbols[(length shl CODE_KEY_SHIFT) or next[length]] = symbol
                    next[length]++
                }
            }
            return HuffmanTree(symbols)
        }
    }
}

internal fun bigEndian(
    bytes: ByteArray,
    offset: Int,
    count: Int,
): Long {
    var value = 0L
    for (i in 0 until count) {
        value = (value shl 8) or (bytes[offset + i].toLong() and 0xFF)
    }
    return value
}
