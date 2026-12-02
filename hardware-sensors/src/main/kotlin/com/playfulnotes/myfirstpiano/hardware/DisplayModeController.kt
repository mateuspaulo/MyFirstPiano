package com.playfulnotes.myfirstpiano.hardware

import android.app.Activity
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Manages Edge-to-Edge and Immersive Sticky Fullscreen directly from the Play HUD.
 */
object DisplayModeController {
  fun applyFullscreen(activity: Activity?, enabled: Boolean) {
    val window: Window = activity?.window ?: return
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (enabled) {
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }
}
