package dev.neolao.omniretro.bios

/** Where a BIOS candidate was seen. */
sealed interface BiosSource {
    /** The file of the BIOS folder tree whose node id is [nodeId], null when only its copy in the system directory remembers it. */
    data class BiosFolder(
        val nodeId: String?,
    ) : BiosSource

    /** The file at [path] of the ROM folder [folderId]. */
    data class RomFolder(
        val folderId: String,
        val path: String,
    ) : BiosSource
}

/** A file that may be a BIOS: [crc] is an unsigned CRC32 of its content. */
data class BiosCandidate(
    val source: BiosSource,
    val fileName: String,
    val size: Long,
    val crc: Long,
)

sealed interface BiosStatus {
    data class Found(
        val source: BiosSource,
    ) : BiosStatus

    /** A file has the expected name but not the expected content. */
    data object WrongVersion : BiosStatus

    data object Missing : BiosStatus
}

/**
 * The status of each entry of [catalog]. A file is the BIOS by its size and CRC, whatever its name (a firmware without CRC: by its name and size); one in the BIOS
 * folder wins over one in a ROM folder. Without such a file, a candidate named like the entry (ignoring case) is a wrong version.
 */
fun matchBios(
    catalog: List<BiosEntry>,
    candidates: List<BiosCandidate>,
): Map<BiosEntry, BiosStatus> {
    val statuses = LinkedHashMap<BiosEntry, BiosStatus>()
    for (entry in catalog) {
        statuses[entry] = statusOf(entry, candidates)
    }
    return statuses
}

private fun statusOf(
    entry: BiosEntry,
    candidates: List<BiosCandidate>,
): BiosStatus {
    val correct = candidates.filter { entry.accepts(it.fileName, it.size, it.crc) }
    val best = correct.firstOrNull { it.source is BiosSource.BiosFolder } ?: correct.firstOrNull()
    if (best != null) {
        return BiosStatus.Found(best.source)
    }
    if (candidates.any { it.fileName.equals(entry.fileName, ignoreCase = true) }) {
        return BiosStatus.WrongVersion
    }
    return BiosStatus.Missing
}
