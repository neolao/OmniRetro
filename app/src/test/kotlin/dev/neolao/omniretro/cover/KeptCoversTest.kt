package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class KeptCoversTest {
    @get:Rule
    val temporary = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val gba = GameKey("gba", 0xABCDEF)
    private val atari = GameKey("atari2600", 0x1F)

    @After
    fun tearDown() = scope.cancel()

    private fun covers(dir: File) = KeptCovers(dir, scope)

    private fun loaded(covers: KeptCovers) =
        runBlocking { withTimeout(5000) { covers.byGame.first { it.isNotEmpty() } } }

    @Test
    fun `a set cover is listed under the file named after its game`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            assertTrue(covers.set(gba, byteArrayOf(1, 2, 3)))
            val file =
                covers.byGame.value
                    .getValue(gba)
                    .file
            assertEquals("gba-00abcdef.jpg", file.name)
            assertEquals(dir, file.parentFile)
            assertArrayEquals(byteArrayOf(1, 2, 3), file.readBytes())
        }

    @Test
    fun `setting a cover again replaces it and leaves one file`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            covers.set(gba, byteArrayOf(1))
            assertTrue(covers.set(gba, byteArrayOf(9, 9)))
            assertArrayEquals(
                byteArrayOf(9, 9),
                covers.byGame.value
                    .getValue(gba)
                    .file
                    .readBytes(),
            )
            assertEquals(listOf("gba-00abcdef.jpg"), dir.list()!!.toList())
        }

    @Test
    fun `a set cover is listed again by a new instance`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            covers(dir).set(atari, byteArrayOf(5))
            assertEquals(setOf(atari), loaded(covers(dir)).keys)
        }

    @Test
    fun `games differing by system or by one digit of the CRC keep their own covers`() =
        runBlocking {
            val covers = covers(File(temporary.root, "custom"))
            covers.set(gba, byteArrayOf(1))
            covers.set(GameKey("gbc", 0xABCDEF), byteArrayOf(2))
            covers.set(GameKey("gba", 0xABCDE0), byteArrayOf(3))
            assertEquals(3, covers.byGame.value.size)
            assertEquals(
                1,
                covers.byGame.value
                    .getValue(gba)
                    .file
                    .readBytes()
                    .single()
                    .toInt(),
            )
        }

    @Test
    fun `removing a cover deletes its file and its entry`() =
        runBlocking {
            val covers = covers(File(temporary.root, "custom"))
            covers.set(gba, byteArrayOf(1))
            covers.set(atari, byteArrayOf(2))
            val file =
                covers.byGame.value
                    .getValue(gba)
                    .file
            assertTrue(covers.remove(gba))
            assertFalse(file.exists())
            assertEquals(setOf(atari), covers.byGame.value.keys)
        }

    @Test
    fun `removing a game without a cover succeeds`() =
        runBlocking {
            assertTrue(covers(File(temporary.root, "custom")).remove(gba))
        }

    @Test
    fun `a cover that cannot be written keeps the previous one`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            covers.set(gba, byteArrayOf(1))
            val file =
                covers.byGame.value
                    .getValue(gba)
                    .file
            dir.setWritable(false)
            try {
                assumeTrue(!dir.canWrite())
                assertFalse(covers.set(gba, byteArrayOf(2)))
            } finally {
                dir.setWritable(true)
            }
            assertArrayEquals(byteArrayOf(1), file.readBytes())
            assertEquals(listOf("gba-00abcdef.jpg"), dir.list()!!.toList())
            assertEquals(setOf(gba), covers.byGame.value.keys)
        }

    @Test
    fun `a file where the folder should be makes the set fail`() =
        runBlocking {
            val covers = covers(temporary.newFile("custom"))
            assertFalse(covers.set(gba, byteArrayOf(1)))
            assertTrue(covers.byGame.value.isEmpty())
        }

    @Test
    fun `files not named after a game are ignored`() {
        val dir = temporary.newFolder("custom")
        File(dir, "gba-00abcdef.jpg").writeBytes(byteArrayOf(1))
        listOf(
            "gba-00abcdef.jpg.tmp",
            "gba-abcdef.jpg",
            "gba-00ABCDEF.jpg",
            "gba-00abcdeg.jpg",
            "-00abcdef.jpg",
            "gba-00abcdef.png",
            "gba_x-00abcdef.jpg",
            "gba-000abcdef.jpg",
        ).forEach { File(dir, it).writeBytes(byteArrayOf(2)) }
        assertEquals(setOf(gba), loaded(covers(dir)).keys)
    }

    @Test
    fun `an unusable system name is refused`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            assertFalse(covers.set(GameKey("../x", 1), byteArrayOf(1)))
            assertFalse(covers.set(GameKey("", 1), byteArrayOf(1)))
            assertFalse(covers.remove(GameKey("../x", 1)))
            assertTrue(covers.byGame.value.isEmpty())
            assertTrue(dir.list()?.isEmpty() ?: true)
        }

    @Test
    fun `setting a cover again publishes a change although the file has the same name`() =
        runBlocking {
            val covers = covers(File(temporary.root, "custom"))
            covers.set(gba, byteArrayOf(1))
            val first = covers.byGame.value
            covers.set(gba, byteArrayOf(2))
            assertNotEquals(first, covers.byGame.value)
            assertTrue(
                covers.byGame.value
                    .getValue(gba)
                    .changedAt > first.getValue(gba).changedAt,
            )
        }

    @Test
    fun `a cover that cannot be deleted stays listed`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            covers.set(gba, byteArrayOf(1))
            dir.setWritable(false)
            try {
                assumeTrue(!dir.canWrite())
                assertFalse(covers.remove(gba))
            } finally {
                dir.setWritable(true)
            }
            assertEquals(setOf(gba), covers.byGame.value.keys)
        }

    @Test
    fun `every console can have a cover, found again by a new instance`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            for (system in KNOWN_SYSTEMS) {
                assertTrue(system, covers.set(GameKey(system, 1), byteArrayOf(1)))
            }
            assertEquals(KNOWN_SYSTEMS.toSet(), loaded(covers(dir)).keys.map { it.system }.toSet())
        }

    @Test
    fun `clearing deletes every file of the folder and empties the list`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            covers.set(gba, byteArrayOf(1))
            covers.set(atari, byteArrayOf(2))
            File(dir, "leftover.tmp").writeBytes(byteArrayOf(3))
            File(dir, "notes.txt").writeBytes(byteArrayOf(4))
            assertTrue(covers.clear())
            assertTrue(covers.byGame.value.isEmpty())
            assertEquals(emptyList<String>(), dir.list().orEmpty().toList())
        }

    @Test
    fun `clearing an absent folder succeeds`() =
        runBlocking {
            assertTrue(covers(File(temporary.root, "none")).clear())
        }

    @Test
    fun `clearing returns false when a file cannot be deleted`() =
        runBlocking {
            val dir = File(temporary.root, "custom")
            val covers = covers(dir)
            covers.set(gba, byteArrayOf(1))
            val stuck = File(dir, "stuck")
            File(stuck, "inside").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(1))
            assertFalse(covers.clear())
            assertTrue(File(stuck, "inside").exists())
            assertFalse(File(dir, "gba-00abcdef.jpg").exists())
        }

    @Test
    fun `a cover on disk is known before the folder is listed`() =
        runBlocking {
            File(temporary.root, "gba-00abcdef.jpg").writeBytes(byteArrayOf(1))
            val stopped = KeptCovers(temporary.root, CoroutineScope(SupervisorJob().apply { cancel() }))
            assertTrue(stopped.has(gba))
            assertFalse(stopped.has(atari))
        }
}
