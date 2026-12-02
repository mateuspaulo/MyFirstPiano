package com.playfulnotes.myfirstpiano.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Safe tactile feedback controller that adapts to Android API levels
 * and quietly becomes a no-op on tablets/devices without vibrators.
 */
class HapticsController(context: Context) {

  private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    vm?.defaultVibrator
  } else {
    @Suppress("DEPRECATION")
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
  }

  val isSupported: Boolean
    get() = vibrator?.hasVibrator() == true

  @Volatile var enabled: Boolean = true

  fun whiteKeyTap() {
    if (!enabled || !isSupported) return
    vibrateSingle(durationMs = 14L, amplitude = 72)
  }

  fun blackKeyTap() {
    if (!enabled || !isSupported) return
    vibrateSingle(durationMs = 19L, amplitude = 115)
  }

  fun uiTick() {
    if (!enabled || !isSupported) return
    vibrateSingle(durationMs = 10L, amplitude = 55)
  }

  fun maracaShake() {
    if (!enabled || !isSupported) return
    vibrateSingle(durationMs = 22L, amplitude = 125)
  }

  fun celebrate() {
    if (!enabled || !isSupported) return
    val timings = longArrayOf(0L, 28L, 45L, 28L, 45L, 55L)
    val amplitudes = intArrayOf(0, 110, 0, 140, 0, 190)
    try {
      vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    } catch (_: Throwable) {
    }
  }

  private fun vibrateSingle(durationMs: Long, amplitude: Int) {
    try {
      vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
    } catch (_: Throwable) {
    }
  }
}
