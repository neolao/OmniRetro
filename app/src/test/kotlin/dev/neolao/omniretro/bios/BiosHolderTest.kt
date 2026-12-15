package dev.neolao.omniretro.bios

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class BiosHolderTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val entry = BiosEntry("gba", "test_bios.bin", 9, setOf(1), required = false)
    private val seen = CopyOnWriteArrayList<Map<BiosEntry, BiosStatus>>()
    private val errors = CopyOnWriteArrayList<Throwable>()
    private var statuses: BiosStatus = BiosStatus.Missing
    private var failed = emptySet<BiosEntry>()
    private var folder: BiosFolderState = BiosFolderState.None
    private var failure: RuntimeException? = null
    private var started = CountDownLatch(1)
    private var gate: CountDownLatch? = null

    @After
    fun tearDown() = scope.cancel()

    private fun bios() =
        Bios(
            scope,
            compute = { previous ->
                seen += previous
                started.countDown()
                gate?.await(5, TimeUnit.SECONDS)
                failure?.let { throw it }
                BiosSnapshot(BiosOutcome(mapOf(entry to statuses), failed), folder)
            },
            onError = { errors += it },
        )

    private fun Bios.awaitIdle(): BiosState =
        runBlocking { withTimeout(5000) { state.first { !it.refreshing && it.lines.isNotEmpty() } } }

    @Test
    fun `publishes a line per entry with its status, copy failure and the folder state`() {
        statuses = BiosStatus.Found(BiosSource.BiosFolder("n"))
        failed = setOf(entry)
        folder = BiosFolderState.Chosen("bios")
        val bios = bios()

        bios.requestRefresh()
        val state = bios.awaitIdle()

        assertEquals(listOf(BiosLine(entry, BiosStatus.Found(BiosSource.BiosFolder("n")), true)), state.lines)
        assertEquals(BiosFolderState.Chosen("bios"), state.folder)
    }

    @Test
    fun `shows refreshing during a refresh and hands the previous statuses to the next one`() {
        statuses = BiosStatus.WrongVersion
        val bios = bios()
        bios.requestRefresh()
        bios.awaitIdle()
        gate = CountDownLatch(1)
        started = CountDownLatch(1)

        bios.requestRefresh()
        started.await(5, TimeUnit.SECONDS)

        assertEquals(true, bios.state.value.refreshing)
        assertEquals(listOf(BiosLine(entry, BiosStatus.WrongVersion, false)), bios.state.value.lines)
        assertEquals(mapOf(entry to BiosStatus.WrongVersion), seen.last())
        gate!!.countDown()
    }

    @Test
    fun `requests made during a refresh make exactly one more`() {
        gate = CountDownLatch(1)
        val bios = bios()
        bios.requestRefresh()
        started.await(5, TimeUnit.SECONDS)

        bios.requestRefresh()
        bios.requestRefresh()
        gate!!.countDown()
        bios.awaitIdle()

        assertEquals(2, seen.size)
    }

    @Test
    fun `a failing refresh is reported and the holder refreshes again later`() {
        failure = IllegalStateException("boom")
        val bios = bios()
        bios.requestRefresh()
        runBlocking { withTimeout(5000) { bios.state.first { !it.refreshing && errors.isNotEmpty() } } }
        failure = null

        bios.requestRefresh()
        val state = bios.awaitIdle()

        assertEquals(1, errors.size)
        assertEquals(1, state.lines.size)
    }
}
