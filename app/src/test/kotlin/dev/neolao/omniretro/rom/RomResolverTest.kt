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
        dir: File = tmp.newFolder("rom"),
    ): RomResolution = resolveRom(name, ByteArrayInputStream(bytes), dir)

    @Test
    fun `a gba game is on a handheld screen and an unknown system has none`() {
        assertEquals(ScreenKind.Handheld, screenOf("gba"))
        assertNull(screenOf("psx"))
    }

    @Test
    fun `a gba game is 240 by 160 and an unknown system has no size`() {
        assertEquals(GameSize(240, 160), gameSizeOf("gba"))
        assertEquals(1.5f, GameSize(240, 160).aspect, 0.0001f)
        assertNull(gameSizeOf("psx"))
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
        val result = resolve("mario.n64", romBytes)

        assertEquals(RomResolution.Failure.Unsupported("mario.n64"), result)
    }

    @Test
    fun `refuses a zip without gba entry naming the zip`() {
        val result = resolve("pack.zip", zipOf("mario.n64" to romBytes))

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

        val result = prepareRom("game.gba", { ByteArrayInputStream(romBytes) }, dir, {})

        val prepared = result as RomResolution.Prepared
        assertArrayEquals(romBytes, prepared.file.readBytes())
    }

    @Test
    fun `reports unreadable when the provider gives no stream`() {
        val result = prepareRom("game.gba", { null }, tmp.newFolder("rom"), {})

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
    }

    @Test
    fun `reports unreadable and the cause when opening throws IOException`() {
        val errors = mutableListOf<Exception>()
        val failure = FileNotFoundException("offline")

        val result = prepareRom("game.gba", { throw failure }, tmp.newFolder("rom"), { errors.add(it) })

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
        assertEquals(listOf<Exception>(failure), errors)
    }

    @Test
    fun `reports unreadable when opening throws SecurityException`() {
        val result = prepareRom("game.gba", { throw SecurityException("revoked") }, tmp.newFolder("rom"), {})

        assertEquals(RomResolution.Failure.Unreadable("game.gba"), result)
    }

    @Test
    fun `reports unreadable when opening throws IllegalArgumentException`() {
        val result = prepareRom("game.gba", { throw IllegalArgumentException("bad uri") }, tmp.newFolder("rom"), {})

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
        val platform = platformOf(fileName)!!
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
    fun `an uppercase extension is recognized`() {
        assertEquals("snes", platformOf("GAME.SFC")!!.system)
    }

    @Test
    fun `core library names are the ones vendored`() {
        assertEquals("libfceumm_libretro_android.so", Core.FCEUMM.libraryFileName)
        assertEquals("libsnes9x_libretro_android.so", Core.SNES9X.libraryFileName)
        assertEquals("libgambatte_libretro_android.so", Core.GAMBATTE.libraryFileName)
        assertEquals("fceumm", Core.FCEUMM.id)
        assertEquals("snes9x", Core.SNES9X.id)
        assertEquals("gambatte", Core.GAMBATTE.id)
    }

    @Test
    fun `known systems list each playable system once with gba first`() {
        assertEquals(listOf("gba", "nes", "snes", "gb", "gbc"), KNOWN_SYSTEMS)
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
}
