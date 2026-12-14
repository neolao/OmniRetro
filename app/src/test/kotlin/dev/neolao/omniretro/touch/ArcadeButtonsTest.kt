package dev.neolao.omniretro.touch

import org.junit.Assert.assertEquals
import org.junit.Test

private const val RETRO_B = 0
private const val RETRO_Y = 1
private const val RETRO_SELECT = 2
private const val RETRO_START = 3
private const val RETRO_A = 8
private const val RETRO_X = 9
private const val RETRO_L = 10
private const val RETRO_R = 11
private const val RETRO_L2 = 12
private const val RETRO_R2 = 13
private const val RETRO_L3 = 14

private val CONTENT = ContentSize(360f, 800f)
private val NO_INSETS = Insets(0f, 0f, 0f, 0f)
private val AREA = touchArea(CONTENT, NO_INSETS)

class ArcadeButtonsTest {
    @Test
    fun `face buttons the core did not declare are hidden`() {
        val hidden = faceButtonsToHide(setOf(RETRO_B, RETRO_A))

        assertEquals(setOf(TouchControl.Y, TouchControl.X, TouchControl.L, TouchControl.R), hidden)
    }

    @Test
    fun `nothing is hidden when the core declares all six`() {
        val all = setOf(RETRO_B, RETRO_A, RETRO_Y, RETRO_X, RETRO_L, RETRO_R)

        assertEquals(emptySet<TouchControl.Default>(), faceButtonsToHide(all))
    }

    @Test
    fun `nothing is hidden when the core declares nothing`() {
        assertEquals(emptySet<TouchControl.Default>(), faceButtonsToHide(emptySet()))
    }

    @Test
    fun `nothing is hidden when the core declares no face button`() {
        assertEquals(emptySet<TouchControl.Default>(), faceButtonsToHide(setOf(RETRO_START, RETRO_SELECT)))
    }

    @Test
    fun `ids outside the six face buttons do not keep a button shown`() {
        val hidden = faceButtonsToHide(setOf(RETRO_B, RETRO_L2, RETRO_R2, RETRO_L3, RETRO_START))

        assertEquals(setOf(TouchControl.A, TouchControl.Y, TouchControl.X, TouchControl.L, TouchControl.R), hidden)
    }

    @Test
    fun `hiding keeps the player's own hidden controls and the other controls where they were`() {
        val pad = padOf("arcade")!!
        val placement = splitScreen(CONTENT, NO_INSETS, TouchLayout.GBA, pad)
        val own = customLayoutOf(placement, AREA).hiding(TouchControl.Select)
        val hidden = faceButtonsToHide(setOf(RETRO_B, RETRO_A))

        val before = own.applyTo(placement, AREA)
        val after = own.hidingAll(hidden).applyTo(placement, AREA)

        assertEquals(before.controls.getValue(TouchControl.B), after.controls.getValue(TouchControl.B))
        assertEquals(before.controls.getValue(TouchControl.A), after.controls.getValue(TouchControl.A))
        assertEquals(before.controls.getValue(TouchControl.Dpad), after.controls.getValue(TouchControl.Dpad))
        assertEquals(setOf(TouchControl.Dpad, TouchControl.B, TouchControl.A, TouchControl.Start), after.controls.keys)
        assertEquals(setOf(TouchControl.Select) + hidden, own.hidingAll(hidden).hidden)
    }
}
