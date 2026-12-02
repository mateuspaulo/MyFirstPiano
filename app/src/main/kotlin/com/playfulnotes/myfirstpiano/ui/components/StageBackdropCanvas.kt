package com.playfulnotes.myfirstpiano.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.hardware.MotionState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class StagePalette(
  val skyTop: Color,
  val skyBottom: Color,
  val hillBack: Color,
  val hillFront: Color,
  val accentGlow: Color,
  val celestialColor: Color,
  val isNightLike: Boolean
)

fun paletteForTheme(theme: StageThemeId): StagePalette = when (theme) {
  StageThemeId.ENCHANTED_FOREST -> StagePalette(
    skyTop = Color(0xFF42A5F5),
    skyBottom = Color(0xFFA8F0C6),
    hillBack = Color(0xFF56C596),
    hillFront = Color(0xFF329D77),
    accentGlow = Color(0xFFFFE57F),
    celestialColor = Color(0xFFFFD54F),
    isNightLike = false
  )
  StageThemeId.LULLABY_NIGHT -> StagePalette(
    skyTop = Color(0xFF141840),
    skyBottom = Color(0xFF3A2F7A),
    hillBack = Color(0xFF28245B),
    hillFront = Color(0xFF1B1945),
    accentGlow = Color(0xFFFFEAA7),
    celestialColor = Color(0xFFFFF3B0),
    isNightLike = true
  )
  StageThemeId.DEEP_OCEAN -> StagePalette(
    skyTop = Color(0xFF0077B6),
    skyBottom = Color(0xFF48CAE4),
    hillBack = Color(0xFF023E8A),
    hillFront = Color(0xFF03045E),
    accentGlow = Color(0xFF90E0EF),
    celestialColor = Color(0xFFCAF0F8),
    isNightLike = false
  )
  StageThemeId.COSMIC_GALAXY -> StagePalette(
    skyTop = Color(0xFF1B0A38),
    skyBottom = Color(0xFF67298A),
    hillBack = Color(0xFF3A1366),
    hillFront = Color(0xFF240B47),
    accentGlow = Color(0xFFFF80AB),
    celestialColor = Color(0xFFFFD180),
    isNightLike = true
  )
  StageThemeId.CANDY_CLOUD -> StagePalette(
    skyTop = Color(0xFFFF9A9E),
    skyBottom = Color(0xFFFAD0C4),
    hillBack = Color(0xFFFFC2E2),
    hillFront = Color(0xFFF48FB1),
    accentGlow = Color(0xFFFFFFFF),
    celestialColor = Color(0xFFFFF59D),
    isNightLike = false
  )
}

/**
 * Multi-layered interactive parallax stage with gyro depth and a tappable Sun/Moon Easter Egg.
 */
@Composable
fun StageBackdropCanvas(
  theme: StageThemeId,
  motionState: MotionState,
  energyBoost: Float,
  modifier: Modifier = Modifier,
  onCelestialTap: (() -> Unit)? = null
) {
  val palette = remember(theme) { paletteForTheme(theme) }
  var timeSec by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { now ->
        if (lastNanos != 0L) {
          val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
          timeSec += dt
        }
        lastNanos = now
      }
    }
  }

  val hillPath = remember { Path() }

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val px = motionState.tiltX * w * 0.035f
      val py = motionState.tiltY * h * 0.03f

      drawRect(
        brush = Brush.verticalGradient(listOf(palette.skyTop, palette.skyBottom))
      )

      // Twinkling stars or floating ambient glow orbs
      val orbCount = if (palette.isNightLike) 24 else 14
      for (i in 0 until orbCount) {
        val seedX = ((i * 73 + 19) % 100) / 100f
        val seedY = ((i * 41 + 11) % 68) / 100f
        val drift = sin(timeSec * (0.7f + (i % 4) * 0.25f) + i) * 10f
        val twinkle = 0.35f + 0.5f * ((sin(timeSec * 2.2f + i * 1.7f) + 1f) * 0.5f)
        val cx = w * seedX + px * (0.35f + (i % 3) * 0.2f) + drift * 0.4f
        val cy = h * seedY + py * 0.35f + drift * 0.25f
        val r = if (palette.isNightLike) (2.5f + (i % 4) * 1.6f) else (5f + (i % 3) * 4f)
        drawCircle(
          color = palette.accentGlow.copy(alpha = (twinkle + energyBoost * 0.35f).coerceAtMost(0.95f)),
          radius = r * (1f + energyBoost * 0.45f),
          center = Offset(cx, cy)
        )
      }

      // Soft clouds in daytime/candy themes
      if (!palette.isNightLike && theme != StageThemeId.DEEP_OCEAN) {
        drawFluffyCloud(
          center = Offset(w * 0.22f + px * 0.6f + sin(timeSec * 0.2f) * 14f, h * 0.22f + py * 0.4f),
          scale = w * 0.07f
        )
        drawFluffyCloud(
          center = Offset(w * 0.72f + px * 0.5f + cos(timeSec * 0.18f) * 12f, h * 0.16f + py * 0.4f),
          scale = w * 0.055f
        )
      }

      // Celestial Sun or Moon (upper-right corner)
      val celX = w * 0.87f + px * 0.55f
      val celY = h * 0.18f + py * 0.55f
      val celR = (minOf(w, h) * 0.085f).coerceIn(24f, 54f)
      drawCircle(
        color = palette.celestialColor.copy(alpha = 0.22f + energyBoost * 0.25f),
        radius = celR * (1.55f + energyBoost * 0.25f),
        center = Offset(celX, celY)
      )
      drawCircle(
        color = palette.celestialColor,
        radius = celR,
        center = Offset(celX, celY)
      )
      if (palette.isNightLike) {
        // Crescent cutout shadow
        drawCircle(
          color = palette.skyTop,
          radius = celR * 0.82f,
          center = Offset(celX + celR * 0.38f, celY - celR * 0.22f)
        )
      }

      // Back rolling hill / coral wave
      drawRollingHill(
        path = hillPath,
        width = w,
        height = h,
        baseY = h * 0.68f + py * 0.65f,
        amplitude = h * 0.065f,
        phase = px * 0.008f,
        color = palette.hillBack
      )

      // Front rolling hill / reef
      drawRollingHill(
        path = hillPath,
        width = w,
        height = h,
        baseY = h * 0.80f + py * 0.95f,
        amplitude = h * 0.055f,
        phase = 1.9f + px * 0.012f,
        color = palette.hillFront
      )
    }

    // Invisible tap target over Sun/Moon for Easter Egg toggle
    if (onCelestialTap != null) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset { IntOffset(-16, 12) }
          .size(84.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onCelestialTap
          )
      )
    }
  }
}

private fun DrawScope.drawFluffyCloud(center: Offset, scale: Float) {
  val c = Color.White.copy(alpha = 0.55f)
  drawCircle(c, radius = scale * 0.72f, center = Offset(center.x - scale * 0.65f, center.y + scale * 0.12f))
  drawCircle(c, radius = scale * 0.95f, center = center)
  drawCircle(c, radius = scale * 0.68f, center = Offset(center.x + scale * 0.72f, center.y + scale * 0.14f))
}

private fun DrawScope.drawRollingHill(
  path: Path,
  width: Float,
  height: Float,
  baseY: Float,
  amplitude: Float,
  phase: Float,
  color: Color
) {
  path.reset()
  path.moveTo(-20f, height + 20f)
  path.lineTo(-20f, baseY)
  val steps = 18
  for (i in 0..steps) {
    val t = i / steps.toFloat()
    val x = t * (width + 40f) - 20f
    val y = baseY + sin(t * PI * 2.0 + phase).toFloat() * amplitude
    path.lineTo(x, y)
  }
  path.lineTo(width + 20f, height + 20f)
  path.close()
  drawPath(path, color = color)
}
