package dev.neolao.omniretro.bios

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.zip.CRC32

class SegaCdGateTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val all = listOf("bios_CD_U.bin", "bios_CD_E.bin", "bios_CD_J.bin")

    @Test
    fun `a USA game starts with the USA bios`() {
        assertEquals(BiosGate.Go, checkSegaCdBios("Sonic CD (USA).chd", setOf("bios_CD_U.bin"), emptySet()))
    }

    @Test
    fun `a USA and Europe game starts with the Europe bios alone`() {
        assertEquals(BiosGate.Go, checkSegaCdBios("Game (USA, Europe).chd", setOf("bios_CD_E.bin"), emptySet()))
    }

    @Test
    fun `a game without region tag starts with the Japan bios alone`() {
        assertEquals(BiosGate.Go, checkSegaCdBios("Game.chd", setOf("bios_CD_J.bin"), emptySet()))
    }

    @Test
    fun `a World game starts with any bios`() {
        assertEquals(BiosGate.Go, checkSegaCdBios("Game (World).chd", setOf("bios_CD_E.bin"), emptySet()))
    }

    @Test
    fun `a Japan game is refused with only the USA bios`() {
        val gate = checkSegaCdBios("Game (Japan).chd", setOf("bios_CD_U.bin"), emptySet())

        assertEquals(BiosGate.Missing(listOf("bios_CD_J.bin")), gate)
    }

    @Test
    fun `a USA game with the USA bios in another version is refused as wrong version`() {
        val gate = checkSegaCdBios("Game (USA).chd", emptySet(), setOf("bios_CD_U.bin"))

        assertEquals(BiosGate.WrongVersion(listOf("bios_CD_U.bin")), gate)
    }

    @Test
    fun `a wrong version of a bios the game does not need is a missing bios`() {
        val gate = checkSegaCdBios("Game (USA).chd", emptySet(), setOf("bios_CD_J.bin"))

        assertEquals(BiosGate.Missing(listOf("bios_CD_U.bin")), gate)
    }

    @Test
    fun `a game without region tag and no usable bios is refused naming the three files`() {
        assertEquals(BiosGate.Missing(all), checkSegaCdBios("Game.chd", emptySet(), emptySet()))
    }

    @Test
    fun `a region word in the title is not a region tag`() {
        assertEquals(listOf("bios_CD_U.bin"), segaCdBiosFor("Japan Quest (USA).chd"))
    }

    @Test
    fun `a region word outside parentheses is ignored`() {
        assertEquals(all, segaCdBiosFor("Europe Tour.chd"))
    }

    @Test
    fun `a bios file of the system directory is usable only with an accepted content`() {
        val dir = temp.newFolder("system")
        dir.resolve("bios_CD_U.bin").writeBytes(ByteArray(131072))

        assertEquals(emptySet<String>(), usableBios(BIOS_CATALOG, dir))
    }

    @Test
    fun `a bios file of the system directory with an accepted content is usable`() {
        val dir = temp.newFolder("system")
        val content = ByteArray(2048) { (it * 7).toByte() }
        dir.resolve("good.bin").writeBytes(content)
        dir.resolve("other.bin").writeBytes(ByteArray(2048))
        val checksum = CRC32()
        checksum.update(content)
        val crc = checksum.value
        val catalog =
            listOf(
                BiosEntry("segacd", "good.bin", 2048, setOf(crc), required = true),
                BiosEntry("segacd", "other.bin", 2048, setOf(crc), required = true),
                BiosEntry("segacd", "absent.bin", 2048, setOf(crc), required = true),
            )

        assertEquals(setOf("good.bin"), usableBios(catalog, dir))
    }
}
