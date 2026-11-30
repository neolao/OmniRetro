package dev.neolao.omniretro.library

import java.io.File
import java.io.IOException

/** The index in [file], or an empty one when it is missing or unreadable: it is only a cache. */
fun readIndexFile(file: File): LibraryIndex {
    try {
        return decodeLibraryIndex(file.readText())
    } catch (e: IOException) {
        return LibraryIndex()
    }
}

/** Writes [index] to a scratch file next to [file] and renames it over [file], so a crash leaves the old one. */
@Throws(IOException::class)
fun writeIndexFile(
    file: File,
    index: LibraryIndex,
) {
    val directory = file.absoluteFile.parentFile
    directory.mkdirs()
    val scratch = File(directory, file.name + ".tmp")
    scratch.writeText(encodeLibraryIndex(index))
    if (!scratch.renameTo(file)) {
        scratch.delete()
        throw IOException("Cannot replace ${file.name}")
    }
}
