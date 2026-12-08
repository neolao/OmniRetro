package dev.neolao.omniretro.bios

/** A BIOS file a core looks for in the system directory: [fileName] is the name libretro expects. [crc] is an unsigned CRC32. */
data class BiosEntry(
    val system: String,
    val fileName: String,
    val size: Long,
    val crc: Long,
    val required: Boolean,
)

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
    )

/** True when a file of this [name] and [size] is worth a look as a BIOS: it has a catalog size or a catalog name (any case). */
fun mayBeBios(
    catalog: List<BiosEntry>,
    name: String,
    size: Long,
): Boolean = catalog.any { it.size == size || it.fileName.equals(name, ignoreCase = true) }

/** True when a file of this [size] and [crc] is a BIOS of the catalog, whatever its name. */
fun isBios(
    catalog: List<BiosEntry>,
    size: Long,
    crc: Long,
): Boolean = catalog.any { it.size == size && it.crc == crc }
