package dev.neolao.omniretro.rom

import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val DESCRIPTOR_SECTOR = 16
private const val ROOT_RECORD_OFFSET = 156
private const val MAX_DIRECTORY_BYTES = 256 * 1024
private const val RECORD_FIXED_SIZE = 33
private const val FOLDER_FLAG = 2
private const val STANDARD_ID = "CD001"
private const val UNSIGNED_INT = 0xFFFFFFFFL

/** A file or folder of the root directory of an ISO 9660 volume: [name] without its `;1`, [sector] of its first byte, [size] in bytes. */
class IsoEntry(
    val name: String,
    val sector: Int,
    val size: Long,
    val isFolder: Boolean,
)

/** The entries of the root directory of the volume of [image], or null when it has no volume descriptor at sector 16 or its root directory is out of bounds. */
fun isoRootEntries(image: DiscImage): List<IsoEntry>? {
    val descriptor = image.userData(DESCRIPTOR_SECTOR) ?: return null
    val standardId = String(descriptor, 1, STANDARD_ID.length, Charsets.ISO_8859_1)
    if (descriptor[0].toInt() != 1 || standardId != STANDARD_ID) {
        return null
    }
    val extent = littleEndian(descriptor, ROOT_RECORD_OFFSET + 2)
    val size = littleEndian(descriptor, ROOT_RECORD_OFFSET + 10)
    if (extent > Int.MAX_VALUE || size > MAX_DIRECTORY_BYTES) {
        return null
    }
    val directory = readSectors(image, extent.toInt(), size.toInt()) ?: return null
    return parseRecords(directory)
}

/** The first [maxBytes] bytes of the file [entry], or null when the image does not reach them. */
fun readIsoFile(
    image: DiscImage,
    entry: IsoEntry,
    maxBytes: Int,
): ByteArray? {
    if (entry.sector < 0) {
        return null
    }
    val length = minOf(entry.size, maxBytes.toLong()).toInt()
    return readSectors(image, entry.sector, length)
}

private fun readSectors(
    image: DiscImage,
    first: Int,
    length: Int,
): ByteArray? {
    val sectorCount = (length + SECTOR_DATA_SIZE - 1) / SECTOR_DATA_SIZE
    val bytes = ByteArray(sectorCount * SECTOR_DATA_SIZE)
    for (index in 0 until sectorCount) {
        val sector = image.userData(first + index) ?: return null
        sector.copyInto(bytes, index * SECTOR_DATA_SIZE)
    }
    return bytes.copyOf(length)
}

/** The records of a directory: none crosses a sector, a zero length means the rest of the sector is unused. */
private fun parseRecords(directory: ByteArray): List<IsoEntry> {
    val entries = ArrayList<IsoEntry>()
    var position = 0
    while (position < directory.size) {
        val length = directory[position].toInt() and 0xFF
        if (length == 0) {
            position = (position / SECTOR_DATA_SIZE + 1) * SECTOR_DATA_SIZE
            continue
        }
        if (position + RECORD_FIXED_SIZE > directory.size) {
            break
        }
        val nameLength = directory[position + RECORD_FIXED_SIZE - 1].toInt() and 0xFF
        val recordEnd = position + length
        if (recordEnd > directory.size || RECORD_FIXED_SIZE + nameLength > length) {
            break
        }
        val name = String(directory, position + RECORD_FIXED_SIZE, nameLength, Charsets.ISO_8859_1)
        if (name != "\u0000" && name != "\u0001") {
            val sector = littleEndian(directory, position + 2).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val size = littleEndian(directory, position + 10)
            val isFolder = (directory[position + 25].toInt() and FOLDER_FLAG) != 0
            entries += IsoEntry(name.substringBefore(';'), sector, size, isFolder)
        }
        position = recordEnd
    }
    return entries
}

private fun littleEndian(
    bytes: ByteArray,
    offset: Int,
): Long =
    ByteBuffer
        .wrap(bytes)
        .order(ByteOrder.LITTLE_ENDIAN)
        .getInt(offset)
        .toLong() and UNSIGNED_INT
