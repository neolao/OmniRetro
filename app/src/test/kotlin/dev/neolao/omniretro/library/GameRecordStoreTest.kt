package dev.neolao.omniretro.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch

class GameRecordStoreTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var stored = GameRecords()
    private var loadGate: CountDownLatch? = null
    private var loadFailure: RuntimeException? = null
    private var saveFailure: IOException? = null
    private val saved = CopyOnWriteArrayList<GameRecords>()
    private val errors = CopyOnWriteArrayList<Throwable>()
    private val a = GameKey("gba", 1)
    private val b = GameKey("gba", 2)

    @After
    fun tearDown() = scope.cancel()

    private fun store() =
        GameRecordStore(
            scope = scope,
            load = {
                loadGate?.await()
                loadFailure?.let { failure -> throw failure }
                stored
            },
            save = {
                saved += it
                saveFailure?.let { failure -> throw failure }
            },
            onError = { errors += it },
        )

    private fun GameRecordStore.await(predicate: (GameRecords) -> Boolean): GameRecords =
        runBlocking { withTimeout(5000) { records.first(predicate) } }

    private fun awaitSaves(count: Int) {
        runBlocking { withTimeout(5000) { while (saved.size < count) kotlinx.coroutines.yield() } }
    }

    @Test
    fun `starts with the stored records`() {
        stored = GameRecords(setOf(a), listOf(b))
        assertEquals(stored, store().await { it.favorites.isNotEmpty() })
    }

    @Test
    fun `toggles a favorite and saves the whole snapshot`() {
        val store = store()
        store.toggleFavorite(a)
        assertEquals(setOf(a), store.await { it.favorites.isNotEmpty() }.favorites)
        awaitSaves(1)
        assertEquals(listOf(GameRecords(setOf(a))), saved.toList())
    }

    @Test
    fun `a change made before the load ends is applied to the stored records`() {
        stored = GameRecords(setOf(b), emptyList())
        val gate = CountDownLatch(1)
        loadGate = gate
        val store = store()
        store.recordLaunch(a)
        gate.countDown()
        val records = store.await { it.favorites.isNotEmpty() && it.history.isNotEmpty() }
        assertEquals(GameRecords(setOf(b), listOf(a)), records)
    }

    @Test
    fun `records launches newest first`() {
        val store = store()
        store.recordLaunch(a)
        store.recordLaunch(b)
        store.recordLaunch(a)
        awaitSaves(3)
        assertEquals(listOf(a, b), store.records.value.history)
        assertEquals(listOf(a, b), saved.last().history)
    }

    @Test
    fun `applies and saves many launches in call order`() {
        val store = store()
        val keys = (1..40).map { GameKey("gba", it.toLong()) }
        keys.forEach { store.recordLaunch(it) }
        awaitSaves(40)
        assertEquals(keys.reversed(), store.records.value.history)
        assertEquals(keys.reversed(), saved.last().history)
    }

    @Test
    fun `keeps the change in memory and reports when the save fails`() {
        saveFailure = IOException("disk full")
        val store = store()
        store.toggleFavorite(a)
        awaitSaves(1)
        assertEquals(setOf(a), store.await { it.favorites.isNotEmpty() }.favorites)
        runBlocking { withTimeout(5000) { while (errors.isEmpty()) kotlinx.coroutines.yield() } }
        assertEquals("disk full", errors.single().message)
    }

    @Test
    fun `loads empty records and reports when the stored value is unreadable`() {
        loadFailure = IllegalStateException("bad")
        val store = store()
        store.toggleFavorite(a)
        awaitSaves(1)
        assertEquals(GameRecords(setOf(a)), saved.single())
        assertTrue(errors.single() is IllegalStateException)
    }
}
