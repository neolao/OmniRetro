package dev.neolao.omniretro.bios

import dev.neolao.omniretro.rom.PC_ENGINE_CD_SYSTEM
import dev.neolao.omniretro.rom.SEGA_CD_SYSTEM
import java.io.File

private val REGION_BIOS =
    mapOf(
        "usa" to SEGA_CD_BIOS_USA,
        "europe" to SEGA_CD_BIOS_EUROPE,
        "japan" to SEGA_CD_BIOS_JAPAN,
    )

private val TAG_GROUP = Regex("\\(([^()]*)\\)")

/** What a disc launch may do: start, or stop because no BIOS among [fileNames] is usable. */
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
private fun segaCdBiosFor(gameFileName: String): List<String> {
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

/** The BIOS files the [system] game [gameFileName] may start with, one being enough; empty when its system needs no BIOS. */
fun discBiosFor(
    system: String,
    gameFileName: String,
): List<String> =
    when (system) {
        SEGA_CD_SYSTEM -> segaCdBiosFor(gameFileName)
        PC_ENGINE_CD_SYSTEM -> listOf(PC_ENGINE_CD_BIOS)
        else -> emptyList()
    }

/**
 * Whether a game that needs one of the BIOS files [needed] (see [discBiosFor]) may start. [usable] are the BIOS files of
 * the system directory the core can use, [wrongVersion] the ones the BIOS check saw with another content. One usable
 * BIOS is enough; else a wrong version wins over a missing file. A game that needs none may start.
 */
fun checkDiscBios(
    needed: List<String>,
    usable: Set<String>,
    wrongVersion: Set<String>,
): BiosGate {
    if (needed.isEmpty() || needed.any { it in usable }) {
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
