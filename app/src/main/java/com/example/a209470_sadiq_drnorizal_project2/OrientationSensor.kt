package com.example.a209470_sadiq_drnorizal_project2

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.asin
import kotlin.math.atan2

// SENSOR #2 = ROTATION VECTOR (compass + tilt). Used by the Sun AR screen.
// The rotation vector sensor combines the accelerometer, magnetometer and gyroscope
// to tell us which way the phone is pointing.

/** Where the phone's BACK CAMERA points: [azimuth] 0° = north, 90° = east; [elevation] 0° = horizon, 90° = straight up. */
data class PhonePointing(val azimuth: Float, val elevation: Float)

class OrientationSensor(context: Context) : SensorEventListener {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val isAvailable: Boolean get() = sensor != null

    /** Called every time the phone moves (about 60 times a second). */
    var onChange: ((PhonePointing) -> Unit)? = null

    private val rotation = FloatArray(9)
    private var smoothAz = Float.NaN
    private var smoothEl = 0f

    fun start() {
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    /** Always stop, or the sensor keeps draining the battery. */
    fun stop() = manager.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        // R turns phone coordinates into world coordinates (x = east, y = north, z = up).
        SensorManager.getRotationMatrixFromVector(rotation, event.values)

        // The back camera looks along the phone's -Z axis. Turn that into world coordinates:
        val east = -rotation[2]
        val north = -rotation[5]
        val up = -rotation[8]

        val az = ((Math.toDegrees(atan2(east, north).toDouble()) + 360.0) % 360.0).toFloat()
        val el = Math.toDegrees(asin(up.coerceIn(-1f, 1f).toDouble())).toFloat()

        // Low-pass filter so the picture does not shake.
        if (smoothAz.isNaN()) {
            smoothAz = az
            smoothEl = el
        } else {
            smoothAz = (smoothAz + 0.15f * angleDiff(az, smoothAz) + 360f) % 360f
            smoothEl += 0.15f * (el - smoothEl)
        }
        onChange?.invoke(PhonePointing(smoothAz, smoothEl))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/** Shortest difference between two compass angles, from -180 to +180 (positive = a is to the right of b). */
fun angleDiff(a: Float, b: Float): Float = ((a - b + 540f) % 360f) - 180f
