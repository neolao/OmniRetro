package dev.neolao.omniretro.game

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log

private const val LOG_TAG = "TiltSensor"
private const val MATRIX_SIZE = 9

/**
 * The tilt of the phone from the game rotation vector sensor, which needs no permission. The neutral ([TiltReference])
 * is kept through [stop] and [start] so a pause does not move it.
 */
class TiltSensor(
    context: Context,
    private val screenTurn: () -> ScreenTurn,
) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private var listener: SensorEventListener? = null
    private val reference = TiltReference()

    /** Calls [onTilt] on every reading until [stop]; does nothing when already started. */
    fun start(onTilt: (Tilt) -> Unit) {
        if (listener != null) {
            return
        }
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        if (sensor == null) {
            Log.w(LOG_TAG, "No game rotation vector sensor")
            return
        }
        val next = readingListener(onTilt)
        try {
            if (manager.registerListener(next, sensor, SensorManager.SENSOR_DELAY_GAME)) {
                listener = next
            } else {
                Log.w(LOG_TAG, "The sensor refused the listener")
            }
        } catch (failure: RuntimeException) {
            Log.w(LOG_TAG, "Cannot listen to the sensor", failure)
        }
    }

    fun stop() {
        val current = listener
        if (current == null) {
            return
        }
        listener = null
        try {
            manager?.unregisterListener(current)
        } catch (failure: RuntimeException) {
            Log.w(LOG_TAG, "Cannot stop listening to the sensor", failure)
        }
    }

    /** The next reading becomes the neutral. */
    fun recalibrate() {
        reference.reset()
    }

    private fun readingListener(onTilt: (Tilt) -> Unit) =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val current = FloatArray(MATRIX_SIZE)
                try {
                    SensorManager.getRotationMatrixFromVector(current, event.values)
                } catch (failure: IllegalArgumentException) {
                    Log.w(LOG_TAG, "Unreadable rotation vector", failure)
                    return
                }
                onTilt(reference.tiltOf(current, screenTurn()))
            }

            override fun onAccuracyChanged(
                sensor: Sensor,
                accuracy: Int,
            ) = Unit
        }

    companion object {
        fun isAvailable(context: Context): Boolean {
            val manager = context.getSystemService(SensorManager::class.java)
            return manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null
        }
    }
}
