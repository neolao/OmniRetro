package dev.neolao.omniretro.game

import dev.neolao.omniretro.options.TILT_ANGLES
import dev.neolao.omniretro.options.TiltControl
import dev.neolao.omniretro.touch.TouchControl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val COS30 = 0.8660254f
private const val SIN30 = 0.5f
private const val COS40 = 0.76604444f
private const val SIN40 = 0.64278761f
private const val SIN45 = 0.70710678f
private const val TOLERANCE = 0.01f

private val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

// Right edge of the phone 30 degrees down, lying face up: the x axis dips, the z axis leans toward +x.
private val RIGHT_EDGE_DOWN = floatArrayOf(COS30, 0f, SIN30, 0f, 1f, 0f, -SIN30, 0f, COS30)

// Bottom edge 30 degrees down: the y axis (top edge) rises.
private val BOTTOM_EDGE_DOWN = floatArrayOf(1f, 0f, 0f, 0f, COS30, -SIN30, 0f, SIN30, COS30)

class TiltTest {
    @Test
    fun `the right edge down is a tilt to the right on a portrait screen`() {
        val tilt = relativeTilt(IDENTITY, RIGHT_EDGE_DOWN, ScreenTurn.R0)
        assertEquals(30f, tilt.x, TOLERANCE)
        assertEquals(0f, tilt.y, TOLERANCE)
    }

    @Test
    fun `the bottom edge down is a tilt down on a portrait screen`() {
        val tilt = relativeTilt(IDENTITY, BOTTOM_EDGE_DOWN, ScreenTurn.R0)
        assertEquals(0f, tilt.x, TOLERANCE)
        assertEquals(30f, tilt.y, TOLERANCE)
    }

    @Test
    fun `the right of the screen down is a tilt to the right whatever the screen turn`() {
        // Turn 90: the screen's right is the phone's bottom; 180: the phone's left; 270: the phone's top.
        val turn90 = floatArrayOf(1f, 0f, 0f, 0f, COS30, -SIN30, 0f, SIN30, COS30)
        val turn180 = floatArrayOf(COS30, 0f, -SIN30, 0f, 1f, 0f, SIN30, 0f, COS30)
        val turn270 = floatArrayOf(1f, 0f, 0f, 0f, COS30, SIN30, 0f, -SIN30, COS30)
        for ((turn, current) in listOf(
            ScreenTurn.R90 to turn90,
            ScreenTurn.R180 to turn180,
            ScreenTurn.R270 to turn270,
        )) {
            val tilt = relativeTilt(IDENTITY, current, turn)
            assertEquals("x at $turn", 30f, tilt.x, TOLERANCE)
            assertEquals("y at $turn", 0f, tilt.y, TOLERANCE)
        }
    }

    @Test
    fun `the bottom of the screen down is a tilt down whatever the screen turn`() {
        // Turn 90: the screen's bottom is the phone's left; 180: the phone's top; 270: the phone's right.
        val turn90 = floatArrayOf(COS30, 0f, -SIN30, 0f, 1f, 0f, SIN30, 0f, COS30)
        val turn180 = floatArrayOf(1f, 0f, 0f, 0f, COS30, SIN30, 0f, -SIN30, COS30)
        val turn270 = floatArrayOf(COS30, 0f, SIN30, 0f, 1f, 0f, -SIN30, 0f, COS30)
        for ((turn, current) in listOf(
            ScreenTurn.R90 to turn90,
            ScreenTurn.R180 to turn180,
            ScreenTurn.R270 to turn270,
        )) {
            val tilt = relativeTilt(IDENTITY, current, turn)
            assertEquals("x at $turn", 0f, tilt.x, TOLERANCE)
            assertEquals("y at $turn", 30f, tilt.y, TOLERANCE)
        }
    }

    @Test
    fun `the tilt is measured from a neutral that is not flat`() {
        // Phone held with its top edge 40 degrees up, then the right edge dipped 30 degrees about the phone's own y axis.
        val neutral = floatArrayOf(1f, 0f, 0f, 0f, COS40, -SIN40, 0f, SIN40, COS40)
        val current =
            floatArrayOf(
                0.78932f,
                0.613982f,
                0f,
                -0.356334f,
                0.4580941f,
                -0.8143561f,
                -0.5f,
                0.6427876f,
                0.5803655f,
            )
        val tilt = relativeTilt(neutral, current, ScreenTurn.R0)
        assertEquals(30f, tilt.x, TOLERANCE)
        assertEquals(0f, tilt.y, TOLERANCE)
    }

    @Test
    fun `turning the body with the phone held at 45 degrees is no tilt`() {
        val neutral = floatArrayOf(1f, 0f, 0f, 0f, SIN45, -SIN45, 0f, SIN45, SIN45)
        // The same hold after a quarter turn about the vertical: the world's x and y rows are exchanged.
        val turned = floatArrayOf(0f, SIN45, -SIN45, -1f, 0f, 0f, 0f, SIN45, SIN45)
        val tilt = relativeTilt(neutral, turned, ScreenTurn.R0)
        assertEquals(0f, tilt.x, TOLERANCE)
        assertEquals(0f, tilt.y, TOLERANCE)
    }

    @Test
    fun `no movement from the neutral is no tilt`() {
        val tilt = relativeTilt(RIGHT_EDGE_DOWN, RIGHT_EDGE_DOWN, ScreenTurn.R0)
        assertEquals(0f, tilt.x, TOLERANCE)
        assertEquals(0f, tilt.y, TOLERANCE)
    }

    @Test
    fun `a matrix that is not 3 by 3 is refused`() {
        assertThrows(IllegalArgumentException::class.java) { relativeTilt(IDENTITY, FloatArray(4), ScreenTurn.R0) }
    }

    @Test
    fun `the same physical tilt gives opposite horizontal signs at turns 90 and 270`() {
        val rightEdgeOfPhoneBottomDown = floatArrayOf(1f, 0f, 0f, 0f, COS30, SIN30, 0f, -SIN30, COS30)

        assertEquals(-30f, relativeTilt(IDENTITY, rightEdgeOfPhoneBottomDown, ScreenTurn.R90).x, TOLERANCE)
        assertEquals(30f, relativeTilt(IDENTITY, rightEdgeOfPhoneBottomDown, ScreenTurn.R270).x, TOLERANCE)
    }

    @Test
    fun `the neutral is the first reading and is kept while the screen does not turn`() {
        val reference = TiltReference()

        val first = reference.tiltOf(IDENTITY, ScreenTurn.R0)
        val second = reference.tiltOf(RIGHT_EDGE_DOWN, ScreenTurn.R0)

        assertEquals(0f, first.x, TOLERANCE)
        assertEquals(30f, second.x, TOLERANCE)
    }

    @Test
    fun `a screen turn takes the next reading as the new neutral`() {
        val reference = TiltReference()
        reference.tiltOf(IDENTITY, ScreenTurn.R0)

        val turned = reference.tiltOf(RIGHT_EDGE_DOWN, ScreenTurn.R90)

        assertEquals(0f, turned.x, TOLERANCE)
        assertEquals(0f, turned.y, TOLERANCE)
    }

    @Test
    fun `resetting takes the next reading as the neutral`() {
        val reference = TiltReference()
        reference.tiltOf(IDENTITY, ScreenTurn.R0)

        reference.reset()
        val after = reference.tiltOf(RIGHT_EDGE_DOWN, ScreenTurn.R0)

        assertEquals(0f, after.x, TOLERANCE)
    }

    @Test
    fun `the tilt drives only with no gamepad and a control chosen`() {
        assertTrue(tiltDrives(gamepadPresent = false, control = TiltControl.DPAD))
        assertFalse(tiltDrives(gamepadPresent = true, control = TiltControl.DPAD))
        assertFalse(tiltDrives(gamepadPresent = false, control = TiltControl.OFF))
    }

    @Test
    fun `moving with the control off after a D-pad push sends exactly one centre`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }
        output.move(TiltControl.DPAD, Tilt(15f, 0f), 20)

        output.move(TiltControl.OFF, Tilt(15f, 0f), 20)
        output.move(TiltControl.OFF, Tilt(15f, 0f), 20)

        assertEquals(listOf(Triple(Stick.Dpad, 1f, 0f), Triple(Stick.Dpad, 0f, 0f)), sent)
    }

    @Test
    fun `tilting back to neutral sends one centre and a second neutral move sends nothing`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }
        output.move(TiltControl.DPAD, Tilt(15f, 0f), 20)

        output.move(TiltControl.DPAD, Tilt(0f, 0f), 20)
        output.move(TiltControl.DPAD, Tilt(1f, 0f), 20)

        assertEquals(listOf(Triple(Stick.Dpad, 1f, 0f), Triple(Stick.Dpad, 0f, 0f)), sent)
    }

    @Test
    fun `the D-pad presses beyond half the full angle only`() {
        assertEquals(0, dpadDirection(9.9f, 20))
        assertEquals(1, dpadDirection(10.1f, 20))
        assertEquals(-1, dpadDirection(-10.1f, 20))
        assertEquals(0, dpadDirection(-9.9f, 20))
        assertEquals(1, dpadDirection(2.6f, 5))
        assertEquals(0, dpadDirection(2.4f, 5))
    }

    @Test
    fun `the stick follows the angle over the full angle`() {
        assertEquals(0.5f, stickValue(10f, 20), 0.0001f)
        assertEquals(-0.25f, stickValue(-5f, 20), 0.0001f)
    }

    @Test
    fun `the stick is at its limit beyond the full angle`() {
        assertEquals(1f, stickValue(25f, 20), 0f)
        assertEquals(-1f, stickValue(-60f, 20), 0f)
    }

    @Test
    fun `the stick stays centred within 1 point 5 degrees`() {
        assertEquals(0f, stickValue(1.4f, 20), 0f)
        assertEquals(0f, stickValue(-1.5f, 20), 0f)
        assertEquals(0.1f, stickValue(2f, 20), 0.0001f)
    }

    @Test
    fun `a Game Boy can tilt the D-pad only`() {
        assertEquals(listOf(TiltControl.OFF, TiltControl.DPAD), tiltControlsOf("gb"))
    }

    @Test
    fun `a PlayStation can tilt the D-pad or the left stick`() {
        assertEquals(listOf(TiltControl.OFF, TiltControl.DPAD, TiltControl.LEFT_STICK), tiltControlsOf("psx"))
    }

    @Test
    fun `Nintendo 64 and PSP can tilt the left stick`() {
        assertEquals(true, TiltControl.LEFT_STICK in tiltControlsOf("n64"))
        assertEquals(true, TiltControl.LEFT_STICK in tiltControlsOf("psp"))
    }

    @Test
    fun `a system without touch controls cannot tilt`() {
        assertEquals(listOf(TiltControl.OFF), tiltControlsOf("unknown-system"))
    }

    @Test
    fun `the full-press angles run from 5 to 45 degrees by 5`() {
        assertEquals(listOf(5, 10, 15, 20, 25, 30, 35, 40, 45), TILT_ANGLES)
    }

    @Test
    fun `tilt is active only while running on screen with no gamepad and a control chosen`() {
        assertTrue(tiltActive(running = true, onScreen = true, gamepadPresent = false, control = TiltControl.DPAD))
        assertFalse(tiltActive(running = false, onScreen = true, gamepadPresent = false, control = TiltControl.DPAD))
        assertFalse(tiltActive(running = true, onScreen = false, gamepadPresent = false, control = TiltControl.DPAD))
        assertFalse(tiltActive(running = true, onScreen = true, gamepadPresent = true, control = TiltControl.DPAD))
        assertFalse(tiltActive(running = true, onScreen = true, gamepadPresent = false, control = TiltControl.OFF))
    }

    @Test
    fun `the tilted touch control is the one tilt drives, none when off`() {
        assertEquals(TouchControl.Dpad, tiltedTouchControl(TiltControl.DPAD))
        assertEquals(TouchControl.LeftStick, tiltedTouchControl(TiltControl.LEFT_STICK))
        assertNull(tiltedTouchControl(TiltControl.OFF))
    }

    @Test
    fun `the output sends the D-pad hat by direction and only when it changes`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }

        output.move(TiltControl.DPAD, Tilt(15f, 0f), 20)
        output.move(TiltControl.DPAD, Tilt(18f, 2f), 20)
        output.move(TiltControl.DPAD, Tilt(-12f, 11f), 20)

        assertEquals(listOf(Triple(Stick.Dpad, 1f, 0f), Triple(Stick.Dpad, -1f, 1f)), sent)
    }

    @Test
    fun `the output sends the left stick in proportion and nothing before the first move off centre`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }

        output.move(TiltControl.LEFT_STICK, Tilt(0f, 0f), 20)
        output.move(TiltControl.LEFT_STICK, Tilt(10f, -20f), 20)

        assertEquals(listOf(Triple(Stick.Left, 0.5f, -1f)), sent)
    }

    @Test
    fun `centring lets go of the held direction once and not again`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }
        output.move(TiltControl.DPAD, Tilt(15f, 0f), 20)

        output.centre()
        output.centre()

        assertEquals(listOf(Triple(Stick.Dpad, 1f, 0f), Triple(Stick.Dpad, 0f, 0f)), sent)
    }

    @Test
    fun `switching the control centres the previous one first`() {
        val sent = mutableListOf<Triple<Stick, Float, Float>>()
        val output = TiltOutput { stick, x, y -> sent.add(Triple(stick, x, y)) }
        output.move(TiltControl.DPAD, Tilt(15f, 0f), 20)

        output.move(TiltControl.LEFT_STICK, Tilt(20f, 0f), 20)

        assertEquals(
            listOf(Triple(Stick.Dpad, 1f, 0f), Triple(Stick.Dpad, 0f, 0f), Triple(Stick.Left, 1f, 0f)),
            sent,
        )
    }

    @Test
    fun `maps each display rotation to its screen turn`() {
        assertEquals(ScreenTurn.R0, screenTurnOf(0))
        assertEquals(ScreenTurn.R90, screenTurnOf(1))
        assertEquals(ScreenTurn.R180, screenTurnOf(2))
        assertEquals(ScreenTurn.R270, screenTurnOf(3))
    }

    @Test
    fun `maps an unknown display rotation to the upright turn`() {
        assertEquals(ScreenTurn.R0, screenTurnOf(-1))
        assertEquals(ScreenTurn.R0, screenTurnOf(4))
    }
}
