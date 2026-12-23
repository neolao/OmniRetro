package dev.neolao.omniretro.bios

/**
 * A BIOS file a core looks for in the system directory: [fileName] is the name libretro expects. [crcs] are the unsigned
 * CRC32 of the versions accepted; empty when every console has its own file (a Nintendo DS firmware), which is then
 * known by its name and size.
 * [size] is null when the file differs from one version to the next (neogeo.zip), which is then known by its name only.
 */
data class BiosEntry(
    val system: String,
    val fileName: String,
    val size: Long?,
    val crcs: Set<Long>,
    val required: Boolean,
) {
    /** True when a file of this [name], [size] and [crc] is this BIOS (one of its versions). */
    fun accepts(
        name: String,
        size: Long,
        crc: Long,
    ): Boolean {
        if (this.size != null && size != this.size) {
            return false
        }
        if (crcs.isEmpty()) {
            return name.equals(fileName, ignoreCase = true)
        }
        return crc in crcs
    }

    /**
     * True when the copy of this BIOS in the system directory, whose CRC is [copyCrc] (null when absent), is the right
     * file. An entry without CRC is compared with its source, whose CRC is [sourceCrc]; with no source in hand (null), any copy
     * does.
     */
    fun isCopiedAs(
        copyCrc: Long?,
        sourceCrc: Long?,
    ): Boolean {
        if (copyCrc == null) {
            return false
        }
        if (crcs.isNotEmpty()) {
            return copyCrc in crcs
        }
        return sourceCrc == null || sourceCrc == copyCrc
    }
}

/** The Neo Geo BIOS romset zip, which the games of the Neo Geo need next to them or in the system directory. */
const val NEOGEO_BIOS_FILE = "neogeo.zip"

internal const val SEGA_CD_BIOS_USA = "bios_CD_U.bin"
internal const val SEGA_CD_BIOS_EUROPE = "bios_CD_E.bin"
internal const val SEGA_CD_BIOS_JAPAN = "bios_CD_J.bin"
internal const val PC_ENGINE_CD_BIOS = "syscard3.pce"

/** The BIOS files of the playable systems. */
val BIOS_CATALOG: List<BiosEntry> =
    listOf(
        BiosEntry("gba", "gba_bios.bin", 16384, setOf(0x81977335L), required = false),
        BiosEntry("gb", "gb_bios.bin", 256, setOf(0x59C8598EL), required = false),
        BiosEntry("gbc", "gbc_bios.bin", 2304, setOf(0x41884E46L), required = false),
        BiosEntry("md", "bios_MD.bin", 2048, setOf(0x3F888CF4L), required = false),
        BiosEntry("sms", "bios_E.sms", 8192, setOf(0x0072ED54L), required = false),
        BiosEntry("sms", "bios_U.sms", 8192, setOf(0x0072ED54L), required = false),
        BiosEntry("sms", "bios_J.sms", 8192, setOf(0x48D44A13L), required = false),
        BiosEntry("gg", "bios.gg", 1024, setOf(0x0EBEA9D4L), required = false),
        BiosEntry("nds", "bios7.bin", 16384, setOf(0x1280F0D5L), required = false),
        BiosEntry("nds", "bios9.bin", 4096, setOf(0x2AB23573L), required = false),
        BiosEntry("nds", "firmware.bin", 262144, emptySet(), required = false),
        BiosEntry("atari7800", "7800 BIOS (U).rom", 4096, setOf(0x5D13730CL), required = false),
        BiosEntry("atari7800", "7800 BIOS (E).rom", 16384, setOf(0xD5B61170L), required = false),
        BiosEntry("lynx", "lynxboot.img", 512, setOf(0x0D973C9DL), required = false),
        BiosEntry("psx", "scph101.bin", 524288, setOf(0x171BDCECL), required = false),
        BiosEntry("psx", "scph7001.bin", 524288, setOf(0x502224B6L), required = false),
        BiosEntry("psx", "scph5501.bin", 524288, setOf(0x8D8CB7E4L), required = false),
        BiosEntry("psx", "scph1001.bin", 524288, setOf(0x37157331L, 0x55847D8CL), required = false),
        BiosEntry("segacd", SEGA_CD_BIOS_USA, 131072, setOf(0xC6D10268L, 0x9F6F6276L), required = true),
        BiosEntry("segacd", SEGA_CD_BIOS_EUROPE, 131072, setOf(0x529AC15AL), required = true),
        BiosEntry("segacd", SEGA_CD_BIOS_JAPAN, 131072, setOf(0x9D2DA8F2L), required = true),
        BiosEntry("pcecd", PC_ENGINE_CD_BIOS, 262144, setOf(0x6D9A73EFL), required = true),
        BiosEntry("arcade", NEOGEO_BIOS_FILE, null, emptySet(), required = true),
    )

/** True when a file of this [name] and [size] is worth a look as a BIOS: it has a catalog size or a catalog name (any case). */
fun mayBeBios(
    catalog: List<BiosEntry>,
    name: String,
    size: Long,
): Boolean = catalog.any { it.size == size || it.fileName.equals(name, ignoreCase = true) }

/** True when a file of this [name], [size] and [crc] is a BIOS of the catalog; its name only counts for an entry without CRC. */
fun isBios(
    catalog: List<BiosEntry>,
    name: String,
    size: Long,
    crc: Long,
): Boolean = catalog.any { it.accepts(name, size, crc) }
