package dev.neolao.omniretro.bios

import java.io.File
import java.io.IOException
import java.io.InputStream

/** Copy the BIOS found at [source] to the system directory under the name of [entry]. */
data class BiosCopy(
    val entry: BiosEntry,
    val source: BiosSource,
)

/** What to do to the system directory: the [copies] to make and the catalog file names to [deletions]. */
data class BiosSyncPlan(
    val copies: List<BiosCopy>,
    val deletions: List<String>,
)

/**
 * The plan that makes the system directory hold the found BIOS files. [existing] maps each file name of the directory
 * to the CRC32 of its content, [sourceCrcs] the CRC32 of the source of each found file name. A copy is planned when a found BIOS is absent or differs from its source; a catalog name whose entry is
 * missing or a wrong version is deleted, unless [sourcesReachable] is false (a source that could not be read proves nothing).
 * A name outside the catalog is never touched.
 */
fun planBiosSync(
    statuses: Map<BiosEntry, BiosStatus>,
    existing: Map<String, Long>,
    sourceCrcs: Map<String, Long>,
    sourcesReachable: Boolean,
): BiosSyncPlan {
    val copies = ArrayList<BiosCopy>()
    val deletions = ArrayList<String>()
    for ((entry, status) in statuses) {
        val current = existing[entry.fileName]
        if (status is BiosStatus.Found && !entry.isCopiedAs(current, sourceCrcs[entry.fileName])) {
            copies += BiosCopy(entry, status.source)
        } else if (status !is BiosStatus.Found && current != null && sourcesReachable) {
            deletions += entry.fileName
        }
    }
    return BiosSyncPlan(copies, deletions)
}

sealed interface BiosCopyResult {
    data class Copied(
        val entry: BiosEntry,
    ) : BiosCopyResult

    data class Failed(
        val entry: BiosEntry,
        val reason: String,
    ) : BiosCopyResult
}

/**
 * Applies [plan] in [directory]: each copy goes through a temp file of the same folder, then is renamed over the
 * target, so a reader never sees half a file. [open] reads a source. A deletion that fails is left for the next pass.
 */
fun applyBiosSync(
    plan: BiosSyncPlan,
    directory: File,
    open: (BiosSource) -> InputStream,
): List<BiosCopyResult> {
    for (name in plan.deletions) {
        File(directory, name).delete()
    }
    return plan.copies.map { copyBios(it, directory, open) }
}

private fun copyBios(
    copy: BiosCopy,
    directory: File,
    open: (BiosSource) -> InputStream,
): BiosCopyResult {
    val temp = File(directory, ".syncthing.${copy.entry.fileName}.tmp")
    try {
        directory.mkdirs()
        open(copy.source).use { input -> temp.outputStream().use { input.copyTo(it) } }
        val target = File(directory, copy.entry.fileName)
        if (!temp.renameTo(target)) {
            throw IOException("cannot rename to ${target.name}")
        }
        return BiosCopyResult.Copied(copy.entry)
    } catch (e: IOException) {
        temp.delete()
        return BiosCopyResult.Failed(copy.entry, e.message.orEmpty())
    } catch (e: SecurityException) {
        temp.delete()
        return BiosCopyResult.Failed(copy.entry, e.message.orEmpty())
    }
}
