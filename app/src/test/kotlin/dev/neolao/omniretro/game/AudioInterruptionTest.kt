package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioInterruptionTest {
    @Test
    fun `a running game pauses when the focus is lost`() {
        assertTrue(pausesOnFocusChange(-1, GameState.Running))
    }

    @Test
    fun `a running game pauses when the focus is lost for a while`() {
        assertTrue(pausesOnFocusChange(-2, GameState.Running))
    }

    @Test
    fun `a running game keeps going when another sound only asks to lower the volume`() {
        assertFalse(pausesOnFocusChange(-3, GameState.Running))
    }

    @Test
    fun `a running game keeps going when the focus is gained`() {
        assertFalse(pausesOnFocusChange(1, GameState.Running))
    }

    @Test
    fun `a running game keeps going on an unknown focus change`() {
        assertFalse(pausesOnFocusChange(99, GameState.Running))
    }

    @Test
    fun `a paused game does not pause again when the focus is lost`() {
        assertFalse(pausesOnFocusChange(-1, GameState.Paused))
    }

    @Test
    fun `a loading game does not pause when the focus is lost`() {
        assertFalse(pausesOnFocusChange(-1, GameState.Loading))
    }

    @Test
    fun `a running game pauses when the headset is unplugged`() {
        assertTrue(pausesOnNoisy(GameState.Running))
    }

    @Test
    fun `a game on the error screen does not pause when the headset is unplugged`() {
        assertFalse(pausesOnNoisy(GameState.Error))
    }

    @Test
    fun `a paused game does not pause again when the headset is unplugged`() {
        assertFalse(pausesOnNoisy(GameState.Paused))
    }

    @Test
    fun `a running game pauses when the sound is refused`() {
        assertTrue(pausesOnFocusRequest(granted = false, state = GameState.Running))
    }

    @Test
    fun `a running game keeps going when the sound is granted`() {
        assertFalse(pausesOnFocusRequest(granted = true, state = GameState.Running))
    }

    @Test
    fun `a paused game does not pause again when the sound is refused`() {
        assertFalse(pausesOnFocusRequest(granted = false, state = GameState.Paused))
    }

    @Test
    fun `a game on the error screen does not pause when the sound is refused`() {
        assertFalse(pausesOnFocusRequest(granted = false, state = GameState.Error))
    }
}
