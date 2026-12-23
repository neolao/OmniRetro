package dev.neolao.omniretro.rom

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RomResolverTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val romBytes = byteArrayOf(1, 2, 3, 4, 5)

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun resolve(
        name: String,
        bytes: ByteArray,
        dir: File = tmp.newFolder(),
        listedSystem: String? = null,
    ): RomResolution = resolveRom(name, ByteArrayInputStream(bytes), dir, listedSystem, null)

    @Test
    fun `a gba game is on a handheld screen and an unknown system has none`() {
        assertEquals(ScreenKind.Handheld, screenOf("gba"))
        assertNull(screenOf("dreamcast"))
    }

    @Test
    fun `a gba game is 240 by 160 and an unknown system has no size`() {
        assertEquals(GameSize(240, 160), gameSizeOf("gba"))
        assertEquals(1.5f, GameSize(240, 160).aspect, 0.0001f)
        assertNull(gameSizeOf("dreamcast"))
    }

    @Test
    fun `prepares a gba file with its bytes and the mgba core`() {
        val dir = tmp.newFolder("rom")

        val result = resolve("game.gba", romBytes, dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(Core.MGBA, prepared.core)
        assertEquals("gba", prepared.system)
        assertEquals(File(dir, "game.gba"), prepared.file)
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `extracts the gba entry of a zip under the inner name`() {
        val dir = tmp.newFolder("rom")

        val result = resolve("archive.zip", zipOf("inner.gba" to romBytes), dir)

        val prepared = result as RomResolution.Prepared
        assertEquals("gba", prepared.system)
        assertEquals(File(dir, "inner.gba"), prepared.file)
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `accepts an uppercase extension`() {
        val result = resolve("GAME.GBA", romBytes)

        assertTrue(result is RomResolution.Prepared)
        assertEquals("GAME.GBA", (result as RomResolution.Prepared).file.name)
    }

    @Test
    fun `writes a path-traversal entry only inside the target dir`() {
        val dir = tmp.newFolder("rom")

        val result = resolve("evil.zip", zipOf("dir/../x.gba" to romBytes), dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(File(dir, "x.gba"), prepared.file)
        assertEquals(listOf("x.gba"), dir.list()!!.toList())
        assertEquals(listOf("rom"), tmp.root.list()!!.toList())
    }

    @Test
    fun `picks the gba entry among several zip entries`() {
        val other = byteArrayOf(9, 9)
        val zip = zipOf("readme.txt" to other, "game.gba" to romBytes, "cover.png" to other)

        val result = resolve("pack.zip", zip)

        val prepared = result as RomResolution.Prepared
        assertEquals("game.gba", prepared.file.name)
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `refuses an unsupported extension naming the file`() {
        val result = resolve("mario.dsk", romBytes)

        assertEquals(RomResolution.Failure.Unsupported("mario.dsk"), result)
    }

    @Test
    fun `refuses a zip without gba entry naming the zip`() {
        val result = resolve("pack.zip", zipOf("mario.dsk" to romBytes))

        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), result)
    }

    @Test
    fun `reports a corrupt zip naming the file`() {
        val result = resolve("broken.zip", byteArrayOf(0x10, 0x20, 0x30, 0x40, 0x50, 0x60))

        assertEquals(RomResolution.Failure.CorruptZip("broken.zip"), result)
    }

    @Test
    fun `reports an empty file naming the file`() {
        val result = resolve("empty.gba", ByteArray(0))

        assertEquals(RomResolution.Failure.Empty("empty.gba"), result)
    }

    @Test
    fun `reports a truncated zip as corrupt and leaves no partial file`() {
        val dir = tmp.newFolder("rom")
        val bigRom = ByteArray(5000) { (it * 31).toByte() }
        val zip = zipOf("game.gba" to bigRom)
        val truncated = zip.copyOf(zip.size / 2)

        val result = resolve("cut.zip", truncated, dir)

        assertEquals(RomResolution.Failure.CorruptZip("cut.zip"), result)
        assertEquals(emptyList<String>(), dir.list()!!.toList())
    }

    @Test
    fun `reports a zip holding an empty gba entry as empty`() {
        val result = resolve("hollow.zip", zipOf("game.gba" to ByteArray(0)))

        assertEquals(RomResolution.Failure.Empty("hollow.zip"), result)
    }

    @Test
    fun `skips a directory entry named like a gba and extracts the real one`() {
        val dir = tmp.newFolder("rom")
        val zip = zipOf("x.gba/" to ByteArray(0), "game.gba" to romBytes)

        val result = resolve("pack.zip", zip, dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(File(dir, "game.gba"), prepared.file)
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `refuses a file name without extension naming the file`() {
        val result = resolve("game", romBytes)

        assertEquals(RomResolution.Failure.Unsupported("game"), result)
    }

    @Test
    fun `writes a backslash entry directly in the target dir`() {
        val dir = tmp.newFolder("rom")

        val result = resolve("evil.zip", zipOf("dir\\..\\x.gba" to romBytes), dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(File(dir, "x.gba"), prepared.file)
        assertEquals(listOf("x.gba"), dir.list()!!.toList())
    }

    @Test
    fun `writes a display name with dot-dot only inside the target dir`() {
        val dir = tmp.newFolder("rom")

        val result = resolve("../x.gba", romBytes, dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(File(dir, "x.gba"), prepared.file)
        assertEquals(listOf("rom"), tmp.root.list()!!.toList())
    }

    @Test
    fun `prepares a game from an opened stream`() {
        val dir = tmp.newFolder("rom")

        val result = prepareRom("game.gba", { ByteArrayInputStream(romBytes) }, dir, null, null, {})

        val prepared = result as RomResolution.Prepared
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `reports unreadable when the provider gives no stream`() {
        val result = prepareRom("game.gba", { null }, tmp.newFolder("rom"), null, null, {})

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
    }

    @Test
    fun `reports unreadable and the cause when opening throws IOException`() {
        val errors = mutableListOf<Exception>()
        val failure = FileNotFoundException("offline")

        val result = prepareRom("game.gba", { throw failure }, tmp.newFolder("rom"), null, null, { errors.add(it) })

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
        assertEquals(listOf<Exception>(failure), errors)
    }

    @Test
    fun `reports unreadable when opening throws SecurityException`() {
        val result =
            prepareRom("game.gba", { throw SecurityException("revoked") }, tmp.newFolder("rom"), null, null, {})

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
    }

    @Test
    fun `reports unreadable when opening throws IllegalArgumentException`() {
        val result =
            prepareRom("game.gba", { throw IllegalArgumentException("bad uri") }, tmp.newFolder("rom"), null, null, {})

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
    }

    @Test
    fun `launches the first playable entry of a zip, skipping notes`() {
        val zip = zipOf("notes.txt" to romBytes, "a/first.gba" to byteArrayOf(9), "second.gba" to romBytes)

        val prepared = resolve("x.zip", zip) as RomResolution.Prepared

        assertEquals("first.gba", prepared.file.name)
        assertArrayEquals(byteArrayOf(9), prepared.file.readBytes())
    }

    @Test
    fun `reports a corrupt zip for an entry name that is not valid UTF-8`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out, Charsets.ISO_8859_1).use { zip ->
            zip.putNextEntry(ZipEntry("caf\u00E9\u00FF.gba"))
            zip.write(romBytes)
            zip.closeEntry()
        }

        assertEquals(RomResolution.Failure.CorruptZip("x.zip"), resolve("x.zip", out.toByteArray()))
    }

    private fun assertPlatform(
        fileName: String,
        system: String,
        core: Core,
        screen: ScreenKind,
        size: GameSize,
        thumbnails: String,
    ) {
        val platform = platformOf(fileName, emptyList())!!
        assertEquals(system, platform.system)
        assertEquals(core, platform.core)
        assertEquals(screen, platform.screen)
        assertEquals(size, platform.size)
        assertEquals(thumbnails, platform.thumbnails)
    }

    @Test
    fun `each console extension plays on its own system and core`() {
        val tv = ScreenKind.Television
        val nes = "Nintendo_-_Nintendo_Entertainment_System"
        val snes = "Nintendo_-_Super_Nintendo_Entertainment_System"
        assertPlatform("a.nes", "nes", Core.FCEUMM, tv, GameSize(256, 240), nes)
        assertPlatform("a.sfc", "snes", Core.SNES9X, tv, GameSize(256, 224), snes)
        assertPlatform("a.smc", "snes", Core.SNES9X, tv, GameSize(256, 224), snes)
        assertPlatform("a.gb", "gb", Core.GAMBATTE, ScreenKind.Handheld, GameSize(160, 144), "Nintendo_-_Game_Boy")
        assertPlatform(
            "a.gbc",
            "gbc",
            Core.GAMBATTE,
            ScreenKind.Handheld,
            GameSize(160, 144),
            "Nintendo_-_Game_Boy_Color",
        )
    }

    @Test
    fun `each sega extension plays on its own system and core`() {
        val tv = ScreenKind.Television
        val md = "Sega_-_Mega_Drive_-_Genesis"
        assertPlatform("a.md", "md", Core.GENESIS_PLUS_GX, tv, GameSize(320, 224), md)
        assertPlatform("a.gen", "md", Core.GENESIS_PLUS_GX, tv, GameSize(320, 224), md)
        assertPlatform("a.smd", "md", Core.GENESIS_PLUS_GX, tv, GameSize(320, 224), md)
        assertPlatform("a.sms", "sms", Core.GENESIS_PLUS_GX, tv, GameSize(256, 192), "Sega_-_Master_System_-_Mark_III")
        assertPlatform(
            "a.gg",
            "gg",
            Core.GENESIS_PLUS_GX,
            ScreenKind.Handheld,
            GameSize(160, 144, 4, 3),
            "Sega_-_Game_Gear",
        )
    }

    @Test
    fun `a nds file plays on the Nintendo DS with the melonDS DS core`() {
        assertPlatform(
            "a.nds",
            "nds",
            Core.MELONDS_DS,
            ScreenKind.Handheld,
            GameSize(256, 384),
            "Nintendo_-_Nintendo_DS",
        )
        assertEquals("melondsds", Core.MELONDS_DS.id)
        assertEquals("libmelondsds_libretro_android.so", Core.MELONDS_DS.libraryFileName)
    }

    @Test
    fun `each atari extension plays on its own system and core`() {
        val tv = ScreenKind.Television
        val handheld = ScreenKind.Handheld
        assertPlatform("a.a26", "atari2600", Core.STELLA, tv, GameSize(160, 210, 4, 3), "Atari_-_2600")
        assertPlatform("a.a78", "atari7800", Core.PROSYSTEM, tv, GameSize(320, 223, 4, 3), "Atari_-_7800")
        assertPlatform("a.lnx", "lynx", Core.HANDY, handheld, GameSize(160, 102), "Atari_-_Lynx")
        assertPlatform("a.lyx", "lynx", Core.HANDY, handheld, GameSize(160, 102), "Atari_-_Lynx")
        assertEquals("stella", Core.STELLA.id)
        assertEquals("prosystem", Core.PROSYSTEM.id)
        assertEquals("handy", Core.HANDY.id)
    }

    @Test
    fun `a zip holding an atari game resolves to its system`() {
        for ((entry, system) in listOf("a.a26" to "atari2600", "a.a78" to "atari7800", "a.lnx" to "lynx")) {
            val prepared =
                resolve("pack.zip", zipOf("readme.txt" to romBytes, entry to romBytes)) as RomResolution.Prepared

            assertEquals(entry, system, prepared.system)
        }
    }

    @Test
    fun `a bin file plays on the atari 2600 when a folder above it is named like one`() {
        for (folder in listOf("Atari 2600", "atari2600", "2600", "VCS", "Atari VCS", "Atari - 2600")) {
            assertEquals(folder, "atari2600", platformOf("x.bin", listOf("Games", folder))?.system)
        }
    }

    @Test
    fun `a bin file plays on the atari 7800 when a folder above it is named like one`() {
        for (folder in listOf("Atari 7800", "atari7800", "7800", "Atari - 7800")) {
            assertEquals(folder, "atari7800", platformOf("x.bin", listOf("Games", folder))?.system)
        }
    }

    @Test
    fun `each system has its own folder names for a bin`() {
        assertEquals("md", platformOf("x.bin", listOf("ROMs", "Genesis"))?.system)
        assertEquals("atari2600", platformOf("x.bin", listOf("Atari 2600"))?.system)
    }

    @Test
    fun `a bin under two system folder names plays on the system of the first one`() {
        assertEquals("md", platformOf("x.bin", listOf("Genesis", "Atari 2600"))?.system)
        assertEquals("atari2600", platformOf("x.bin", listOf("Atari 2600", "Genesis"))?.system)
        assertEquals("atari7800", platformOf("x.bin", listOf("ROMs", "7800", "2600"))?.system)
    }

    @Test
    fun `a bin file in an unrelated or near-miss folder is not a game`() {
        assertNull(platformOf("x.bin", listOf("ROMs", "Atari Hacks", "Atari 5200", "26000")))
        assertNull(platformOf("x.bin", listOf("Lynx")))
    }

    @Test
    fun `a bin listed as atari resolves whatever folders hold it now and a picked bin is refused`() {
        for ((system, core) in listOf("atari2600" to Core.STELLA, "atari7800" to Core.PROSYSTEM)) {
            val listed = resolve("x.bin", romBytes, listedSystem = system) as RomResolution.Prepared
            assertEquals(system, listed.system)
            assertEquals(core, listed.core)
        }
        assertEquals(RomResolution.Failure.Unsupported("x.bin"), resolve("x.bin", romBytes))
        assertEquals(RomResolution.Failure.Unsupported("x.bin"), resolve("x.bin", romBytes, listedSystem = "lynx"))
    }

    @Test
    fun `a zip listed as atari 7800 launches the entry whose crc is that of its content after the header`() {
        val first = ByteArray(1024) { 1 }
        val second = ByteArray(2048) { 2 }
        val crc = CRC32().apply { update(second) }.value
        val header = byteArrayOf(1) + "ATARI7800".toByteArray() + ByteArray(118)
        val zip = zipOf("first.a78" to header + first, "second.a78" to header + second)
        val dir = tmp.newFolder("a7800")

        val resolution = prepareRom("pack.zip", { ByteArrayInputStream(zip) }, dir, "atari7800", crc, {})

        assertEquals("second.a78", (resolution as RomResolution.Prepared).file.name)
    }

    @Test
    fun `each mednafen extension plays on its own system and core`() {
        val tv = ScreenKind.Television
        val handheld = ScreenKind.Handheld
        val pce = "NEC_-_PC_Engine_-_TurboGrafx_16"
        assertPlatform("a.pce", "pce", Core.MEDNAFEN_PCE_FAST, tv, GameSize(256, 224), pce)
        assertPlatform("a.ngp", "ngp", Core.MEDNAFEN_NGP, handheld, GameSize(160, 152), "SNK_-_Neo_Geo_Pocket")
        assertPlatform("a.ngc", "ngc", Core.MEDNAFEN_NGP, handheld, GameSize(160, 152), "SNK_-_Neo_Geo_Pocket_Color")
        assertPlatform("a.ws", "ws", Core.MEDNAFEN_WSWAN, handheld, GameSize(224, 144), "Bandai_-_WonderSwan")
        assertPlatform("a.wsc", "wsc", Core.MEDNAFEN_WSWAN, handheld, GameSize(224, 144), "Bandai_-_WonderSwan_Color")
        assertEquals("mednafen_pce_fast", Core.MEDNAFEN_PCE_FAST.id)
        assertEquals("mednafen_ngp", Core.MEDNAFEN_NGP.id)
        assertEquals("mednafen_wswan", Core.MEDNAFEN_WSWAN.id)
        assertEquals("libmednafen_wswan_libretro_android.so", Core.MEDNAFEN_WSWAN.libraryFileName)
    }

    @Test
    fun `a zip holding a mednafen game resolves to its system`() {
        for ((entry, system) in listOf(
            "a.pce" to "pce",
            "a.ngp" to "ngp",
            "a.ngc" to "ngc",
            "a.ws" to "ws",
            "a.wsc" to "wsc",
        )) {
            val prepared =
                resolve("pack.zip", zipOf("readme.txt" to romBytes, entry to romBytes)) as RomResolution.Prepared

            assertEquals(entry, system, prepared.system)
        }
    }

    @Test
    fun `a bin file is not a game of the mednafen systems`() {
        for (folder in listOf("PC Engine", "pce", "WonderSwan", "ngp")) {
            assertNull(folder, platformOf("x.bin", listOf("Games", folder)))
        }
    }

    @Test
    fun `a zip listed as pc engine launches the entry whose crc is that of its content after the header`() {
        val first = ByteArray(8192) { 1 }
        val second = ByteArray(16384) { 2 }
        val crc = CRC32().apply { update(second) }.value
        val header = ByteArray(512)
        val zip = zipOf("first.pce" to header + first, "second.pce" to header + second)
        val dir = tmp.newFolder("pce")

        val resolution = prepareRom("pack.zip", { ByteArrayInputStream(zip) }, dir, "pce", crc, {})

        assertEquals("second.pce", (resolution as RomResolution.Prepared).file.name)
    }

    @Test
    fun `a dsi or ids file is not a game`() {
        assertNull(platformOf("a.dsi", emptyList()))
        assertNull(platformOf("a.ids", emptyList()))
    }

    @Test
    fun `a zip holding a nds game resolves to nds`() {
        val prepared =
            resolve("pack.zip", zipOf("readme.txt" to romBytes, "game.nds" to romBytes)) as RomResolution.Prepared

        assertEquals("nds", prepared.system)
        assertEquals(Core.MELONDS_DS, prepared.core)
    }

    @Test
    fun `a zip holding a sega game resolves to its system`() {
        for ((entry, system) in listOf(
            "a.md" to "md",
            "a.gen" to "md",
            "a.smd" to "md",
            "a.sms" to "sms",
            "a.gg" to "gg",
        )) {
            val prepared =
                resolve(
                    "pack.zip",
                    zipOf("readme.txt" to romBytes, entry to romBytes),
                ) as RomResolution.Prepared

            assertEquals(entry, system, prepared.system)
            assertEquals(Core.GENESIS_PLUS_GX, prepared.core)
        }
    }

    @Test
    fun `a bin file plays on the mega drive when a folder above it is named like one`() {
        for (folder in listOf(
            "Mega Drive",
            "MD",
            "Sega - Mega Drive - Genesis",
            "genesis",
            "SEGA GENESIS",
            "megadrive",
            "Sega Mega Drive",
            "Sega Megadrive",
        )) {
            assertEquals(folder, "md", platformOf("x.bin", listOf("Games", folder, "Hacks"))?.system)
        }
    }

    @Test
    fun `a bin file plays on the mega drive when the rom folder root is named like one`() {
        assertEquals("md", platformOf("x.BIN", listOf("Genesis"))?.system)
    }

    @Test
    fun `a bin file with no mega drive folder name is not a game`() {
        assertNull(platformOf("x.bin", listOf("ROMs", "Games")))
        assertNull(platformOf("x.bin", listOf("Mega Drive Hacks", "Master System", "psx")))
        assertNull(platformOf("x.bin", emptyList()))
    }

    @Test
    fun `a folder name never changes what another extension plays on`() {
        assertEquals("gba", platformOf("x.gba", listOf("megadrive"))?.system)
    }

    @Test
    fun `folder names are the root name then the folders above the file`() {
        assertEquals(listOf("ROMs", "megadrive", "Hacks"), folderNamesOf("ROMs", "megadrive/Hacks/x.bin"))
        assertEquals(listOf("ROMs"), folderNamesOf("ROMs", "x.bin"))
    }

    @Test
    fun `a bin listed as mega drive resolves whatever folders hold it now and a picked bin is refused`() {
        val listed = resolve("x.bin", romBytes, listedSystem = "md") as RomResolution.Prepared
        assertEquals("md", listed.system)
        assertEquals(Core.GENESIS_PLUS_GX, listed.core)
        assertEquals(RomResolution.Failure.Unsupported("x.bin"), resolve("x.bin", romBytes))
        assertEquals(RomResolution.Failure.Unsupported("x.bin"), resolve("x.bin", romBytes, listedSystem = "gba"))
    }

    @Test
    fun `a file of another system than the listed one is refused`() {
        assertEquals(RomResolution.Failure.Unsupported("x.gba"), resolve("x.gba", romBytes, listedSystem = "md"))
    }

    @Test
    fun `a zip listed as mega drive launches its mega drive entry past another system entry`() {
        val zip = zipOf("a.gba" to romBytes, "b.md" to romBytes)

        val prepared = resolve("pack.zip", zip, listedSystem = "md") as RomResolution.Prepared

        assertEquals("md", prepared.system)
        assertEquals("b.md", prepared.file.name)
    }

    @Test
    fun `a zip holding a bin listed as mega drive picks that entry and a picked zip is refused`() {
        val zip = zipOf("readme.txt" to romBytes, "x.bin" to romBytes)

        val prepared = resolve("pack.zip", zip, listedSystem = "md") as RomResolution.Prepared
        assertEquals("md", prepared.system)
        assertEquals("x.bin", prepared.file.name)
        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), resolve("pack.zip", zip))
    }

    private fun launchZip(
        zip: ByteArray,
        expectedCrc: Long,
    ): RomResolution {
        val input = { ByteArrayInputStream(zip) }
        return prepareRom("pack.zip", input, tmp.newFolder("rom"), "md", expectedCrc, {})
    }

    @Test
    fun `a zip listed as mega drive launches the entry of the stored crc, not an earlier bin`() {
        val sonic = "sonic".toByteArray()
        val zip = zipOf("Sonic (hack).bin" to romBytes, "Sonic.md" to sonic)
        val crc = CRC32().apply { update(sonic) }.value

        val prepared =
            launchZip(zip, crc) as RomResolution.Prepared
        assertEquals("Sonic.md", prepared.file.name)
    }

    @Test
    fun `a zip listed as mega drive falls back to its first entry when no entry has the stored crc`() {
        val zip = zipOf("Sonic (hack).bin" to romBytes, "Sonic.md" to "sonic".toByteArray())

        val prepared =
            launchZip(zip, 1L) as RomResolution.Prepared
        assertEquals("Sonic (hack).bin", prepared.file.name)
    }

    private fun storedZipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                val entry = ZipEntry(name)
                entry.method = ZipEntry.STORED
                entry.size = bytes.size.toLong()
                entry.compressedSize = bytes.size.toLong()
                entry.crc = CRC32().apply { update(bytes) }.value
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `a stored zip listed as mega drive launches the entry of the stored crc, not an earlier bin`() {
        val sonic = "sonic".toByteArray()
        val zip = storedZipOf("Sonic (hack).bin" to romBytes, "Sonic.md" to sonic)
        val crc = CRC32().apply { update(sonic) }.value

        val prepared = launchZip(zip, crc) as RomResolution.Prepared
        assertEquals("Sonic.md", prepared.file.name)
    }

    @Test
    fun `a zip listed as snes launches the second entry when the crc is that of its content after the copier header`() {
        val first = ByteArray(1024) { 1 }
        val second = ByteArray(2048) { 2 }
        val crc = CRC32().apply { update(second) }.value
        val zip = zipOf("first.sfc" to ByteArray(512) + first, "second.smc" to ByteArray(512) + second)
        val dir = tmp.newFolder("snes")

        val resolution = prepareRom("pack.zip", { ByteArrayInputStream(zip) }, dir, "snes", crc, {})

        val prepared = resolution as RomResolution.Prepared
        assertEquals("second.smc", prepared.file.name)
        assertEquals("snes", prepared.system)
        assertEquals(listOf("second.smc"), dir.list()!!.toList())
    }

    @Test
    fun `a game whose content has another crc leaves no file in the target directory`() {
        val dir = tmp.newFolder("refused")
        val zip = zipOf("a.md" to romBytes)

        val resolution = resolveRom("pack.zip", ByteArrayInputStream(zip), dir, "md", 1L)

        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), resolution)
        assertEquals(emptyList<String>(), dir.list()!!.toList())
    }

    @Test
    fun `a zip listed as gba with only a bin is refused`() {
        val zip = zipOf("x.bin" to romBytes)
        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), resolve("pack.zip", zip, listedSystem = "gba"))
    }

    @Test
    fun `an uppercase extension is recognized`() {
        assertEquals("snes", platformOf("GAME.SFC", emptyList())!!.system)
    }

    @Test
    fun `core library names are the ones vendored`() {
        assertEquals("libfceumm_libretro_android.so", Core.FCEUMM.libraryFileName)
        assertEquals("libsnes9x_libretro_android.so", Core.SNES9X.libraryFileName)
        assertEquals("libgambatte_libretro_android.so", Core.GAMBATTE.libraryFileName)
        assertEquals("libgenesis_plus_gx_libretro_android.so", Core.GENESIS_PLUS_GX.libraryFileName)
        assertEquals("fceumm", Core.FCEUMM.id)
        assertEquals("snes9x", Core.SNES9X.id)
        assertEquals("gambatte", Core.GAMBATTE.id)
        assertEquals("genesis_plus_gx", Core.GENESIS_PLUS_GX.id)
    }

    @Test
    fun `known systems list each playable system once with gba first`() {
        assertEquals(
            listOf(
                "gba",
                "nes",
                "snes",
                "gb",
                "gbc",
                "md",
                "sms",
                "gg",
                "nds",
                "atari2600",
                "atari7800",
                "lynx",
                "pce",
                "ngp",
                "ngc",
                "ws",
                "wsc",
                "n64",
                "psp",
                "psx",
                "segacd",
                "pcecd",
                "arcade",
            ),
            KNOWN_SYSTEMS,
        )
    }

    @Test
    fun `a zip holding a gbc game resolves to gbc`() {
        val result = resolve("pack.zip", zipOf("readme.txt" to romBytes, "game.gbc" to romBytes))

        val prepared = result as RomResolution.Prepared
        assertEquals("gbc", prepared.system)
        assertEquals(Core.GAMBATTE, prepared.core)
    }

    @Test
    fun `a zip holding only a text file is not playable`() {
        val result = resolve("pack.zip", zipOf("readme.txt" to romBytes))

        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), result)
    }

    @Test
    fun `a chd file plays on the system whose folder above it is named like one`() {
        for (folder in listOf("PlayStation", "PSX", "PS1", "Sony - PlayStation", "ps")) {
            assertEquals(folder, "psx", platformOf("x.chd", listOf("Games", folder, "RPG"))?.system)
        }
        for (folder in listOf("Sega CD", "Mega CD", "Sega Mega-CD", "SCD", "Sega - Mega-CD - Sega CD")) {
            assertEquals(folder, "segacd", platformOf("x.CHD", listOf("Games", folder))?.system)
        }
    }

    @Test
    fun `a chd under two disc system folders plays on the first one`() {
        assertEquals("psx", platformOf("x.chd", listOf("PlayStation", "Sega CD"))?.system)
        assertEquals("segacd", platformOf("x.chd", listOf("Sega CD", "PlayStation"))?.system)
    }

    @Test
    fun `a chd file with no disc system folder is not a game`() {
        assertNull(platformOf("x.chd", listOf("ROMs", "Games")))
        assertNull(platformOf("x.chd", listOf("Genesis", "Atari 2600")))
        assertNull(platformOf("x.chd", listOf("PlayStation Hacks", "Sega CD Extras")))
        assertNull(platformOf("x.chd", emptyList()))
    }

    @Test
    fun `a bin file is not placed by a disc system folder and a chd not by a cartridge one`() {
        assertNull(platformOf("x.bin", listOf("PlayStation")))
        assertNull(platformOf("x.chd", listOf("Genesis")))
    }

    @Test
    fun `a chd listed as a disc system resolves and a picked chd is refused`() {
        val psx = resolve("x.chd", romBytes, listedSystem = "psx") as RomResolution.Prepared
        assertEquals("psx", psx.system)
        assertEquals(Core.PCSX_REARMED, psx.core)
        val segaCd = resolve("x.chd", romBytes, listedSystem = "segacd") as RomResolution.Prepared
        assertEquals("segacd", segaCd.system)
        assertEquals(Core.GENESIS_PLUS_GX, segaCd.core)
        assertEquals(RomResolution.Failure.Unsupported("x.chd"), resolve("x.chd", romBytes))
        assertEquals(RomResolution.Failure.Unsupported("x.chd"), resolve("x.chd", romBytes, listedSystem = "md"))
    }

    @Test
    fun `the disc systems are known with their screen, size and thumbnails`() {
        assertEquals(ScreenKind.Television, screenOf("psx"))
        assertEquals(ScreenKind.Television, screenOf("segacd"))
        assertEquals(GameSize(320, 240), gameSizeOf("psx"))
        assertEquals(GameSize(320, 224), gameSizeOf("segacd"))
        assertEquals("Sony_-_PlayStation", thumbnailsOf("psx"))
        assertEquals("Sega_-_Mega-CD_-_Sega_CD", thumbnailsOf("segacd"))
        assertTrue("psx" in KNOWN_SYSTEMS && "segacd" in KNOWN_SYSTEMS)
    }

    @Test
    fun `a PlayStation game is launched in place by its document, keeping its file name`() {
        val disc = discResolution("psx", "Mega Man 8 (Europe).chd") { "content://tree/document/MM8" }
        assertEquals(
            RomResolution.Disc(
                listOf(DiscFile("Mega Man 8 (Europe).chd", "content://tree/document/MM8")),
                Core.PCSX_REARMED,
                "psx",
                listOf("Mega Man 8 (Europe).chd"),
            ),
            disc,
        )
    }

    @Test
    fun `a disc of a PC Engine CD folder plays on pcecd whatever its extension`() {
        val folders =
            listOf("PC Engine CD", "PCE-CD", "TurboGrafx-CD", "NEC - PC Engine CD & TurboGrafx CD")
        for (folder in folders) {
            for (name in listOf("x.cue", "x.chd", "x.m3u")) {
                val platform = platformOf(name, listOf("Games", folder))
                assertEquals("$folder $name", "pcecd", platform?.system)
                assertEquals(Core.MEDNAFEN_PCE_FAST, platform?.core)
            }
        }
    }

    @Test
    fun `a disc in a PC Engine folder is not placed and a pce file stays a HuCard in a PC Engine CD folder`() {
        for (name in listOf("x.cue", "x.chd", "x.m3u")) {
            assertNull(name, platformOf(name, listOf("PC Engine")))
        }
        assertEquals("pce", platformOf("x.pce", listOf("PC Engine CD"))?.system)
        assertEquals("pce", platformOf("x.pce", listOf("Games"))?.system)
    }

    @Test
    fun `the PC Engine CD is known with its screen, size and thumbnails`() {
        assertEquals(ScreenKind.Television, screenOf("pcecd"))
        assertEquals(GameSize(256, 224), gameSizeOf("pcecd"))
        assertEquals("NEC_-_PC_Engine_CD_-_TurboGrafx-CD", thumbnailsOf("pcecd"))
        assertEquals("pcecd", PC_ENGINE_CD_SYSTEM)
    }

    @Test
    fun `a PC Engine CD image is read in place and a PC Engine CD pbp is not`() {
        for (name in listOf("G.cue", "G.chd", "G.m3u")) {
            val disc = discResolution("pcecd", name) { "content://d" }
            assertEquals(name, "pcecd", disc?.system)
            assertEquals(name, Core.MEDNAFEN_PCE_FAST, disc?.core)
        }
        assertNull(discResolution("pcecd", "G.pbp") { "content://d" })
        assertNull(discResolution("pcecd", "G.pce") { "content://d" })
    }

    @Test
    fun `a Sega CD game is launched in place on its core`() {
        val disc = discResolution("segacd", "Sonic CD.chd") { "content://tree/document/SCD" }
        assertEquals(Core.GENESIS_PLUS_GX, disc?.core)
        assertEquals("segacd", disc?.system)
    }

    @Test
    fun `a cartridge system is not launched in place`() {
        assertNull(discResolution("md", "Sonic.md") { "content://tree/document/S" })
        assertNull(discResolution("arcade", "sf2.zip") { "content://tree/document/S" })
    }

    @Test
    fun `a zipped disc is not launched in place`() {
        assertNull(discResolution("psx", "Game.zip") { "content://tree/document/G" })
        assertNull(discResolution("segacd", "Game.7z") { "content://tree/document/G" })
    }

    @Test
    fun `a disc image in capitals is launched in place`() {
        assertEquals("psx", discResolution("psx", "GAME.CHD") { "content://tree/document/G" }?.system)
    }

    @Test
    fun `a cartridge launch does not ask for the document`() {
        assertNull(discResolution("md", "Sonic.md") { error("document asked") })
    }

    @Test
    fun `no disc is launched in place when its document is unknown`() {
        assertNull(discResolution("psx", "Game.chd") { null })
    }

    @Test
    fun `an unknown system is not launched in place`() {
        assertNull(discResolution("dreamcast", "Game.chd") { "content://tree/document/G" })
    }

    @Test
    fun `a nintendo 64 game in any byte order resolves to the mupen core`() {
        for (name in listOf("Game.z64", "Game.n64", "Game.v64", "GAME.Z64")) {
            val result = resolve(name, romBytes) as RomResolution.Prepared
            assertEquals(name, "n64", result.system)
            assertEquals(name, Core.MUPEN64PLUS_NEXT, result.core)
            assertEquals(name, "mupen64plus_next_gles3", result.core.id)
        }
    }

    @Test
    fun `a zipped nintendo 64 game is extracted for the mupen core`() {
        val result = resolve("pack.zip", zipOf("Game.z64" to romBytes)) as RomResolution.Prepared

        assertEquals("n64", result.system)
        assertEquals("Game.z64", result.file.name)
    }

    @Test
    fun `the nintendo 64 is a television of 320 by 240 with its thumbnails`() {
        assertEquals(ScreenKind.Television, screenOf("n64"))
        assertEquals(GameSize(320, 240), gameSizeOf("n64"))
        assertEquals("Nintendo_-_Nintendo_64", thumbnailsOf("n64"))
        assertNull(discResolution("n64", "Game.z64") { "content://tree/document/G" })
    }

    @Test
    fun `a psp image is placed by its extension on the ppsspp core`() {
        for (name in listOf("Game.iso", "Game.cso", "Game.pbp", "GAME.ISO")) {
            assertEquals(name, "psp", platformOf(name, emptyList())?.system)
            assertEquals(name, Core.PPSSPP, platformOf(name, emptyList())?.core)
        }
        assertEquals("ppsspp", Core.PPSSPP.id)
    }

    @Test
    fun `the psp is a handheld of 480 by 272 with its thumbnails`() {
        assertEquals(ScreenKind.Handheld, screenOf("psp"))
        assertEquals(GameSize(480, 272), gameSizeOf("psp"))
        assertEquals("Sony_-_PlayStation_Portable", thumbnailsOf("psp"))
    }

    @Test
    fun `a psp disc image is launched in place by its document`() {
        for (name in listOf("Game.iso", "Game.cso")) {
            val files = listOf(DiscFile(name, "content://tree/document/P"))
            assertEquals(
                name,
                RomResolution.Disc(files, Core.PPSSPP, "psp", listOf(name)),
                discResolution("psp", name) { "content://tree/document/P" },
            )
        }
    }

    @Test
    fun `a psp pbp is copied and launched by path, not in place`() {
        assertNull(discResolution("psp", "PFP Flappy.pbp") { "content://tree/document/P" })
        val result = resolve("PFP Flappy.pbp", romBytes) as RomResolution.Prepared

        assertEquals("PFP Flappy.pbp", result.file.name)
        assertEquals(Core.PPSSPP, result.core)
        assertEquals("psp", result.system)
    }

    @Test
    fun `a zipped psp image is extracted, not launched in place`() {
        assertNull(discResolution("psp", "Game.zip") { "content://tree/document/P" })
        val result = resolve("pack.zip", zipOf("Game.iso" to romBytes)) as RomResolution.Prepared

        assertEquals("psp", result.system)
        assertEquals(Core.PPSSPP, result.core)
        assertEquals("Game.iso", result.file.name)
    }

    @Test
    fun `a file of an unknown extension is still unsupported`() {
        assertEquals(RomResolution.Failure.Unsupported("Game.n65"), resolve("Game.n65", romBytes))
        assertEquals(RomResolution.Failure.Unsupported("pack.zip"), resolve("pack.zip", zipOf("Game.txt" to romBytes)))
    }

    @Test
    fun `a cue or m3u plays on the disc system of its folder and is not a game elsewhere`() {
        assertEquals("psx", platformOf("x.cue", listOf("Games", "PlayStation"))?.system)
        assertEquals("segacd", platformOf("x.M3U", listOf("Games", "Sega CD"))?.system)
        assertNull(platformOf("x.cue", listOf("ROMs", "Games")))
        assertNull(platformOf("x.cue", listOf("Genesis")))
    }

    @Test
    fun `a pbp is a PlayStation game in a PlayStation folder and a PSP game anywhere else`() {
        assertEquals("psx", platformOf("x.pbp", listOf("ROMs", "PS1"))?.system)
        assertEquals("psp", platformOf("x.pbp", listOf("ROMs", "Games"))?.system)
        assertEquals("psp", platformOf("x.pbp", listOf("ROMs", "PSP"))?.system)
        assertEquals("psp", platformOf("x.pbp", emptyList())?.system)
    }

    @Test
    fun `a picked pbp still plays as a PSP game and a pbp listed as PlayStation resolves`() {
        assertEquals(Core.PPSSPP, (resolve("x.pbp", romBytes) as RomResolution.Prepared).core)
        assertEquals(
            Core.PCSX_REARMED,
            (resolve("x.pbp", romBytes, listedSystem = "psx") as RomResolution.Prepared).core,
        )
    }

    @Test
    fun `sheets and pbp discs are read in place on the systems that read them`() {
        for (name in listOf("G.cue", "G.pbp", "G.m3u")) {
            assertEquals(name, "psx", discResolution("psx", name) { "content://d" }?.system)
        }
        for (name in listOf("G.cue", "G.m3u")) {
            assertEquals(name, "segacd", discResolution("segacd", name) { "content://d" }?.system)
        }
        assertNull(discResolution("segacd", "G.pbp") { "content://d" })
    }
}
