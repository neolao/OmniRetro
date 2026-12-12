package dev.neolao.omniretro.game

import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.display.PixelSize
import dev.neolao.omniretro.rom.GameSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PausedRedrawTest {
    private val steps = mutableListOf<String>()
    private var restored: ByteArray? = null

    private fun redraw(
        snapshot: ByteArray? = byteArrayOf(4, 5),
        drawn: Boolean = true,
        restoreWorks: Boolean = true,
    ): PausedRedraw =
        runBlocking {
            redrawPaused(
                snapshot = {
                    steps += "snapshot"
                    snapshot
                },
                applyDisplay = { steps += "apply" },
                drawFrame = {
                    steps += "draw"
                    drawn
                },
                restore = {
                    steps += "restore"
                    restored = it
                    restoreWorks
                },
            )
        }

    @Test
    fun `takes the snapshot, applies, draws, then puts the snapshot back`() {
        assertEquals(PausedRedraw.Redrawn, redraw())
        assertEquals(listOf("snapshot", "apply", "draw", "restore"), steps)
        assertArrayEquals(byteArrayOf(4, 5), restored)
    }

    @Test
    fun `waits for the display to be applied before drawing`() {
        val order = mutableListOf<String>()
        runBlocking {
            redrawPaused(
                snapshot = { byteArrayOf(1) },
                applyDisplay = {
                    yield()
                    order += "applied"
                },
                drawFrame = {
                    order += "draw"
                    true
                },
                restore = { true },
            )
        }
        assertEquals(listOf("applied", "draw"), order)
    }

    @Test
    fun `applies the display but draws nothing when there is no snapshot`() {
        assertEquals(PausedRedraw.NotRedrawn, redraw(snapshot = null))
        assertEquals(listOf("snapshot", "apply"), steps)
    }

    @Test
    fun `puts the snapshot back when the frame does not come in time`() {
        assertEquals(PausedRedraw.NotRedrawn, redraw(drawn = false))
        assertEquals(listOf("snapshot", "apply", "draw", "restore"), steps)
        assertArrayEquals(byteArrayOf(4, 5), restored)
    }

    @Test
    fun `reports a restore that failed after the frame was drawn`() {
        assertEquals(PausedRedraw.RestoreFailed, redraw(restoreWorks = false))
    }

    @Test
    fun `reports not redrawn when the frame is missing and the restore failed`() {
        assertEquals(PausedRedraw.NotRedrawn, redraw(drawn = false, restoreWorks = false))
    }

    @Test
    fun `lets a cancellation through`() {
        try {
            runBlocking {
                redrawPaused(
                    snapshot = {
                        steps += "snapshot"
                        byteArrayOf(4, 5)
                    },
                    applyDisplay = { steps += "apply" },
                    drawFrame = { throw CancellationException("cancelled") },
                    restore = { true },
                )
            }
            fail("expected a CancellationException")
        } catch (expected: CancellationException) {
            assertEquals(listOf("snapshot", "apply"), steps)
        }
    }

    private enum class Event { Frame, Other }

    private fun awaitFrame(
        events: MutableSharedFlow<Event>,
        render: () -> Unit,
    ): Boolean =
        runBlocking {
            awaitNextFrame(events, isFrame = { it == Event.Frame }, render = render, timeoutMillis = 100)
        }

    private fun replayingFrame(): MutableSharedFlow<Event> =
        MutableSharedFlow<Event>(replay = 1).also { it.tryEmit(Event.Frame) }

    @Test
    fun `does not count the frame replayed to a new subscriber`() {
        assertFalse(awaitFrame(replayingFrame(), render = {}))
    }

    @Test
    fun `counts a frame that comes after the render`() {
        val events = replayingFrame()
        assertTrue(awaitFrame(events, render = { events.tryEmit(Event.Frame) }))
    }

    @Test
    fun `does not count an event that is not a frame`() {
        val events = replayingFrame()
        assertFalse(awaitFrame(events, render = { events.tryEmit(Event.Other) }))
    }

    @Test
    fun `layout wait returns true at once when the layout is already taken`() {
        var probes = 0

        val taken =
            runBlocking {
                awaitLayout(isTaken = { ++probes > 0 }, pollMillis = 5, timeoutMillis = 1_000)
            }

        assertTrue(taken)
        assertEquals(1, probes)
    }

    @Test
    fun `layout wait polls until the layout is taken`() {
        var probes = 0

        val taken =
            runBlocking {
                awaitLayout(isTaken = { ++probes == 4 }, pollMillis = 1, timeoutMillis = 1_000)
            }

        assertTrue(taken)
        assertEquals(4, probes)
    }

    @Test
    fun `layout wait returns false when the layout is never taken in time`() {
        val taken =
            runBlocking {
                awaitLayout(isTaken = { false }, pollMillis = 5, timeoutMillis = 50)
            }

        assertFalse(taken)
    }
}

class AppliedPictureTest {
    private val display = DisplaySettings.DEFAULT
    private val tall = GameSize(144, 224)
    private val wide = GameSize(224, 144)
    private val applied = AppliedPicture(display, wide, PixelSize(1080, 696))

    @Test
    fun `the layout is taken when the display, the game size and the surface match`() {
        assertTrue(applied.isTaken(display, wide, 1080, 696))
    }

    @Test
    fun `the layout is not taken while the game size is the old one`() {
        assertFalse(applied.isTaken(display, tall, 1080, 696))
    }

    @Test
    fun `the layout is not taken while the surface is not at the buffer size`() {
        assertFalse(applied.isTaken(display, wide, 1080, 1000))
    }
}
