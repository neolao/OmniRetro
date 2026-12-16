package dev.neolao.omniretro.bios

import dev.neolao.omniretro.rom.AssetsFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CoreAssetsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val assets = CoreRequirement.BundledAssets("a.zip", "PPSSPP", "v1", 100)

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { out ->
            for ((name, text) in entries) {
                out.putNextEntry(ZipEntry(name))
                out.write(text.toByteArray())
                out.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private val good = zip("PPSSPP/compat.ini" to "ini", "PPSSPP/flash0/font.pgf" to "font")

    private fun prepare(
        archive: ByteArray = good,
        version: String = "v1",
        space: Long = 1000,
        opened: MutableList<String> = mutableListOf(),
    ): AssetsFailure? {
        val system = temp.root.resolve("system")
        return prepareAssets(
            assets.copy(version = version),
            system,
            open = {
                opened.add("open")
                ByteArrayInputStream(archive)
            },
            usableSpace = { space },
        )
    }

    private val system get() = temp.root.resolve("system")

    @Test
    fun `first preparation writes the tree and the marker`() {
        assertNull(prepare())
        assertEquals("ini", system.resolve("PPSSPP/compat.ini").readText())
        assertEquals("font", system.resolve("PPSSPP/flash0/font.pgf").readText())
        assertEquals("v1", system.resolve("PPSSPP/.assets-version").readText())
        assertEquals(listOf("PPSSPP"), system.list()!!.toList())
    }

    @Test
    fun `second preparation does not extract again`() {
        val opened = mutableListOf<String>()
        prepare(opened = opened)
        assertNull(prepare(opened = opened))
        assertEquals(1, opened.size)
    }

    @Test
    fun `a folder without marker is redone`() {
        system.resolve("PPSSPP").mkdirs()
        system.resolve("PPSSPP/old.txt").writeText("old")
        assertNull(prepare())
        assertTrue(system.resolve("PPSSPP/compat.ini").exists())
        assertFalse(system.resolve("PPSSPP/old.txt").exists())
    }

    @Test
    fun `a leftover scratch folder is removed and the extraction redone`() {
        val scratch = system.resolve(".syncthing.PPSSPP.assets")
        scratch.resolve("PPSSPP").mkdirs()
        scratch.resolve("PPSSPP/half.txt").writeText("half")
        assertNull(prepare())
        assertFalse(scratch.exists())
        assertTrue(system.resolve("PPSSPP/compat.ini").exists())
    }

    @Test
    fun `a stale marker version is redone`() {
        prepare(version = "v0")
        val opened = mutableListOf<String>()
        assertNull(prepare(version = "v1", opened = opened))
        assertEquals(1, opened.size)
        assertEquals("v1", system.resolve("PPSSPP/.assets-version").readText())
    }

    @Test
    fun `an entry escaping the folder is rejected and nothing is left`() {
        val escapes = listOf("../x.txt", "PPSSPP/../../x.txt", "/abs/x.txt")
        for (name in escapes) {
            temp.root.resolve("system").deleteRecursively()
            val archive = zip("PPSSPP/compat.ini" to "ini", name to "evil")
            assertEquals(name, AssetsFailure.Rejected, prepare(archive))
            assertEquals(name, 0, system.list()!!.size)
            assertFalse(name, temp.root.resolve("x.txt").exists())
            assertFalse(name, system.resolve("x.txt").exists())
        }
    }

    @Test
    fun `not enough space writes nothing`() {
        assertEquals(AssetsFailure.NoSpace, prepare(space = 99))
        assertEquals(0, system.list()?.size ?: 0)
    }

    @Test
    fun `a read error gives Io and leaves no scratch`() {
        val broken =
            object : InputStream() {
                override fun read(): Int = throw IOException("disk")
            }
        val failure = prepareAssets(assets, system, open = { broken }, usableSpace = { 1000 })
        assertEquals(AssetsFailure.Io, failure)
        assertEquals(0, system.list()!!.size)
    }
}
