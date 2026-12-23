package dev.neolao.omniretro.rom

private const val LC = 3
private const val PB = 2
private const val STATES = 12
private const val POS_STATES = 1 shl PB
private const val LITERAL_STATES_SIZE = 0x300
private const val LEN_LOW_BITS = 3
private const val LEN_MID_BITS = 3
private const val LEN_HIGH_BITS = 8
private const val POS_SLOT_BITS = 6
private const val ALIGN_BITS = 4
private const val END_POS_MODEL_INDEX = 14
private const val FULL_DISTANCES = 1 shl (END_POS_MODEL_INDEX shr 1)
private const val MIN_MATCH = 2
private const val PROB_INIT = 1024
private const val PROB_BITS = 11
private const val MOVE_BITS = 5
private const val TOP = 1L shl 24
private const val MASK = 0xFFFFFFFFL

/** The stream or the output is not what a valid LZMA stream of the size asked would be. */
private class CorruptLzma : Exception()

/**
 * The [outputSize] bytes of the raw LZMA stream in [input] between [from] and [to] (lc=3, lp=0, pb=2, no header,
 * as a CHD stores it), or null when the stream is corrupt. The output itself is the dictionary, so a distance
 * reaching before its start is corrupt. Each loop turn writes at least one byte, so the time is bounded by [outputSize].
 */
fun lzmaDecode(
    input: ByteArray,
    from: Int,
    to: Int,
    outputSize: Int,
): ByteArray? {
    if (from < 0 || to > input.size || to - from < 5 || outputSize < 0) {
        return null
    }
    try {
        return LzmaDecoder(input, from, to, outputSize).decode()
    } catch (e: CorruptLzma) {
        return null
    }
}

private class LzmaDecoder(
    private val input: ByteArray,
    from: Int,
    private val end: Int,
    private val outputSize: Int,
) {
    private var position = from
    private var range = MASK
    private var code = 0L

    private val isMatch = probabilities(STATES shl PB)
    private val isRep = probabilities(STATES)
    private val isRepG0 = probabilities(STATES)
    private val isRepG1 = probabilities(STATES)
    private val isRepG2 = probabilities(STATES)
    private val isRep0Long = probabilities(STATES shl PB)
    private val posSlot = probabilities(4 shl POS_SLOT_BITS)
    private val posSpecial = probabilities(1 + FULL_DISTANCES - END_POS_MODEL_INDEX)
    private val align = probabilities(1 shl ALIGN_BITS)
    private val literal = probabilities(LITERAL_STATES_SIZE shl LC)
    private val matchLengthDecoder = LengthDecoder()
    private val repLengthDecoder = LengthDecoder()

    private val output = ByteArray(outputSize)
    private var written = 0

    private var state = 0
    private var rep0 = 0L
    private var rep1 = 0L
    private var rep2 = 0L
    private var rep3 = 0L

    private fun probabilities(count: Int) = IntArray(count) { PROB_INIT }

    fun decode(): ByteArray {
        // The first byte of a range coder stream is always 0.
        position++
        repeat(4) {
            code = (code shl 8) or nextByte().toLong()
        }
        while (written < outputSize) {
            val posState = written and (POS_STATES - 1)
            if (bit(isMatch, (state shl PB) + posState) == 0) {
                literal()
            } else {
                matchOrRep(posState)
            }
        }
        return output
    }

    private fun nextByte(): Int {
        if (position >= end) {
            throw CorruptLzma()
        }
        val value = input[position].toInt() and 0xFF
        position++
        return value
    }

    private fun normalize() {
        if (range < TOP) {
            range = (range shl 8) and MASK
            code = ((code shl 8) or nextByte().toLong()) and MASK
        }
    }

    private fun bit(
        probs: IntArray,
        index: Int,
    ): Int {
        val prob = probs[index]
        val bound = (range ushr PROB_BITS) * prob
        val result: Int
        if (code < bound) {
            range = bound
            probs[index] = prob + (((1 shl PROB_BITS) - prob) ushr MOVE_BITS)
            result = 0
        } else {
            range -= bound
            code -= bound
            probs[index] = prob - (prob ushr MOVE_BITS)
            result = 1
        }
        normalize()
        return result
    }

    private fun directBits(count: Int): Long {
        var result = 0L
        repeat(count) {
            range = range ushr 1
            val bit: Long
            if (code >= range) {
                code -= range
                bit = 1
            } else {
                bit = 0
            }
            result = (result shl 1) or bit
            normalize()
        }
        return result
    }

    private fun bitTree(
        probs: IntArray,
        offset: Int,
        bits: Int,
    ): Int {
        var m = 1
        repeat(bits) {
            m = (m shl 1) + bit(probs, offset + m)
        }
        return m - (1 shl bits)
    }

    private fun reverseBitTree(
        probs: IntArray,
        offset: Int,
        bits: Int,
    ): Int {
        var m = 1
        var symbol = 0
        for (i in 0 until bits) {
            val bit = bit(probs, offset + m)
            m = (m shl 1) + bit
            symbol = symbol or (bit shl i)
        }
        return symbol
    }

    private fun literal() {
        val previous = if (written > 0) output[written - 1].toInt() and 0xFF else 0
        val base = LITERAL_STATES_SIZE * (previous ushr (8 - LC))
        var symbol = 1
        if (state >= 7) {
            var matchByte = output[written - rep0.toInt() - 1].toInt() and 0xFF
            while (symbol < 0x100) {
                val matchBit = (matchByte ushr 7) and 1
                matchByte = matchByte shl 1
                val bit = bit(literal, base + ((1 + matchBit) shl 8) + symbol)
                symbol = (symbol shl 1) or bit
                if (matchBit != bit) {
                    break
                }
            }
        }
        while (symbol < 0x100) {
            symbol = (symbol shl 1) or bit(literal, base + symbol)
        }
        output[written] = symbol.toByte()
        written++
        state = nextStateAfterLiteral()
    }

    private fun nextStateAfterLiteral(): Int {
        if (state < 4) {
            return 0
        }
        if (state < 10) {
            return state - 3
        }
        return state - 6
    }

    private fun matchOrRep(posState: Int) {
        val matchLength: Int
        if (bit(isRep, state) == 1) {
            if (written == 0) {
                throw CorruptLzma()
            }
            if (bit(isRepG0, state) == 0) {
                if (bit(isRep0Long, (state shl PB) + posState) == 0) {
                    state = if (state < 7) 9 else 11
                    copyMatch(1)
                    return
                }
            } else {
                moveRepDistanceToRep0()
            }
            matchLength = repLengthDecoder.decode(this, posState)
            state = if (state < 7) 8 else 11
        } else {
            rep3 = rep2
            rep2 = rep1
            rep1 = rep0
            matchLength = matchLengthDecoder.decode(this, posState)
            state = if (state < 7) 7 else 10
            rep0 = distance(matchLength)
            if (rep0 == MASK) {
                // The end marker, before the output is full.
                throw CorruptLzma()
            }
        }
        copyMatch(matchLength + MIN_MATCH)
    }

    private fun moveRepDistanceToRep0() {
        val chosen: Long
        if (bit(isRepG1, state) == 0) {
            chosen = rep1
        } else if (bit(isRepG2, state) == 0) {
            chosen = rep2
            rep2 = rep1
        } else {
            chosen = rep3
            rep3 = rep2
            rep2 = rep1
        }
        rep1 = rep0
        rep0 = chosen
    }

    private fun distance(matchLength: Int): Long {
        val lenState = minOf(matchLength, 3)
        val slot = bitTree(posSlot, lenState shl POS_SLOT_BITS, POS_SLOT_BITS)
        if (slot < 4) {
            return slot.toLong()
        }
        val directBits = (slot shr 1) - 1
        var result = (2L or (slot and 1).toLong()) shl directBits
        if (slot < END_POS_MODEL_INDEX) {
            result += reverseBitTree(posSpecial, (result - slot - 1).toInt(), directBits)
        } else {
            result += directBits(directBits - ALIGN_BITS) shl ALIGN_BITS
            result += reverseBitTree(align, 0, ALIGN_BITS)
        }
        return result and MASK
    }

    private fun copyMatch(count: Int) {
        if (rep0 >= written) {
            throw CorruptLzma()
        }
        val stop = minOf(written + count, outputSize)
        while (written < stop) {
            output[written] = output[written - rep0.toInt() - 1]
            written++
        }
    }

    private class LengthDecoder {
        private val choice = IntArray(2) { PROB_INIT }
        private val low = IntArray(POS_STATES shl LEN_LOW_BITS) { PROB_INIT }
        private val mid = IntArray(POS_STATES shl LEN_MID_BITS) { PROB_INIT }
        private val high = IntArray(1 shl LEN_HIGH_BITS) { PROB_INIT }

        fun decode(
            decoder: LzmaDecoder,
            posState: Int,
        ): Int {
            if (decoder.bit(choice, 0) == 0) {
                return decoder.bitTree(low, posState shl LEN_LOW_BITS, LEN_LOW_BITS)
            }
            if (decoder.bit(choice, 1) == 0) {
                return (1 shl LEN_LOW_BITS) + decoder.bitTree(mid, posState shl LEN_MID_BITS, LEN_MID_BITS)
            }
            return (1 shl LEN_LOW_BITS) + (1 shl LEN_MID_BITS) + decoder.bitTree(high, 0, LEN_HIGH_BITS)
        }
    }
}
