package dev.neolao.omniretro.library

import java.io.InputStream
import java.util.zip.CRC32

private const val CRC_HEX_LENGTH = 8
private const val COLUMNS = 8

/** What the FBNeo list says of an arcade game; [parent] and [bios] are romset names, empty for none. */
data class ArcadeGame(
    val title: String,
    val name: String,
    val parent: String,
    val bios: String,
    val width: Int,
    val height: Int,
    val vertical: Boolean,
)

/** The key CRC of an arcade game (ADR 033): the CRC32 of its lowercase romset name, the zip name without `.zip`. */
fun arcadeKey(zipName: String): Long {
    val crc = CRC32()
    crc.update(
        zipName
            .lowercase()
            .removeSuffix(".zip")
            .toByteArray(Charsets.UTF_8),
    )
    return crc.value
}

/** The arcade games of the bundled list by key CRC (see [arcadeKey]). The file format is described in `tools/gamedb/README.md`. */
class ArcadeList(
    private val games: Map<Long, ArcadeGame>,
) {
    fun game(crc: Long): ArcadeGame? = games[crc]

    companion object {
        fun parse(input: InputStream): ArcadeList {
            val games = HashMap<Long, ArcadeGame>()
            input.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    addLine(line, games)
                }
            }
            return ArcadeList(games)
        }

        private fun addLine(
            line: String,
            games: MutableMap<Long, ArcadeGame>,
        ) {
            val columns = line.split('\t')
            if (columns.size != COLUMNS || columns[0].length != CRC_HEX_LENGTH) {
                return
            }
            val crc = columns[0].toLongOrNull(16)
            val width = columns[5].toIntOrNull()
            val height = columns[6].toIntOrNull()
            if (crc == null || width == null || height == null || columns[1].isEmpty()) {
                return
            }
            games[crc] = ArcadeGame(columns[1], columns[2], columns[3], columns[4], width, height, columns[7] == "v")
        }
    }
}
