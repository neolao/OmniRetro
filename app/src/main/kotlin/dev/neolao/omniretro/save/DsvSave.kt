package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Folder
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val DSV_EXTENSION = ".dsv"

/** DeSmuME's footer: this text, six little-endian words (size and padded size first), then [FOOTER_END]. */
private val FOOTER_TEXT =
    "|<--Snip above here to create a raw sav by excluding this DeSmuME savedata footer:".toByteArray(Charsets.US_ASCII)
private val FOOTER_END = "|-DESMUME SAVE-|".toByteArray(Charsets.US_ASCII)
private const val FOOTER_WORDS_SIZE = 24
private val FOOTER_SIZE = FOOTER_TEXT.size + FOOTER_WORDS_SIZE + FOOTER_END.size

sealed interface DsvConversion {
    class Converted(
        val raw: ByteArray,
    ) : DsvConversion

    /** The file does not end with DeSmuME's footer. */
    data object NoFooter : DsvConversion

    /** The raw part matches neither size the footer records. */
    data object SizeMismatch : DsvConversion
}

/** The raw save of a DeSmuME `.dsv` file; the footer must sit exactly at the end. */
fun dsvToRaw(bytes: ByteArray): DsvConversion {
    if (bytes.size < FOOTER_SIZE) {
        return DsvConversion.NoFooter
    }
    val rawSize = bytes.size - FOOTER_SIZE
    val wordsStart = rawSize + FOOTER_TEXT.size
    val endStart = wordsStart + FOOTER_WORDS_SIZE
    if (!bytes.matchAt(rawSize, FOOTER_TEXT) || !bytes.matchAt(endStart, FOOTER_END)) {
        return DsvConversion.NoFooter
    }
    val footerWords = ByteBuffer.wrap(bytes, wordsStart, FOOTER_WORDS_SIZE).order(ByteOrder.LITTLE_ENDIAN)
    val size = footerWords.getInt()
    val padSize = footerWords.getInt()
    // The verified sample has both sizes equal: either one is taken as the length of the raw part.
    if (rawSize != size && rawSize != padSize) {
        return DsvConversion.SizeMismatch
    }
    return DsvConversion.Converted(bytes.copyOf(rawSize))
}

private fun ByteArray.matchAt(
    offset: Int,
    expected: ByteArray,
): Boolean {
    for (i in expected.indices) {
        if (this[offset + i] != expected[i]) {
            return false
        }
    }
    return true
}

sealed interface DsvFind {
    data object None : DsvFind

    class Offer(
        val raw: ByteArray,
    ) : DsvFind

    /** [name] is not a DeSmuME save, or its size does not match its footer: it is left alone. */
    data class Rejected(
        val name: String,
    ) : DsvFind

    class Unreadable(
        val cause: IOException,
    ) : DsvFind
}

/** Looks for `<gameName>.dsv` in [saves] and reads it. Blocking, under the save lock. */
fun findDsv(
    saves: Folder,
    gameName: String,
): DsvFind {
    val name = gameName + DSV_EXTENSION
    try {
        val entry = saves.find(name)
        if (entry == null) {
            return DsvFind.None
        }
        val conversion = dsvToRaw(saves.read(entry))
        if (conversion is DsvConversion.Converted) {
            return DsvFind.Offer(conversion.raw)
        }
        return DsvFind.Rejected(name)
    } catch (e: IOException) {
        return DsvFind.Unreadable(e)
    }
}

sealed interface DsvWrite {
    data object Written : DsvWrite

    /** A save exists already: it is kept and nothing is written. */
    data object Kept : DsvWrite

    class Failed(
        val cause: Exception,
    ) : DsvWrite
}

/** Writes [raw] as the game's save unless one exists; the `.dsv` is never touched. Blocking, under the save lock. */
fun convertDsv(
    saves: Folder,
    gameName: String,
    raw: ByteArray,
): DsvWrite {
    val name = gameName + SAVE_EXTENSION
    when (val read = readSave(saves, name)) {
        is SaveRead.Unreadable -> return DsvWrite.Failed(read.cause)
        is SaveRead.Loaded -> return DsvWrite.Kept
        SaveRead.Missing -> Unit
    }
    val write = writeSave(saves, name, raw)
    if (write is SaveWrite.Failed) {
        return DsvWrite.Failed(write.cause)
    }
    return DsvWrite.Written
}
