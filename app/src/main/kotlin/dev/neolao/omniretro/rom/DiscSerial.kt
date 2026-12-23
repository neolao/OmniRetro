package dev.neolao.omniretro.rom

private const val MAX_TEXT_FILE = 8 * 1024
private const val SEGA_CD_PRODUCT_OFFSET = 0x180
private const val SEGA_CD_PRODUCT_SIZE = 16
private const val SEGA_CD_SIGNATURE_OFFSET = 0x100
private const val SEGA_CD_SIGNATURE = "SEGA"
private val BOOT_LINE = Regex("""^\s*BOOT\s*=\s*cdrom\d*:(.*)$""", RegexOption.IGNORE_CASE)
private val SERIAL_FILE = Regex("""([A-Za-z]{4})_(\d{3})\.(\d{2})""")
private val UMD_SERIAL = Regex("""^([A-Za-z]{4})-?(\d{5})""")
private val SEGA_CD_PRODUCT = Regex("""^[A-Z]{2}\s+(\S.*)$""")

private val SERIAL_READERS: Map<String, (DiscImage) -> String> =
    mapOf(
        PSX_SYSTEM to ::playStationSerial,
        SEGA_CD_SYSTEM to ::segaCdProduct,
        PSP_SYSTEM to ::pspSerial,
    )

/** The systems whose disc games are titled by serial: each has `gamedb/serial-<system>.tsv`. */
val SERIAL_SYSTEMS: Set<String> = SERIAL_READERS.keys

/**
 * The serial of the disc in [image] of a system of [SERIAL_SYSTEMS], as the disc carries it (a list may spell it otherwise); empty when the
 * disc holds none the app can find. Fails with an end of file when the image ends before the bytes it needs.
 */
fun discSerial(
    system: String,
    image: DiscImage,
): String = SERIAL_READERS.getValue(system)(image)

/** `SLUS-01234` from the BOOT line of SYSTEM.CNF, else from the first root file named like `SLUS_012.34`. */
private fun playStationSerial(image: DiscImage): String {
    val entries = isoRootEntries(image) ?: return ""
    val config = entries.firstOrNull { it.name.equals("SYSTEM.CNF", ignoreCase = true) && !it.isFolder }
    if (config != null) {
        val text = readIsoFile(image, config, MAX_TEXT_FILE)?.toString(Charsets.ISO_8859_1).orEmpty()
        val booted = bootSerial(text)
        if (booted != null) {
            return booted
        }
    }
    for (entry in entries) {
        val fromName = serialOfFileName(entry.name)
        if (!entry.isFolder && fromName != null) {
            return fromName
        }
    }
    return ""
}

private fun bootSerial(configText: String): String? {
    for (line in configText.lines()) {
        val path = BOOT_LINE.find(line.trim())?.groupValues?.get(1)
        if (path != null) {
            return serialOfFileName(path)
        }
    }
    return null
}

private fun serialOfFileName(text: String): String? {
    val match = SERIAL_FILE.find(text) ?: return null
    val (letters, first, second) = match.destructured
    return letters.uppercase() + "-" + first + second
}

/** `ULUS-10041` from the start of UMD_DATA.BIN, which reads `ULUS-10041|...`, the hyphen being optional. */
private fun pspSerial(image: DiscImage): String {
    val entries = isoRootEntries(image) ?: return ""
    val data = entries.firstOrNull { it.name.equals("UMD_DATA.BIN", ignoreCase = true) && !it.isFolder } ?: return ""
    val text = readIsoFile(image, data, MAX_TEXT_FILE)?.toString(Charsets.ISO_8859_1).orEmpty()
    val match = UMD_SERIAL.find(text.trim()) ?: return ""
    return match.groupValues[1].uppercase() + "-" + match.groupValues[2]
}

/** The product number of the Mega Drive header of sector 0 (`GM MK-4407 -00` gives `MK-4407-00`); empty without the SEGA signature. */
private fun segaCdProduct(image: DiscImage): String {
    val sector = image.userData(0) ?: return ""
    val signature = String(sector, SEGA_CD_SIGNATURE_OFFSET, SEGA_CD_SIGNATURE.length, Charsets.ISO_8859_1)
    if (signature != SEGA_CD_SIGNATURE) {
        return ""
    }
    val field = String(sector, SEGA_CD_PRODUCT_OFFSET, SEGA_CD_PRODUCT_SIZE, Charsets.ISO_8859_1)
    val start = field.trimStart(::isPadding)
    val product = SEGA_CD_PRODUCT.find(start)?.groupValues?.get(1) ?: return ""
    return product.filterNot(::isPadding)
}

private fun isPadding(char: Char): Boolean = char.isWhitespace() || char == '\u0000'
