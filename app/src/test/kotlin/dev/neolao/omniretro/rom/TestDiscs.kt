package dev.neolao.omniretro.rom

import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private val SYNC = byteArrayOf(0) + ByteArray(10) { -1 } + byteArrayOf(0)

/** A volume of 2048-byte sectors with a root directory at sector 18 and the given [files] (name as stored, bytes) after it. */
fun isoVolume(
    files: List<Pair<String, ByteArray>>,
    fillerEntries: Int = 0,
    sectors: Int = 40,
): ByteArray {
    val volume = ByteArray(sectors * 2048)
    val records = ArrayList<ByteArray>()
    repeat(fillerEntries) { records += directoryRecord("FILLER%02d.TXT;1".format(it), 30, 1, false) }
    var next = 20
    for ((name, bytes) in files) {
        records += directoryRecord(name, next, bytes.size, false)
        bytes.copyInto(volume, next * 2048)
        next += (bytes.size + 2047) / 2048
    }
    var position = 18 * 2048
    for (record in records) {
        if (position % 2048 + record.size > 2048) {
            position = (position / 2048 + 1) * 2048
        }
        record.copyInto(volume, position)
        position += record.size
    }
    volume[16 * 2048] = 1
    "CD001".toByteArray().copyInto(volume, 16 * 2048 + 1)
    directoryRecord("\u0000", 18, 4096, true).copyInto(volume, 16 * 2048 + 156)
    return volume
}

private fun directoryRecord(
    name: String,
    sector: Int,
    size: Int,
    folder: Boolean,
): ByteArray {
    val nameBytes = name.toByteArray(Charsets.ISO_8859_1)
    val record = ByteArray(33 + nameBytes.size + (nameBytes.size + 1) % 2)
    record[0] = record.size.toByte()
    ByteBuffer
        .wrap(record)
        .order(ByteOrder.LITTLE_ENDIAN)
        .putInt(2, sector)
        .putInt(10, size)
    if (folder) {
        record[25] = 2
    }
    record[32] = nameBytes.size.toByte()
    nameBytes.copyInto(record, 33)
    return record
}

/** The 2048-byte sectors of [volume] each in a 2352-byte frame: sync, header with [mode], then the data at 16 or 24. */
fun rawFrames(
    volume: ByteArray,
    mode: Int,
): ByteArray {
    val frames = ByteArray(volume.size / 2048 * 2352)
    for (sector in 0 until volume.size / 2048) {
        putRawFrame(frames, sector, mode, volume.copyOfRange(sector * 2048, sector * 2048 + 2048))
    }
    return frames
}

/** Writes the 2048 bytes [data] as the frame [sector] of [frames]. */
fun putRawFrame(
    frames: ByteArray,
    sector: Int,
    mode: Int,
    data: ByteArray,
) {
    val frame = sector * 2352
    SYNC.copyInto(frames, frame)
    frames[frame + 15] = mode.toByte()
    val dataOffset = if (mode == 2) 24 else 16
    data.copyInto(frames, frame + dataOffset)
}

/** A source of [bytes] that counts what its streams read; [skipLimit] caps what one `skip` call skips. */
class CountingFile(
    private val bytes: ByteArray,
    private val skipLimit: Long = Long.MAX_VALUE,
) {
    var bytesRead = 0L

    val open: OpenFile = {
        object : InputStream() {
            private val inner = ByteArrayInputStream(bytes)

            override fun read(): Int {
                val value = inner.read()
                if (value >= 0) {
                    bytesRead++
                }
                return value
            }

            override fun read(
                buffer: ByteArray,
                offset: Int,
                length: Int,
            ): Int {
                val count = inner.read(buffer, offset, length)
                if (count > 0) {
                    bytesRead += count
                }
                return count
            }

            override fun skip(count: Long): Long = inner.skip(minOf(count, skipLimit))
        }
    }
}

fun hex(text: String): ByteArray = ByteArray(text.length / 2) { text.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

fun resourceBytes(name: String): ByteArray =
    checkNotNull(object {}.javaClass.getResourceAsStream("/discs/$name")) { name }.use { it.readBytes() }
