package dev.neolao.omniretro.library

import org.junit.Assert.assertEquals
import org.junit.Test

class GameRecordsTest {
    private val a = GameKey("gba", 0xABCDEFL)
    private val b = GameKey("nes", 0xFFFFFFFFL)
    private val c = GameKey("gba", 1)

    @Test
    fun `key text is the system and eight lowercase hex digits`() {
        assertEquals("gba:00abcdef", a.text)
        assertEquals("nes:ffffffff", b.text)
    }

    @Test
    fun `a game key is its system and crc`() {
        assertEquals(GameKey("gba", 7), Game("t", "A", "p", "f", "gba", 7).key)
    }

    @Test
    fun `toggles a favorite on then off`() {
        val on = GameRecords().toggleFavorite(a)
        assertEquals(setOf(a), on.favorites)
        assertEquals(emptySet<GameKey>(), on.toggleFavorite(a).favorites)
    }

    @Test
    fun `a launch goes first and a repeated one moves to the front without duplicate`() {
        val records =
            GameRecords()
                .recordLaunch(a)
                .recordLaunch(b)
                .recordLaunch(c)
                .recordLaunch(a)
        assertEquals(listOf(a, c, b), records.history)
    }

    @Test
    fun `keeps the 50 latest launches by count`() {
        var records = GameRecords()
        for (n in 1L..51L) {
            records = records.recordLaunch(GameKey("gba", n))
        }
        assertEquals(50, records.history.size)
        assertEquals(GameKey("gba", 51), records.history.first())
        assertEquals(GameKey("gba", 2), records.history.last())
    }

    @Test
    fun `a relaunch at the bound keeps the others`() {
        var records = GameRecords()
        for (n in 1L..50L) {
            records = records.recordLaunch(GameKey("gba", n))
        }
        val again = records.recordLaunch(GameKey("gba", 1))
        assertEquals(50, again.history.size)
        assertEquals(GameKey("gba", 1), again.history.first())
        assertEquals(GameKey("gba", 2), again.history.last())
    }

    @Test
    fun `encodes one key per line`() {
        val stored = encodeRecords(GameRecords(linkedSetOf(a, b), listOf(c, a)))
        assertEquals("gba:00abcdef\nnes:ffffffff", stored.favorites)
        assertEquals("gba:00000001\ngba:00abcdef", stored.history)
    }

    @Test
    fun `decodes what it encoded`() {
        val records = GameRecords(linkedSetOf(a, b), listOf(c, a))
        assertEquals(records, decodeRecords(encodeRecords(records)) { error("skipped $it") })
    }

    @Test
    fun `decodes empty texts as empty records`() {
        assertEquals(GameRecords(), decodeRecords(StoredRecords("", "")) { error("skipped $it") })
    }

    @Test
    fun `keeps the valid lines and reports the garbled ones`() {
        val skipped = ArrayList<String>()
        val stored =
            StoredRecords(
                "gba:00abcdef\nnonsense\nnes:xyz\ngba:-0000001\n:00000001\nnes:ffffffff",
                "gba:00000001\ngba:1\ngba:00000001",
            )

        val records = decodeRecords(stored) { skipped += it }

        assertEquals(setOf(a, b), records.favorites)
        assertEquals(listOf(c), records.history)
        assertEquals(listOf("nonsense", "nes:xyz", "gba:-0000001", ":00000001", "gba:1"), skipped)
    }

    @Test
    fun `decodes a system holding a colon`() {
        assertEquals(setOf(GameKey("a:b", 1)), decodeRecords(StoredRecords("a:b:00000001", "")) { error(it) }.favorites)
    }

    @Test
    fun `trims a stored history longer than 50`() {
        val text = (1L..60L).joinToString("\n") { GameKey("gba", it).text }
        assertEquals(50, decodeRecords(StoredRecords("", text)) { error(it) }.history.size)
    }
}
