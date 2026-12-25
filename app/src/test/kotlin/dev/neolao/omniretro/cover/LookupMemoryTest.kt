package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LookupMemoryTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var clock = 5_000_000_000_000L
    private val game = GameKey("gba", 0xABCDEF01L)
    private val other = GameKey("nes", 2)

    private fun memory(file: File = File(folder.root, "memory.tsv")) = LookupMemory(file, { clock })

    @Test
    fun `nothing is remembered at first`() {
        val memory = memory()
        assertFalse(memory.hasNoCover(game))
        assertFalse(memory.isDailyLimited(""))
    }

    @Test
    fun `an unanswered game is remembered by a new instance on the same file`() {
        memory().rememberNoCover(game)
        val reloaded = memory()
        assertTrue(reloaded.hasNoCover(game))
        assertFalse(reloaded.hasNoCover(other))
    }

    @Test
    fun `an unanswered game is forgotten after 30 days to the millisecond`() {
        val memory = memory()
        memory.rememberNoCover(game)
        clock += 2_591_999_999L
        assertTrue(memory.hasNoCover(game))
        clock += 1
        assertFalse(memory.hasNoCover(game))
        assertFalse(memory().hasNoCover(game))
    }

    @Test
    fun `a game with no answer is remembered by a new instance and lasts 24 hours to the millisecond`() {
        memory().rememberNoAnswer(game)
        val reloaded = memory()
        assertTrue(reloaded.hasNoAnswer(game))
        assertFalse(reloaded.hasNoAnswer(other))
        assertFalse(reloaded.hasNoCover(game))
        clock += 86_399_999L
        assertTrue(reloaded.hasNoAnswer(game))
        clock += 1
        assertFalse(reloaded.hasNoAnswer(game))
        assertFalse(memory().hasNoAnswer(game))
    }

    @Test
    fun `a stop is remembered by a new instance and lasts 24 hours to the millisecond`() {
        memory().rememberDailyLimit("player")
        val reloaded = memory()
        assertTrue(reloaded.isDailyLimited("player"))
        clock += 86_399_999L
        assertTrue(reloaded.isDailyLimited("player"))
        clock += 1
        assertFalse(reloaded.isDailyLimited("player"))
    }

    @Test
    fun `a stop does not hold for another login`() {
        val memory = memory()
        memory.rememberDailyLimit("player")
        assertFalse(memory.isDailyLimited("someone"))
        assertFalse(memory.isDailyLimited(""))
        memory.rememberDailyLimit("")
        assertTrue(memory().isDailyLimited(""))
        assertFalse(memory().isDailyLimited("PLAYER"))
    }

    @Test
    fun `a login with a tab, a newline or non-ASCII characters is kept whole`() {
        val login = "a\tb\nc é\u20ac%41"
        memory().rememberDailyLimit(login)
        val reloaded = memory()
        assertTrue(reloaded.isDailyLimited(login))
        assertFalse(reloaded.isDailyLimited("a"))
        assertFalse(reloaded.isDailyLimited("a\tb"))
    }

    @Test
    fun `a date in the future counts as expired`() {
        val memory = memory()
        memory.rememberNoCover(game)
        memory.rememberDailyLimit("player")
        clock -= 1
        assertFalse(memory.hasNoCover(game))
        assertFalse(memory.isDailyLimited("player"))
        assertFalse(memory().hasNoCover(game))
    }

    @Test
    fun `garbled lines are ignored and valid ones kept`() {
        val file = File(folder.root, "memory.tsv")
        val now = clock
        file.writeText(
            "garbage\nno-cover\tnot a key\t$now\nno-cover\tgba:abcdef01\tnotanumber\n" +
                "no-cover\tgba:abcdef01\nX\tgba:00000002\t$now\n" +
                "daily-limit\t%zz\t$now\n\n" +
                "no-cover\tnes:00000002\t$now\ndaily-limit\tplayer\t$now\n",
        )
        val memory = memory(file)
        assertFalse(memory.hasNoCover(game))
        assertTrue(memory.hasNoCover(other))
        assertTrue(memory.isDailyLimited("player"))
        assertFalse(memory.isDailyLimited("%zz"))
    }

    @Test
    fun `a missing or binary file is an empty memory that still works`() {
        val binary = File(folder.root, "binary.tsv")
        binary.writeBytes(byteArrayOf(0, -1, -2, 9, 10, 0x55, 9))
        val memory = memory(binary)
        assertFalse(memory.hasNoCover(game))
        memory.rememberNoCover(game)
        assertTrue(memory(binary).hasNoCover(game))
    }

    @Test
    fun `a file that cannot be written keeps the memory in the process`() {
        val parent = folder.newFile("parent")
        val memory = memory(File(parent, "memory.tsv"))
        memory.rememberNoCover(game)
        memory.rememberDailyLimit("player")
        assertTrue(memory.hasNoCover(game))
        assertTrue(memory.isDailyLimited("player"))
    }
}
