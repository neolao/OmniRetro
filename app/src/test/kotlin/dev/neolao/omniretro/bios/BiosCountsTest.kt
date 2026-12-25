package dev.neolao.omniretro.bios

import org.junit.Assert.assertEquals
import org.junit.Test

class BiosCountsTest {
    private fun entry(required: Boolean) = BiosEntry("gba", "bios.bin", 9, setOf(1), required)

    private val found = BiosStatus.Found(BiosSource.BiosFolder("n"))

    @Test
    fun `counts nothing for no line`() {
        assertEquals(BiosCounts(0, 0), biosCounts(emptyList()))
    }

    @Test
    fun `counts found files, required or not`() {
        val lines =
            listOf(
                BiosLine(entry(required = true), found, copyFailed = false),
                BiosLine(entry(required = false), found, copyFailed = false),
            )
        assertEquals(BiosCounts(2, 0), biosCounts(lines))
    }

    @Test
    fun `counts a missing required file but not a missing optional one`() {
        val lines =
            listOf(
                BiosLine(entry(required = true), BiosStatus.Missing, copyFailed = false),
                BiosLine(entry(required = false), BiosStatus.Missing, copyFailed = false),
            )
        assertEquals(BiosCounts(0, 1), biosCounts(lines))
    }

    @Test
    fun `counts a required file of the wrong version as missing`() {
        assertEquals(
            BiosCounts(0, 1),
            biosCounts(listOf(BiosLine(entry(required = true), BiosStatus.WrongVersion, copyFailed = false))),
        )
    }

    @Test
    fun `counts a found file that could not be copied as not found`() {
        val lines =
            listOf(
                BiosLine(entry(required = true), found, copyFailed = true),
                BiosLine(entry(required = false), found, copyFailed = true),
            )
        assertEquals(BiosCounts(0, 1), biosCounts(lines))
    }
}
