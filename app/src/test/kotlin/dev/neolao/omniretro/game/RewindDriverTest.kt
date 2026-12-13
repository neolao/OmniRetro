package dev.neolao.omniretro.game

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private const val WAIT_MS = 5_000L
private const val FRAMES_PER_SNAPSHOT = 6

private class FakeRewindCore : RewindCore {
    override val frames = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override var frameSpeed = 1
    override var running = true
    val captures = AtomicInteger()
    val restores = AtomicInteger()
    val draws = AtomicInteger()

    // One answer per capture, the last one repeating.
    var captureAnswers: List<() -> ByteArray?> = listOf { byteArrayOf(1) }
    var restoreAnswer = true
    var restoreGate: CompletableDeferred<Unit>? = null

    override suspend fun serializeState(): ByteArray? {
        val index = captures.getAndIncrement()
        val answer = captureAnswers[minOf(index, captureAnswers.size - 1)]
        return answer()
    }

    override suspend fun unserializeState(bytes: ByteArray): Boolean {
        restores.incrementAndGet()
        // A restore already handed to the engine finishes even when the rewind is cancelled.
        withContext(NonCancellable) { restoreGate?.await() }
        return restoreAnswer
    }

    override suspend fun drawFrame(timeoutMillis: Long): Boolean {
        draws.incrementAndGet()
        return true
    }
}

class RewindDriverTest {
    private val scope =
        CoroutineScope(Dispatchers.Unconfined + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
    private val core = FakeRewindCore()
    private var gameRunning = true
    private var gameSpeed = 3

    private val sizes = mutableListOf<Int>()

    private fun driver() =
        RewindDriver(
            scope = scope,
            core = core,
            windowSeconds = 10,
            isRunning = { gameRunning },
            frameSpeed = { gameSpeed },
            onSnapshotSize = { sizes.add(it) },
        )

    @After
    fun tearDown() = scope.cancel()

    private fun until(condition: () -> Boolean) {
        val limit = System.currentTimeMillis() + WAIT_MS
        while (!condition() && System.currentTimeMillis() < limit) {
            Thread.sleep(5)
        }
        assertTrue("condition not reached in time", condition())
    }

    // Plays frames until [captures] captures were asked: a capture still busy swallows the frames meanwhile.
    private fun playUntilCaptures(captures: Int) {
        until {
            repeat(FRAMES_PER_SNAPSHOT) { core.frames.tryEmit(Unit) }
            core.captures.get() >= captures
        }
    }

    private fun startRewind(driver: RewindDriver) {
        until {
            driver.start()
            driver.rewinding
        }
    }

    @Test
    fun `a capture that gives no state does not stop the next ones`() {
        core.captureAnswers = listOf({ null }, { byteArrayOf(2) })
        driver()
        playUntilCaptures(1)
        playUntilCaptures(2)
        assertTrue(core.captures.get() >= 2)
    }

    @Test
    fun `a capture that throws does not stop the next ones`() {
        core.captureAnswers = listOf({ throw IllegalStateException("engine gone") }, { byteArrayOf(2) })
        driver()
        playUntilCaptures(1)
        playUntilCaptures(2)
        assertTrue(core.captures.get() >= 2)
    }

    @Test
    fun `a rewind step that restores a snapshot draws a frame`() {
        val driver = driver()
        playUntilCaptures(1)
        startRewind(driver)
        until { core.draws.get() >= 1 }
        assertTrue(core.restores.get() >= 1)
    }

    @Test
    fun `a rewind step that fails to restore draws no frame`() {
        core.restoreAnswer = false
        val driver = driver()
        playUntilCaptures(2)
        // Two snapshots give two steps: the first one is over when the second asks to restore.
        until {
            driver.start()
            core.restores.get() >= 2
        }
        assertEquals(0, core.draws.get())
    }

    @Test
    fun `rewinding pauses the engine at normal speed`() {
        val driver = driver()
        playUntilCaptures(1)
        core.frameSpeed = 3
        startRewind(driver)
        assertFalse(core.running)
        assertEquals(1, core.frameSpeed)
    }

    @Test
    fun `the end of a rewind lets the game play on at its own speed`() {
        val driver = driver()
        playUntilCaptures(1)
        startRewind(driver)
        runBlocking { driver.stopAndJoin() }
        assertFalse(driver.rewinding)
        assertTrue(core.running)
        assertEquals(3, core.frameSpeed)
    }

    @Test
    fun `the end of a rewind leaves the engine paused when the game is no longer running`() {
        val driver = driver()
        playUntilCaptures(1)
        startRewind(driver)
        gameRunning = false
        runBlocking { driver.stopAndJoin() }
        assertFalse(core.running)
    }

    @Test
    fun `start does nothing while the game is not running`() {
        val driver = driver()
        playUntilCaptures(1)
        gameRunning = false
        driver.start()
        assertFalse(driver.rewinding)
        assertTrue(core.running)
    }

    @Test
    fun `start does nothing before the first snapshot`() {
        val driver = driver()
        driver.start()
        assertFalse(driver.rewinding)
        assertTrue(core.running)
    }

    @Test
    fun `start while already rewinding changes nothing`() {
        val driver = driver()
        playUntilCaptures(1)
        startRewind(driver)
        core.frameSpeed = 5
        driver.start()
        assertEquals(5, core.frameSpeed)
        assertTrue(driver.rewinding)
    }

    @Test
    fun `the snapshot size is reported once with the first size`() {
        core.captureAnswers = listOf({ ByteArray(7) }, { ByteArray(9) })
        driver()
        playUntilCaptures(2)
        assertEquals(listOf(7), sizes)
    }

    @Test
    fun `stopAndJoin without a rewind leaves the engine alone`() {
        val driver = driver()
        playUntilCaptures(1)
        core.running = false
        core.frameSpeed = 4
        runBlocking { driver.stopAndJoin() }
        assertFalse(core.running)
        assertEquals(4, core.frameSpeed)
    }

    @Test
    fun `stopAndJoin waits for a restore in flight`() {
        val gate = CompletableDeferred<Unit>()
        core.restoreGate = gate
        val driver = driver()
        playUntilCaptures(1)
        startRewind(driver)
        until { core.restores.get() >= 1 }
        val stopped = AtomicBoolean(false)
        val waiter =
            Thread {
                runBlocking { driver.stopAndJoin() }
                stopped.set(true)
            }
        waiter.start()
        Thread.sleep(100)
        assertFalse(stopped.get())
        gate.complete(Unit)
        waiter.join(WAIT_MS)
        assertTrue(stopped.get())
    }
}
