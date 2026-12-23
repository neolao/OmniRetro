package dev.neolao.omniretro.library

import java.io.InputStream

private const val MEGA_CD_PREFIX = "MK-"
private const val FIRST_VERSION = "-00"

/** Game titles of one disc system by serial, read from the second column; the last line of a serial wins. The file format is described in `tools/gamedb/README.md`. */
class SerialDatabase(
    private val titles: Map<String, String>,
) {
    /**
     * The title of the disc serial [serial] as a disc reader gives it: as read (`MK-4652-50` is listed so), then
     * without a `MK-` prefix, then also without a `-00` version (`MK-4407-00` finds `4407-00`, else `4407`).
     * Another version may be another region (`T-95035-05`).
     */
    fun titleOfDisc(serial: String): String? {
        val product = serial.removePrefix(MEGA_CD_PREFIX)
        val spellings = listOf(serial, product, product.removeSuffix(FIRST_VERSION))
        return spellings.firstNotNullOfOrNull { titles[it] }
    }

    companion object {
        fun parse(input: InputStream): SerialDatabase {
            val titles = HashMap<String, String>()
            input.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    addLine(line, titles)
                }
            }
            return SerialDatabase(titles)
        }

        private fun addLine(
            line: String,
            titles: MutableMap<String, String>,
        ) {
            if (line.startsWith("#")) {
                return
            }
            val serial = line.substringBefore('\t')
            val title = line.substringAfter('\t', "").substringBefore('\t')
            if (serial.isEmpty() || ' ' in serial || title.isEmpty()) {
                return
            }
            titles[serial] = title
        }
    }
}
