package dev.neolao.omniretro.bios

/**
 * A BIOS file a core looks for in the system directory: [fileName] is the name libretro expects. [crc] is an unsigned
 * CRC32; null when every console has its own file (a Nintendo DS firmware), which is then known by its name and size.
 * [size] is null when the file differs from one version to the next (neogeo.zip), which is then known by its name only.
 */
data class BiosEntry(
    val system: String,
    val fileName: String,
    val size: Long?,
    val crc: Long?,
    val required: Boolean,
) {
    /** True when a file of this [name], [size] and [crc] is this BIOS. */
    fun accepts(
        name: String,
        size: Long,
        crc: Long,
    ): Boolean {
        if (this.size != null && size != this.size) {
            return false
        }
        if (this.crc == null) {
            return name.equals(fileName, ignoreCase = true)
        }
        return crc == this.crc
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
        if (crc != null) {
            return crc == copyCrc
        }
        return sourceCrc == null || sourceCrc == copyCrc
    }
}

/** The Neo Geo BIOS romset zip, which the games of the Neo Geo need next to them or in the system directory. */
const val NEOGEO_BIOS_FILE = "neogeo.zip"

/** The BIOS files of the playable systems. */
val BIOS_CATALOG: List<BiosEntry> =
    listOf(
        BiosEntry("gba", "gba_bios.bin", 16384, 0x81977335L, required = false),
        BiosEntry("gb", "gb_bios.bin", 256, 0x59C8598EL, required = false),
        BiosEntry("gbc", "gbc_bios.bin", 2304, 0x41884E46L, required = false),
        BiosEntry("md", "bios_MD.bin", 2048, 0x3F888CF4L, required = false),
        BiosEntry("sms", "bios_E.sms", 8192, 0x0072ED54L, required = false),
        BiosEntry("sms", "bios_U.sms", 8192, 0x0072ED54L, required = false),
        BiosEntry("sms", "bios_J.sms", 8192, 0x48D44A13L, required = false),
        BiosEntry("gg", "bios.gg", 1024, 0x0EBEA9D4L, required = false),
        BiosEntry("nds", "bios7.bin", 16384, 0x1280F0D5L, required = false),
        BiosEntry("nds", "bios9.bin", 4096, 0x2AB23573L, required = false),
        BiosEntry("nds", "firmware.bin", 262144, null, required = false),
        BiosEntry("atari7800", "7800 BIOS (U).rom", 4096, 0x5D13730CL, required = false),
        BiosEntry("atari7800", "7800 BIOS (E).rom", 16384, 0xD5B61170L, required = false),
        BiosEntry("lynx", "lynxboot.img", 512, 0x0D973C9DL, required = false),
        BiosEntry("arcade", NEOGEO_BIOS_FILE, null, null, required = true),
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
