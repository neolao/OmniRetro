package dev.neolao.omniretro.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastForwardTriggerTest {
    @Test
    fun fires_once_when_the_axis_rises_past_the_press_threshold() {
        val trigger = FastForwardTrigger()
        assertFalse(trigger.onAxis(0.5f))
        assertTrue(trigger.onAxis(0.6f))
    }

    @Test
    fun does_not_fire_again_while_the_axis_stays_high() {
        val trigger = FastForwardTrigger()
        trigger.onAxis(1f)
        assertFalse(trigger.onAxis(1f))
        assertFalse(trigger.onAxis(0.7f))
    }

    @Test
    fun fires_again_after_the_axis_fell_to_the_release_threshold() {
        val trigger = FastForwardTrigger()
        trigger.onAxis(1f)
        trigger.onAxis(0.3f)
        assertTrue(trigger.onAxis(0.9f))
    }

    @Test
    fun does_not_fire_again_when_the_axis_hovers_between_the_thresholds() {
        val trigger = FastForwardTrigger()
        trigger.onAxis(1f)
        trigger.onAxis(0.4f)
        assertFalse(trigger.onAxis(0.9f))
    }

    @Test
    fun toggles_once_when_a_pad_sends_the_key_then_the_axis() {
        val trigger = FastForwardTrigger()
        assertTrue(trigger.onKeyDown(0))
        assertFalse(trigger.onAxis(1f))
        assertFalse(trigger.onAxis(0f))
        assertFalse(trigger.onAxis(1f))
    }

    @Test
    fun ignores_a_repeated_key_press() {
        assertFalse(FastForwardTrigger().onKeyDown(1))
    }

    @Test
    fun reports_the_release_once_when_the_axis_falls_to_the_release_threshold() {
        val trigger = FastForwardTrigger()
        trigger.onAxis(1f)
        trigger.onAxis(0.5f)
        assertFalse(trigger.released)
        trigger.onAxis(0.3f)
        assertTrue(trigger.released)
        trigger.onAxis(0f)
        assertFalse(trigger.released)
    }

    @Test
    fun reports_no_release_for_a_pad_that_sends_the_key() {
        val trigger = FastForwardTrigger()
        trigger.onKeyDown(0)
        trigger.onAxis(1f)
        trigger.onAxis(0f)
        assertFalse(trigger.released)
    }
}
