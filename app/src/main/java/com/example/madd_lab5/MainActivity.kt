package com.example.madd_lab5   // change to your package

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.ImageView
import androidx.constraintlayout.widget.ConstraintLayout

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private lateinit var rootLayout: ConstraintLayout
    private lateinit var imageView: ImageView

    // for low-pass filter (isolate gravity) & smoothing
    private val gravity = FloatArray(3)
    private var centerComputed = false
    private var maxOffsetX = 0f
    private var maxOffsetY = 0f
    private var smoothX = 0f
    private var smoothY = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootLayout = findViewById(R.id.rootLayout)
        imageView = findViewById(R.id.imageView)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // compute max allowed translations after layout is ready
        rootLayout.post {
            val parentW = rootLayout.width
            val parentH = rootLayout.height
            val childW = imageView.width
            val childH = imageView.height

            // maximum half-distance from center to edge (so translation keeps image fully visible)
            maxOffsetX = (parentW - childW) / 2f
            maxOffsetY = (parentH - childH) / 2f
            centerComputed = true
        }
    }

    override fun onResume() {
        super.onResume()
        // register sensor listener (SENSOR_DELAY_GAME gives good responsiveness)
        accelerometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        // Low-pass filter to isolate gravity; adjust alpha for smoothing
        val alpha = 0.8f
        gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
        gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
        gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]

        // Map gravity to screen offset.
        // Using gravity (not raw linear acceleration) works better for tilt-based UI control.
        val gx = -gravity[0]   // invert X so tilting right moves the image right (flip if needed)
        val gy = gravity[1]

        if (!centerComputed) return

        // Map gravity range (-9.8..9.8 m/s^2) to pixel offsets limited by screen size
        val targetX = (gx / SensorManager.GRAVITY_EARTH) * maxOffsetX
        val targetY = (gy / SensorManager.GRAVITY_EARTH) * maxOffsetY

        // Smooth interpolation - adjusts "lag" feel (0.0 = no movement, 1.0 = immediate)
        val smoothingFactor = 0.18f
        smoothX += (targetX - smoothX) * smoothingFactor
        smoothY += (targetY - smoothY) * smoothingFactor

        // Apply translations directly (these are pixels offset from the original centered position)
        imageView.translationX = smoothX
        imageView.translationY = smoothY
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // not used for this lab
    }
}
