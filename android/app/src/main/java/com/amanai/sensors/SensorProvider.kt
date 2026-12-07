package com.amanai.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt
import java.util.Timer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.fixedRateTimer

class SensorProvider(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // target 200Hz to match SisFall dataset
    private val samplingIntervalMs = 5L 
    private val windowSize = 2048 // Store 10 seconds of data at 200Hz
    private val circularBuffer = FloatArray(windowSize)
    private var writeIndex = 0
    private var totalSamplesRead = 0L

    @Volatile
    private var currentFilteredMagnitude = -1f // Initialize with invalid value
    private val emaAlpha = 0.08f // Improved smoothing (was 0.2f)

    private val _currentMagnitude = MutableStateFlow(9.8f)
    val currentMagnitude = _currentMagnitude.asStateFlow()

    private var lastUpdateTime = 0L
    private var samplingTimer: Timer? = null

    fun startListening() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_FASTEST)
        }
        
        // Start a fixed-rate timer to sample the filtered value at exactly 200Hz
        samplingTimer = fixedRateTimer("sensor_sampler", daemon = true, initialDelay = 0L, period = samplingIntervalMs) {
            recordSample()
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
        samplingTimer?.cancel()
        samplingTimer = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            val magnitude = sqrt(x * x + y * y + z * z)
            
            // Apply EMA filter to reduce high-frequency noise
            if (currentFilteredMagnitude < 0) {
                currentFilteredMagnitude = magnitude
            } else {
                currentFilteredMagnitude = currentFilteredMagnitude + emaAlpha * (magnitude - currentFilteredMagnitude)
            }

            val now = System.currentTimeMillis()
            if (now - lastUpdateTime > 100) {
                _currentMagnitude.value = currentFilteredMagnitude
                lastUpdateTime = now
            }
        }
    }

    private fun recordSample() {
        synchronized(this) {
            circularBuffer[writeIndex] = currentFilteredMagnitude
            writeIndex = (writeIndex + 1) % windowSize
            totalSamplesRead++
        }
    }

    fun getLatestWindow(size: Int): FloatArray {
        val samplesAvailable = totalSamplesRead
        val actualSize = if (samplesAvailable > size) size else samplesAvailable.toInt()
        val result = FloatArray(size)
        
        if (actualSize == 0) return result

        synchronized(this) {
            var readIndex = (writeIndex - actualSize + windowSize) % windowSize
            for (i in (size - actualSize) until size) {
                result[i] = circularBuffer[readIndex]
                readIndex = (readIndex + 1) % windowSize
            }
        }
        return result
    }

    fun getBufferSize(): Int = kotlin.math.min(totalSamplesRead.toInt(), windowSize)

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
