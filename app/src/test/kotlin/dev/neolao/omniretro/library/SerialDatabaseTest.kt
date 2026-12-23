package dev.neolao.omniretro.library

import dev.neolao.omniretro.rom.CountingFile
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.rom.SERIAL_SYSTEMS
import dev.neolao.omniretro.rom.discSerial
import dev.neolao.omniretro.rom.openDiscImage
import dev.neolao.omniretro.rom.resourceBytes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SerialDatabaseTest {
    private val tsv =
        "# source: somewhere\n" +
            "SLPS-01204\tKoushien (Japan)\n" +
            "T-93175\tNinjas (USA)\n" +
            "no tab line\n" +
            "\tNo Serial\n" +
            "BAD SERIAL\tSpace\n" +
            "SLUS-00001\t\n" +
            "SLPS-01204\tKoushien second\n" +
            "\n"

    private fun load() = SerialDatabase.parse(tsv.byteInputStream())

    @Test
    fun `finds a title by serial`() {
        assertEquals("Ninjas (USA)", load().titleOfDisc("T-93175"))
    }

    @Test
    fun `gives null for an unknown serial`() {
        assertNull(load().titleOfDisc("SLUS-12345"))
    }

    @Test
    fun `ignores comments and lines that do not fit`() {
        assertNull(load().titleOfDisc("no tab line"))
        assertNull(load().titleOfDisc("BAD SERIAL"))
        assertNull(load().titleOfDisc("SLUS-00001"))
    }

    @Test
    fun `keeps the last line of a serial listed twice`() {
        assertEquals("Koushien second", load().titleOfDisc("SLPS-01204"))
    }

    private fun segaCdDatabase() =
        SerialDatabase.parse(
            (
                "4407-00\tMega Game (USA)\n4415\tOther Game (USA)\n" +
                    "T-95035\tThird Game (USA)\nT-115075-50\tSeventh (Japan)\nMK-4652-50\tPrince (Europe)\n"
            ).byteInputStream(),
        )

    @Test
    fun `looks a disc serial up without the MK prefix`() {
        assertEquals("Mega Game (USA)", segaCdDatabase().titleOfDisc("MK-4407-00"))
    }

    @Test
    fun `looks a disc serial up without its first version when that version is not listed`() {
        assertEquals("Other Game (USA)", segaCdDatabase().titleOfDisc("MK-4415-00"))
        assertEquals("Third Game (USA)", segaCdDatabase().titleOfDisc("T-95035-00"))
    }

    @Test
    fun `does not take the title of another version, which may be another region`() {
        assertNull(segaCdDatabase().titleOfDisc("T-95035-05"))
    }

    @Test
    fun `looks a disc serial up as it is first`() {
        assertEquals("Seventh (Japan)", segaCdDatabase().titleOfDisc("T-115075-50"))
        assertEquals("Ninjas (USA)", load().titleOfDisc("T-93175"))
        assertEquals("Prince (Europe)", segaCdDatabase().titleOfDisc("MK-4652-50"))
    }

    @Test
    fun `gives null for a disc serial that is not listed`() {
        assertNull(segaCdDatabase().titleOfDisc("MK-9999-00"))
        assertNull(segaCdDatabase().titleOfDisc("T-99999"))
        assertNull(load().titleOfDisc("SLUS-12345"))
    }

    // The tests run in the app module directory.
    private fun shipped(system: String) = File("src/main/assets/gamedb/serial-$system.tsv")

    @Test
    fun `every serial system is a known system and has its serial database asset`() {
        for (system in SERIAL_SYSTEMS) {
            assertTrue("$system is not a known system", system in KNOWN_SYSTEMS)
            assertTrue("no serial database for $system", shipped(system).isFile)
        }
    }

    @Test
    fun `every shipped serial database finds the title of every data line and the known ones`() {
        val known =
            mapOf(
                "psx" to ("SLPS-01204" to "'98 Koushien - Koukou Yakyuu Simulation (Japan)"),
                "segacd" to ("T-49064" to "A-Rank Thunder - Tanjou-hen (Japan)"),
                "psp" to ("ULUS-10080" to "007 - From Russia with Love (USA)"),
            )
        for (system in SERIAL_SYSTEMS) {
            val lines = shipped(system).readLines().filter { !it.startsWith("#") && it.isNotBlank() }
            val db = shipped(system).inputStream().use { SerialDatabase.parse(it) }
            val expected = lines.associate { it.substringBefore('\t') to it.substringAfter('\t') }

            assertTrue(system, expected.size > 100)
            for ((serial, title) in expected) {
                assertEquals("$system $serial", title, db.titleOfDisc(serial))
            }
        }
        for ((system, expected) in known) {
            val db = shipped(system).inputStream().use { SerialDatabase.parse(it) }

            assertEquals(system, expected.second, db.titleOfDisc(expected.first))
        }
    }

    @Test
    fun `finds the title of a Sega CD serial the list holds with its MK prefix`() {
        val db = shipped("segacd").inputStream().use { SerialDatabase.parse(it) }

        assertEquals("Prince of Persia (Europe)", db.titleOfDisc("MK-4652-50"))
    }

    @Test
    fun `finds the title of the serial read from a Mega CD disc image`() {
        val image = checkNotNull(openDiscImage("a.chd", CountingFile(resourceBytes("segacd-mode1.chd")).open))

        assertEquals("Mega Game (USA)", segaCdDatabase().titleOfDisc(discSerial("segacd", image)))
    }

    @Test
    fun `a serial shared by several games or regions is not shipped and one shared by discs has no disc mark`() {
        val segaCd = shipped("segacd").inputStream().use { SerialDatabase.parse(it) }
        val playStation = shipped("psx").inputStream().use { SerialDatabase.parse(it) }

        assertNull("Hook and 3 Ninjas Kick Back", segaCd.titleOfDisc("T-93175"))
        assertNull("Batman Returns of Europe and of the USA", segaCd.titleOfDisc("4401"))
        assertNull("Sonic CD of Europe, the one of the USA being listed without a serial", segaCd.titleOfDisc("4407"))
        assertEquals("Final Fantasy VII (USA)", playStation.titleOfDisc("SCUS-94163"))
        assertEquals("Metal Gear Solid (USA) (Disc 1)", playStation.titleOfDisc("SLUS-00594"))
    }

    @Test
    fun `every PlayStation and PSP serial has the form of what a disc carries`() {
        val form = Regex("[A-Z]{4}-[0-9]{5}")
        for (system in listOf("psx", "psp")) {
            val serials = shipped(system).readLines().filter { !it.startsWith("#") }.map { it.substringBefore('\t') }

            assertTrue(system, serials.isNotEmpty())
            assertEquals(system, emptyList<String>(), serials.filter { !form.matches(it) })
        }
    }
}
