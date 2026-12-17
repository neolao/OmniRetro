package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryIndexTest {
    private val index =
        LibraryIndex(
            mapOf(
                "primary:roms" to
                    FolderIndex(
                        reachable = false,
                        entries =
                            mapOf(
                                "a.gba" to LibraryEntry(10, 20, 0x00000001L, "gba", "a.gba"),
                                "we\tird\nsub\\dir/na\rme.gba" to
                                    LibraryEntry(1, 2, 0xFFFFFFFFL, "gba", "na\rme.gba"),
                                "x.zip" to LibraryEntry(3, 4, 0, null, "x.zip"),
                                "PS/a b.cue" to
                                    LibraryEntry(5, 6, 7, "psx", "a b.cue", listOf("a b.bin", "ta\tb.bin")),
                            ),
                    ),
                "tab\tfolder" to FolderIndex(true, emptyMap()),
            ),
        )

    @Test
    fun `gives the references of the sheets in the directory of a path only`() {
        assertEquals(
            mapOf("a b.cue" to listOf("a b.bin", "ta\tb.bin")),
            index.referencesBeside("primary:roms", "PS/x.chd"),
        )
        assertEquals(emptyMap<String, List<String>>(), index.referencesBeside("primary:roms", "x.chd"))
        assertEquals(emptyMap<String, List<String>>(), index.referencesBeside("other", "PS/x.chd"))
    }

    @Test
    fun `decodes what it encoded`() {
        assertEquals(index, decodeLibraryIndex(encodeLibraryIndex(index)))
    }

    @Test
    fun `encodes the crc as eight hex digits and no title`() {
        val text = encodeLibraryIndex(index)

        assertEquals(true, text.lines().any { it.startsWith("E\ta.gba\t10\t20\t00000001\tgba\t") })
    }

    @Test
    fun `gives an empty index for an unknown version`() {
        val text = encodeLibraryIndex(index).replaceFirst("1\n", "99\n")

        assertEquals(LibraryIndex(), decodeLibraryIndex(text))
    }

    @Test
    fun `gives an empty index for the version 1 header written before NES and SNES zips were read`() {
        val text = "omniretro-library\t1\nF\tprimary:roms\t1\nE\tx.zip\t3\t4\t00000000\t\tx.zip\n"

        assertEquals(LibraryIndex(), decodeLibraryIndex(text))
    }

    @Test
    fun `gives an empty index for the version 2 header written before bin files could be games`() {
        val text = "omniretro-library\t2\nF\tprimary:roms\t1\nE\tx.bin\t3\t4\t00000000\t\tx.bin\n"

        assertEquals(LibraryIndex(), decodeLibraryIndex(text))
    }

    @Test
    fun `gives an empty index for the version 3 header written before the Atari systems`() {
        val text = "omniretro-library\t3\nF\tprimary:roms\t1\nE\tx.zip\t3\t4\t00000000\t\tx.zip\n"

        assertEquals(LibraryIndex(), decodeLibraryIndex(text))
    }

    @Test
    fun `gives an empty index for the version 4 header written before the PC Engine, Neo Geo Pocket and WonderSwan`() {
        val text = "omniretro-library\t4\nF\tprimary:roms\t1\nE\tx.zip\t3\t4\t00000000\t\tx.zip\n"

        assertEquals(LibraryIndex(), decodeLibraryIndex(text))
    }

    @Test
    fun `gives an empty index for garbage and empty text`() {
        assertEquals(LibraryIndex(), decodeLibraryIndex("\u0000\u0001 garbage"))
        assertEquals(LibraryIndex(), decodeLibraryIndex(""))
    }

    @Test
    fun `gives an empty index when a line is malformed or an entry has no folder`() {
        val good = encodeLibraryIndex(index)
        assertEquals(LibraryIndex(), decodeLibraryIndex(good + "E\tonly\ttwo\n"))
        assertEquals(LibraryIndex(), decodeLibraryIndex(good.replace("10\t20", "ten\t20")))
        assertEquals(LibraryIndex(), decodeLibraryIndex("omniretro-library\t5\nE\ta.gba\t1\t2\t00000001\tgba\ta.gba\n"))
    }

    @Test
    fun `gives an empty index for a version 5 index so the library is scanned again`() {
        val version5 = encodeLibraryIndex(index).replaceFirst("omniretro-library\t8", "omniretro-library\t5")

        assertEquals(LibraryIndex(), decodeLibraryIndex(version5))
    }

    @Test
    fun `gives an empty index for a version 6 index written before Nintendo 64 and PSP zips were read`() {
        val version6 = encodeLibraryIndex(index).replaceFirst("omniretro-library\t8", "omniretro-library\t6")

        assertEquals(LibraryIndex(), decodeLibraryIndex(version6))
    }

    @Test
    fun `gives an empty index for a version 7 index written before the cue and m3u sheets were read`() {
        val version7 = encodeLibraryIndex(index).replaceFirst("omniretro-library\t8", "omniretro-library\t7")

        assertEquals(LibraryIndex(), decodeLibraryIndex(version7))
    }

    @Test
    fun `keeps the names a sheet references in order`() {
        val decoded = decodeLibraryIndex(encodeLibraryIndex(index))

        val entry =
            decoded.folders
                .getValue("primary:roms")
                .entries
                .getValue("PS/a b.cue")
        assertEquals(listOf("a b.bin", "ta\tb.bin"), entry.references)
    }
}
