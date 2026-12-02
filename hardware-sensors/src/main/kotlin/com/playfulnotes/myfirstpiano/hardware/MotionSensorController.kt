package com.playfulnotes.myfirstpiano.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MotionState(
  val tiltX: Float = 0f, // -1f..1f horizontal parallax/tilt
  val tiltY: Float = 0f  // -1f..1f vertical parallax/tilt
)

/**
 * Low-pass filtered gyroscope & accelerometer listener that supplies smooth parallax
 * and tilt modulation while guarding against shake spam via cooldown.
 */
class MotionSensorController(
  context: Context,
  private val onShakeDetected: () -> Unit = {}
) : SensorEventListener {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val gyroSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

  private val _motionState = MutableStateFlow(MotionState())
  val motionState: StateFlow<MotionState> = _motionState.asStateFlow()

  @Volatile var tiltEnabled: Boolean = true
  @Volatile var shakeEnabled: Boolean = true

  private var smoothX = 0f
  private var smoothY = 0f
  private var gyroBoostX = 0f
  private var gyroBoostY = 0f
  private var lastShakeTimestampMs = 0L

  val hasSensors: Boolean
    get() = accelSensor != null || gyroSensor != null

  fun start() {
    val sm = sensorManager ?: return
    accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    gyroSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
  }

  fun stop() {
    sensorManager?.unregisterListener(this)
    smoothX = 0f
    smoothY = 0f
    gyroBoostX = 0f
    gyroBoostY = 0f
    _motionState.value = MotionState()
  }

  override fun onSensorChanged(event: SensorEvent) {
    when (event.sensor.type) {
      Sensor.TYPE_ACCELEROMETER -> {
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        if (tiltEnabled) {
          // Gentle gravity-projected tilt with low-pass filter
          val targetX = (-ax / 7.5f).coerceIn(-1f, 1f)
          val targetY = ((ay - 3.5f) / 7.5f).coerceIn(-1f, 1f)
          val alpha = 0.12f
          smoothX += (targetX - smoothX) * alpha
          smoothY += (targetY - smoothY) * alpha
          _motionState.value = MotionState(
            tiltX = (smoothX + gyroBoostX * 0.15f).coerceIn(-1f, 1f),
            tiltY = (smoothY + gyroBoostY * 0.15f).coerceIn(-1f, 1f)
          )
        } else if (_motionState.value.tiltX != 0f || _motionState.value.tiltY != 0f) {
          _motionState.value = MotionState()
        }

        if (shakeEnabled) {
          val magnitudeG = sqrt((ax * ax + ay * ay + az * az).toDouble()) / SensorManager.GRAVITY_EARTH
          if (magnitudeG > 1.85) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTimestampMs > 550L) {
              lastShakeTimestampMs = now
              onShakeDetected()
            }
          }
        }
      }
      Sensor.TYPE_GYROSCOPE -> {
        if (!tiltEnabled) return
        val gx = event.values[1]
        val gy = event.values[0]
        if (abs(gx) > 0.04f || abs(gy) > 0.04f) {
          gyroBoostX = (gyroBoostX * 0.85f + gx * 0.25f).coerceIn(-1f, 1f)
          gyroBoostY = (gyroBoostY * 0.85f + gy * 0.25f).coerceIn(-1f, 1f)
        } else {
          gyroBoostX *= 0.85f
          gyroBoostY *= 0.85f
        }
      }
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
