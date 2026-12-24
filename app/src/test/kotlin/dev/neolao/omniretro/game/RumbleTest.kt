package dev.neolao.omniretro.game

import dev.neolao.omniretro.rom.Core
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val NO_PAD: (Int) -> Int? = { null }

class RumbleTest {
    @Test
    fun `the pad of the port vibrates at half the strongest request`() {
        val state = RumbleState()
        state.record(0, 0f, 1f)

        val wanted = state.wanted(padOf = { if (it == 0) 12 else null }, touchOnPort0 = false)

        assertEquals(mapOf<RumbleTarget, Int>(RumbleTarget.Pad(12) to 128), wanted)
    }

    @Test
    fun `a weak-only request vibrates the pad at the scaled strength`() {
        val state = RumbleState()
        state.record(0, 0.4f, 0f)

        val wanted = state.wanted(padOf = { 12 }, touchOnPort0 = false)

        assertEquals(mapOf<RumbleTarget, Int>(RumbleTarget.Pad(12) to 51), wanted)
    }

    @Test
    fun `a tiny request still vibrates`() {
        val state = RumbleState()
        state.record(0, 0.001f, 0f)

        assertEquals(
            mapOf<RumbleTarget, Int>(RumbleTarget.Phone to 1),
            state.wanted(padOf = NO_PAD, touchOnPort0 = true),
        )
    }

    @Test
    fun `port 0 vibrates the phone with the touch controls`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)

        assertEquals(
            mapOf<RumbleTarget, Int>(RumbleTarget.Phone to 128),
            state.wanted(padOf = NO_PAD, touchOnPort0 = true),
        )
    }

    @Test
    fun `port 0 without a pad nor touch controls vibrates nothing`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)

        assertTrue(state.wanted(padOf = NO_PAD, touchOnPort0 = false).isEmpty())
    }

    @Test
    fun `port 1 without a pad vibrates nothing and never the phone`() {
        val state = RumbleState()
        state.record(1, 1f, 1f)

        assertTrue(state.wanted(padOf = NO_PAD, touchOnPort0 = true).isEmpty())
    }

    @Test
    fun `port 1 without a pad leaves port 0 vibrating`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)
        state.record(1, 1f, 1f)

        val wanted = state.wanted(padOf = { if (it == 0) 5 else null }, touchOnPort0 = false)

        assertEquals(mapOf<RumbleTarget, Int>(RumbleTarget.Pad(5) to 128), wanted)
    }

    @Test
    fun `a zero request stops the target`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)
        state.record(0, 0f, 0f)

        assertTrue(state.wanted(padOf = { 5 }, touchOnPort0 = false).isEmpty())
    }

    @Test
    fun `a request is kept for the next calls`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)
        state.wanted(padOf = { 5 }, touchOnPort0 = false)

        assertEquals(
            mapOf<RumbleTarget, Int>(RumbleTarget.Pad(5) to 128),
            state.wanted(padOf = { 5 }, touchOnPort0 = false),
        )
    }

    @Test
    fun `clearing forgets every request`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)
        state.record(1, 0.5f, 0f)

        state.clear()

        assertTrue(state.wanted(padOf = { it + 5 }, touchOnPort0 = false).isEmpty())
    }

    @Test
    fun `a rank change moves the vibration to the new device`() {
        val state = RumbleState()
        state.record(0, 1f, 1f)

        val before = state.wanted(padOf = { 5 }, touchOnPort0 = false)
        val after = state.wanted(padOf = { 7 }, touchOnPort0 = false)

        assertEquals(
            RumbleChanges(setOf(RumbleTarget.Pad(5)), mapOf(RumbleTarget.Pad(7) to 128)),
            rumbleChanges(before, after),
        )
    }

    @Test
    fun `a port out of range vibrates nothing`() {
        val state = RumbleState()
        state.record(7, 1f, 1f)
        state.record(-1, 1f, 1f)

        assertTrue(
            state
                .wanted(padOf = {
                    if (it ==
                        0
                    ) {
                        null
                    } else {
                        5
                    }
                }, touchOnPort0 = true)
                .isEmpty(),
        )
    }

    @Test
    fun `the cores that rumble collect when enabled`() {
        for (core in listOf(Core.GAMBATTE, Core.MGBA, Core.MUPEN64PLUS_NEXT, Core.PCSX_REARMED)) {
            assertTrue(core.id, collectsRumble(core, enabled = true))
        }
    }

    @Test
    fun `the other cores do not collect`() {
        for (core in listOf(Core.FCEUMM, Core.GENESIS_PLUS_GX, Core.MELONDS_DS, Core.PPSSPP)) {
            assertFalse(core.id, collectsRumble(core, enabled = true))
        }
    }

    @Test
    fun `a rumbling core does not collect when disabled`() {
        assertFalse(collectsRumble(Core.MGBA, enabled = false))
    }

    private val pad = RumbleTarget.Pad(1)

    @Test
    fun `an unchanged target is left alone`() {
        val changes = rumbleChanges(mapOf(pad to 100), mapOf(pad to 100))

        assertEquals(RumbleChanges(emptySet(), emptyMap()), changes)
    }

    @Test
    fun `a changed amplitude stops then starts the target`() {
        val changes = rumbleChanges(mapOf(pad to 100), mapOf(pad to 50))

        assertEquals(RumbleChanges(setOf(pad), mapOf(pad to 50)), changes)
    }

    @Test
    fun `a removed target is stopped`() {
        val changes = rumbleChanges(mapOf(pad to 100, RumbleTarget.Phone to 20), mapOf(pad to 100))

        assertEquals(RumbleChanges(setOf(RumbleTarget.Phone), emptyMap()), changes)
    }

    @Test
    fun `a new target is started`() {
        val changes = rumbleChanges(mapOf(pad to 100), mapOf(pad to 100, RumbleTarget.Phone to 20))

        assertEquals(RumbleChanges(emptySet(), mapOf(RumbleTarget.Phone to 20)), changes)
    }

    @Test
    fun `nothing wanted stops everything`() {
        val changes = rumbleChanges(mapOf(pad to 100, RumbleTarget.Phone to 20), emptyMap())

        assertEquals(RumbleChanges(setOf(pad, RumbleTarget.Phone), emptyMap()), changes)
    }
}
