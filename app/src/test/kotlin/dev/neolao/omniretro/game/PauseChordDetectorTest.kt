package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SELECT = 109
private const val START = 108
private const val A = 96
private val CHORD = SELECT to START

class PauseChordDetectorTest {
    @Test
    fun `completes when the second key of the chord goes down`() {
        val tracker = PauseChordDetector()
        assertFalse(tracker.down(1, SELECT, false, CHORD))
        assertTrue(tracker.down(1, START, false, CHORD))
    }

    @Test
    fun `completes whichever key goes down first`() {
        val tracker = PauseChordDetector()
        assertFalse(tracker.down(1, START, false, CHORD))
        assertTrue(tracker.down(1, SELECT, false, CHORD))
    }

    @Test
    fun `does not combine keys of two devices`() {
        val tracker = PauseChordDetector()
        assertFalse(tracker.down(1, SELECT, false, CHORD))
        assertFalse(tracker.down(2, START, false, CHORD))
    }

    @Test
    fun `ignores a repeat of a key already held`() {
        val tracker = PauseChordDetector()
        tracker.down(1, SELECT, false, CHORD)
        assertFalse(tracker.down(1, SELECT, true, CHORD))
        assertFalse(tracker.down(1, A, true, CHORD))
    }

    @Test
    fun `a chord held after the game resumed does not fire again until a key is pressed afresh`() {
        val tracker = PauseChordDetector()
        tracker.down(1, SELECT, false, CHORD)
        assertTrue(tracker.down(1, START, false, CHORD))
        assertFalse(tracker.down(1, START, true, CHORD))
        assertFalse(tracker.down(1, A, false, CHORD))
        tracker.up(1, START)
        assertTrue(tracker.down(1, START, false, CHORD))
    }

    @Test
    fun `a released key no longer counts`() {
        val tracker = PauseChordDetector()
        tracker.down(1, SELECT, false, CHORD)
        tracker.up(1, SELECT)
        assertFalse(tracker.down(1, START, false, CHORD))
    }

    @Test
    fun `never completes without a chord`() {
        val tracker = PauseChordDetector()
        tracker.down(1, SELECT, false, null)
        assertFalse(tracker.down(1, START, false, null))
    }

    @Test
    fun `an unrelated key while the chord is held does not complete it`() {
        val tracker = PauseChordDetector()
        tracker.down(1, SELECT, false, CHORD)
        assertFalse(tracker.down(1, A, false, CHORD))
    }
}
