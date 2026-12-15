package dev.neolao.omniretro.bios

import java.io.File

/** The system a Sega CD game belongs to, whose launch needs a BIOS. */
const val SEGA_CD_SYSTEM = "segacd"

private const val BIOS_USA = "bios_CD_U.bin"
private const val BIOS_EUROPE = "bios_CD_E.bin"
private const val BIOS_JAPAN = "bios_CD_J.bin"

private val REGION_BIOS =
    mapOf(
        "usa" to BIOS_USA,
        "europe" to BIOS_EUROPE,
        "japan" to BIOS_JAPAN,
    )

private val TAG_GROUP = Regex("\\(([^()]*)\\)")

/** What a Sega CD launch may do: start, or stop because no BIOS among [fileNames] is usable. */
sealed interface BiosGate {
    data object Go : BiosGate

    /** None of the BIOS [fileNames] is on the phone. */
    data class Missing(
        val fileNames: List<String>,
    ) : BiosGate

    /** A file named like a needed BIOS is on the phone, but not an original: [fileNames] are those files. */
    data class WrongVersion(
        val fileNames: List<String>,
    ) : BiosGate
}

/**
 * The BIOS files a Sega CD game may start with, by the regions in the tag groups of its [gameFileName] ("(USA, Europe)").
 * A game with no region tag, or tagged World, accepts any of the three.
 */
fun segaCdBiosFor(gameFileName: String): List<String> {
    val regions = LinkedHashSet<String>()
    for (group in TAG_GROUP.findAll(gameFileName)) {
        for (word in group.groupValues[1].split(',')) {
            val bios = REGION_BIOS[word.trim().lowercase()]
            if (bios != null) {
                regions.add(bios)
            }
        }
    }
    if (regions.isEmpty()) {
        return REGION_BIOS.values.toList()
    }
    return regions.toList()
}

/**
 * Whether the Sega CD game [gameFileName] may start. [usable] are the BIOS files of the system directory the core can
 * use, [wrongVersion] the ones the BIOS check saw with another content. One usable BIOS is enough; else a wrong version
 * wins over a missing file.
 */
fun checkSegaCdBios(
    gameFileName: String,
    usable: Set<String>,
    wrongVersion: Set<String>,
): BiosGate {
    val needed = segaCdBiosFor(gameFileName)
    if (needed.any { it in usable }) {
        return BiosGate.Go
    }
    val wrong = needed.filter { it in wrongVersion }
    if (wrong.isNotEmpty()) {
        return BiosGate.WrongVersion(wrong)
    }
    return BiosGate.Missing(needed)
}

/** The catalog files of [directory] that hold an accepted version, by file name. */
fun usableBios(
    catalog: List<BiosEntry>,
    directory: File,
): Set<String> {
    val crcs = copyCrcs(catalog, directory)
    return catalog.filter { it.isCopiedAs(crcs[it.fileName], null) }.map { it.fileName }.toSet()
}
