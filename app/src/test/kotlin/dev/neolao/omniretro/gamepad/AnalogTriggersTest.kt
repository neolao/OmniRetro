package dev.neolao.omniretro.gamepad

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalogTriggersTest {
    @Test
    fun `an axis pulled past the threshold then released gives one press and one release`() {
        val triggers = AnalogTriggers()
        assertEquals(emptyList<TriggerEdge>(), triggers.edges(1, 0.5f, 0f))
        assertEquals(listOf(TriggerEdge(104, true)), triggers.edges(1, 0.7f, 0f))
        assertEquals(emptyList<TriggerEdge>(), triggers.edges(1, 0.9f, 0f))
        assertEquals(listOf(TriggerEdge(104, false)), triggers.edges(1, 0.1f, 0f))
    }

    @Test
    fun `the right trigger is the R2 key`() {
        assertEquals(listOf(TriggerEdge(105, true)), AnalogTriggers().edges(1, 0f, 1f))
    }

    @Test
    fun `a pad that sent the trigger as a key gives no axis edge`() {
        val triggers = AnalogTriggers()
        triggers.keyDown(1, 104, 0)
        assertEquals(emptyList<TriggerEdge>(), triggers.edges(1, 1f, 0f))
        assertEquals(listOf(TriggerEdge(105, true)), triggers.edges(1, 1f, 1f))
    }

    @Test
    fun `a key that is no trigger does not silence the axes`() {
        val triggers = AnalogTriggers()
        triggers.keyDown(1, 96, 0)
        assertEquals(listOf(TriggerEdge(104, true)), triggers.edges(1, 1f, 0f))
    }

    @Test
    fun `a trigger held on one pad stays held while another pad reports zero`() {
        val triggers = AnalogTriggers()
        assertEquals(listOf(TriggerEdge(104, true)), triggers.edges(1, 1f, 0f))
        assertEquals(emptyList<TriggerEdge>(), triggers.edges(2, 0f, 0f))
        assertEquals(listOf(TriggerEdge(104, false)), triggers.edges(1, 0f, 0f))
    }

    @Test
    fun `a key sent by one pad does not silence the axis of another`() {
        val triggers = AnalogTriggers()
        triggers.keyDown(2, 104, 0)
        assertEquals(listOf(TriggerEdge(104, true)), triggers.edges(1, 1f, 0f))
        assertEquals(emptyList<TriggerEdge>(), triggers.edges(2, 1f, 0f))
    }
}
