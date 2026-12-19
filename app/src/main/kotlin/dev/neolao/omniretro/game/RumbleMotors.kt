package dev.neolao.omniretro.game

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

private const val LOG_TAG = "RumbleMotors"
private const val STEP_MILLIS = 1000L

private class ActiveVibration(
    val vibrator: Vibrator,
    val amplitude: Int,
)

class RumbleMotors(
    private val context: Context,
) {
    private val motors = mutableMapOf<RumbleTarget, ActiveVibration>()

    /** Makes exactly [wanted] vibrate; an empty map stops everything. */
    fun apply(wanted: Map<RumbleTarget, Int>) {
        val changes = rumbleChanges(motors.mapValues { it.value.amplitude }, wanted)
        for (target in changes.stop) {
            stop(target)
        }
        for ((target, amplitude) in changes.start) {
            start(target, amplitude)
        }
    }

    private fun start(
        target: RumbleTarget,
        amplitude: Int,
    ) {
        val vibrator = vibratorOf(target)
        if (vibrator == null || !vibrator.hasVibrator()) {
            return
        }
        try {
            vibrateUntilCancelled(vibrator, amplitude)
            motors[target] = ActiveVibration(vibrator, amplitude)
        } catch (failure: RuntimeException) {
            Log.w(LOG_TAG, "Cannot vibrate $target", failure)
        }
    }

    private fun stop(target: RumbleTarget) {
        val active = motors.remove(target)
        if (active == null) {
            return
        }
        try {
            active.vibrator.cancel()
        } catch (failure: RuntimeException) {
            Log.w(LOG_TAG, "Cannot stop the vibration of $target", failure)
        }
    }

    private fun vibratorOf(target: RumbleTarget): Vibrator? {
        if (target is RumbleTarget.Pad) {
            val device = context.getSystemService(InputManager::class.java).getInputDevice(target.deviceId)
            if (device == null) {
                return null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                return device.vibratorManager.defaultVibrator
            }
            @Suppress("DEPRECATION")
            return device.vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getSystemService(VibratorManager::class.java).defaultVibrator
        }
        @Suppress("DEPRECATION")
        return context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
}

/** Strength settable only with amplitude control on API 26+. */
private fun vibrateUntilCancelled(
    vibrator: Vibrator,
    amplitude: Int,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        @Suppress("DEPRECATION")
        vibrator.vibrate(longArrayOf(0, STEP_MILLIS), 0)
        return
    }
    val effect =
        if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(STEP_MILLIS), intArrayOf(amplitude), 0)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0, STEP_MILLIS), 0)
        }
    vibrator.vibrate(effect)
}
