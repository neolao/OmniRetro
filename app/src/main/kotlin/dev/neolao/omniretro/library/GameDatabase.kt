package dev.neolao.omniretro.library

import java.io.InputStream

private const val CRC_HEX_LENGTH = 8

/** Game titles of one system by CRC32 (as an unsigned value), read from the second column. The file format is described in `tools/gamedb/README.md`. */
class GameDatabase(
    private val titles: Map<Long, String>,
) {
    val size: Int get() = titles.size

    fun title(crc: Long): String? = titles[crc]

    companion object {
        fun parse(input: InputStream): GameDatabase {
            val titles = HashMap<Long, String>()
            input.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    addLine(line, titles)
                }
            }
            return GameDatabase(titles)
        }

        private fun addLine(
            line: String,
            titles: MutableMap<Long, String>,
        ) {
            val crcText = line.substringBefore('\t')
            val title = line.substringAfter('\t', "").substringBefore('\t')
            if (crcText.length != CRC_HEX_LENGTH || title.isEmpty()) {
                return
            }
            val crc = crcText.toLongOrNull(16)
            if (crc != null) {
                titles[crc] = title
            }
        }
    }
}
