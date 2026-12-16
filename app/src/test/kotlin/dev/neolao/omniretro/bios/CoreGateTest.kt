package dev.neolao.omniretro.bios

import dev.neolao.omniretro.rom.AssetsFailure
import dev.neolao.omniretro.rom.Core
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

class CoreGateTest {
    private val ppssppAssets =
        CORE_REQUIREMENTS
            .getValue(
                Core.PPSSPP,
            ).filterIsInstance<CoreRequirement.BundledAssets>()
            .single()

    @Test
    fun `a core with no requirement goes`() {
        assertEquals(CoreGate.Go, checkCore(Core.MGBA, gles3 = false) { error("no assets expected") })
    }

    @Test
    fun `mupen64plus goes with GLES 3 and asks for no assets`() {
        assertEquals(CoreGate.Go, checkCore(Core.MUPEN64PLUS_NEXT, gles3 = true) { error("no assets expected") })
    }

    @Test
    fun `both GLES 3 cores stop without GLES 3 before any extraction`() {
        for (core in listOf(Core.MUPEN64PLUS_NEXT, Core.PPSSPP)) {
            assertEquals(CoreGate.NeedsGles3, checkCore(core, gles3 = false) { error("no extraction expected") })
        }
    }

    @Test
    fun `ppsspp prepares its assets then goes`() {
        val asked = mutableListOf<CoreRequirement.BundledAssets>()
        val gate = checkCore(Core.PPSSPP, gles3 = true) { asked.add(it).let { null } }
        assertEquals(CoreGate.Go, gate)
        assertEquals(listOf(ppssppAssets), asked)
    }

    @Test
    fun `ppsspp stops with the failure of its assets`() {
        val gate = checkCore(Core.PPSSPP, gles3 = true) { AssetsFailure.NoSpace }
        assertEquals(CoreGate.AssetsFailed(AssetsFailure.NoSpace), gate)
    }

    @Test
    fun `ppsspp unpacked size matches the bundled archive`() {
        val archive = File("src/main/assets/${ppssppAssets.archive}")
        ZipFile(archive).use { zip ->
            val entries = zip.entries().toList()
            assertEquals(17_125_388L, entries.sumOf { it.size })
            assertTrue(entries.all { it.name.startsWith("${ppssppAssets.folder}/") })
        }
        assertEquals(17_125_388L, ppssppAssets.unpackedBytes)
    }

    @Test
    fun `ppsspp version is the SHA-256 prefix of the bundled archive`() {
        val bytes = File("src/main/assets/${ppssppAssets.archive}").readBytes()
        val hex = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        assertTrue(hex.startsWith(ppssppAssets.version))
    }
}
