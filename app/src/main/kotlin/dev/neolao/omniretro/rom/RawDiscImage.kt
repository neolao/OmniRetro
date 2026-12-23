package dev.neolao.omniretro.rom

private const val RAW_SECTOR_SIZE = 2352
private const val MODE_1_DATA_OFFSET = 16
private const val MODE_2_DATA_OFFSET = 24
private const val MODE_BYTE = 15
private const val HEAD_SIZE = 16
private val SYNC_PATTERN = byteArrayOf(0) + ByteArray(10) { -1 } + byteArrayOf(0)

internal class FrameLayout(
    val sectorSize: Int,
    val dataOffset: Int,
)

/** The layout the first 16 bytes [head] of a track show: a sync pattern then a mode byte for a raw frame, else a cooked 2048-byte sector. */
internal fun frameLayoutOf(head: ByteArray): FrameLayout? {
    if (!head.copyOf(SYNC_PATTERN.size).contentEquals(SYNC_PATTERN)) {
        return FrameLayout(SECTOR_DATA_SIZE, 0)
    }
    return when (head[MODE_BYTE].toInt()) {
        1 -> FrameLayout(RAW_SECTOR_SIZE, MODE_1_DATA_OFFSET)
        2 -> FrameLayout(RAW_SECTOR_SIZE, MODE_2_DATA_OFFSET)
        else -> null
    }
}

/** A `.bin` track of 2352-byte frames or an `.iso` of 2048-byte sectors, told apart by the sync pattern of the first frame. */
internal class RawDiscImage private constructor(
    private val open: OpenFile,
    private val layout: FrameLayout,
) : DiscImage {
    override fun userData(sector: Int): ByteArray? {
        if (sector < 0) {
            return null
        }
        return readAt(open, sector.toLong() * layout.sectorSize + layout.dataOffset, SECTOR_DATA_SIZE)
    }

    companion object {
        fun open(open: OpenFile): RawDiscImage? {
            val head = readAt(open, 0, HEAD_SIZE) ?: return null
            val layout = frameLayoutOf(head) ?: return null
            return RawDiscImage(open, layout)
        }
    }
}
