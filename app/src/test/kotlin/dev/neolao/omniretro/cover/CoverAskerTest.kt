package dev.neolao.omniretro.cover

import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CoverAskerTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val clock = 1_000_000_000_000L
    private val memory by lazy { LookupMemory(File(folder.root, "lookups.tsv"), { clock }) }
    private val first = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("a", "pw"))
    private val second = ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("b", "pw"))
    private val key = GameKey("gba", 1)
    private val kept = mutableSetOf<GameKey>()
    private var looked = 0
    private var downloaded = 0
    private var image: ImageResult = ImageResult.Failed
    private var access: ScreenScraperAccess? = first
    private var answer: () -> ScreenScraperResult = { ScreenScraperResult.NoCover }

    private fun asker() =
        CoverAsker(
            isKept = { it in kept },
            lookup = { _, _, _ ->
                looked++
                yield()
                answer()
            },
            download = {
                downloaded++
                yield()
                image
            },
            store = { stored, _ -> kept.add(stored) },
            gate = RequestGate {},
            memory = memory,
        )

    private fun ask(asker: CoverAsker = asker()) = runBlocking { asker.ask(key) { access } }

    @Test
    fun `a game may be asked when nothing says otherwise`() {
        assertTrue(runBlocking { asker().mayAsk(key) })
    }

    @Test
    fun `a game of a system ScreenScraper does not know may not be asked`() {
        assertFalse(runBlocking { asker().mayAsk(GameKey("arcade", 1)) })
    }

    @Test
    fun `a game with a kept cover may not be asked`() {
        kept.add(key)
        assertFalse(runBlocking { asker().mayAsk(key) })
    }

    @Test
    fun `a game remembered with no cover or no answer may not be asked`() {
        memory.rememberNoCover(key)
        assertFalse(runBlocking { asker().mayAsk(key) })
        memory.rememberNoAnswer(GameKey("gba", 2))
        assertFalse(runBlocking { asker().mayAsk(GameKey("gba", 2)) })
    }

    @Test
    fun `no access at its turn means no request`() {
        access = null
        assertEquals(Asked.NoAccess, ask())
        assertEquals(0, looked)
    }

    @Test
    fun `a game kept before its turn is not asked`() {
        kept.add(key)
        assertEquals(Asked.NotStored, ask())
        assertEquals(0, looked)
    }

    @Test
    fun `a game remembered before its turn is not asked`() {
        memory.rememberNoAnswer(key)
        assertEquals(Asked.NotStored, ask())
        assertEquals(0, looked)
    }

    @Test
    fun `a login daily limited gets no request`() {
        memory.rememberDailyLimit("a")
        assertEquals(Asked.Problem(FetchProblem.DailyLimit), ask())
        assertEquals(0, looked)
    }

    @Test
    fun `a game asked twice at once is looked up once`() {
        answer = { ScreenScraperResult.Found("https://x/1.png") }
        image = ImageResult.Image(byteArrayOf(7))
        val asker = asker()
        val results =
            runBlocking {
                val both = List(2) { async { asker.ask(key) { access } } }
                both.awaitAll()
            }
        assertEquals(listOf(Asked.Stored, Asked.NotStored), results)
        assertEquals(1, looked)
        assertEquals(1, downloaded)
    }

    @Test
    fun `an access gone after the lookup means no download`() {
        answer = {
            access = null
            ScreenScraperResult.Found("https://x/1.png")
        }
        assertEquals(Asked.NoAccess, ask())
        assertEquals(0, downloaded)
    }

    @Test
    fun `a daily limit met while the access went away is still remembered`() {
        answer = {
            access = null
            ScreenScraperResult.DailyLimit
        }
        ask()
        assertTrue(memory.isDailyLimited("a"))
    }

    @Test
    fun `a problem met with an access replaced since is dropped`() {
        answer = {
            access = second
            ScreenScraperResult.TooFast
        }
        assertEquals(Asked.NotStored, ask())
    }

    @Test
    fun `a problem met with the same access is returned`() {
        answer = { ScreenScraperResult.TooFast }
        assertEquals(Asked.Problem(FetchProblem.TooFast), ask())
    }
}
