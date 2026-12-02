package com.playfulnotes.myfirstpiano.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleShape {
  STAR,
  NOTE,
  BUBBLE,
  SPARKLE,
  HEART,
  CONFETTI
}

/**
 * Zero-GC object-pooled particle, ripple, and ambient firefly engine
 * engineered for rock-steady 60-120 FPS performance during fast multi-touch play.
 */
class ParticleEngine {
  private class Particle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var gravity = 180f
    var size = 12f
    var life = 0f
    var maxLife = 0.8f
    var color = Color.White
    var shape = ParticleShape.STAR
    var rotation = 0f
    var vr = 0f
  }

  private class Ripple {
    var active = false
    var x = 0f
    var y = 0f
    var radius = 10f
    var maxRadius = 150f
    var life = 0f
    var maxLife = 0.55f
    var color = Color.White
  }

  private val maxParticles = 180
  private val particles = Array(maxParticles) { Particle() }
  private var particleCursor = 0

  private val maxRipples = 24
  private val ripples = Array(maxRipples) { Ripple() }
  private var rippleCursor = 0

  private val starPath = Path()
  private val rng = Random(77)

  fun spawnKeyBurst(
    x: Float,
    y: Float,
    color: Color,
    theme: StageThemeId,
    instrument: InstrumentId
  ) {
    // 1) Spawn soft expanding shockwave ripple
    val ripple = ripples[rippleCursor]
    rippleCursor = (rippleCursor + 1) % maxRipples
    ripple.active = true
    ripple.x = x
    ripple.y = y
    ripple.radius = 12f
    ripple.maxRadius = if (theme == StageThemeId.LULLABY_NIGHT) 115f else 155f
    ripple.life = 0f
    ripple.maxLife = if (theme == StageThemeId.LULLABY_NIGHT) 0.72f else 0.52f
    ripple.color = color

    // 2) Spawn themed particles without allocating objects
    val count = if (theme == StageThemeId.LULLABY_NIGHT) 8 else 13
    for (i in 0 until count) {
      val p = particles[particleCursor]
      particleCursor = (particleCursor + 1) % maxParticles
      val angle = -PI * 0.15 - rng.nextDouble() * PI * 0.70
      val speed = if (theme == StageThemeId.LULLABY_NIGHT) {
        65f + rng.nextFloat() * 110f
      } else {
        130f + rng.nextFloat() * 240f
      }
      p.active = true
      p.x = x + (rng.nextFloat() - 0.5f) * 28f
      p.y = y
      p.vx = (cos(angle) * speed).toFloat()
      p.vy = (sin(angle) * speed).toFloat()
      p.gravity = when {
        instrument == InstrumentId.BUBBLE_POP || theme == StageThemeId.DEEP_OCEAN -> -95f
        theme == StageThemeId.LULLABY_NIGHT -> 45f
        else -> 210f
      }
      p.size = 10f + rng.nextFloat() * 14f
      p.life = 0f
      p.maxLife = 0.65f + rng.nextFloat() * 0.45f
      p.color = if (i % 3 == 0) Color.White else color
      p.rotation = rng.nextFloat() * 360f
      p.vr = (rng.nextFloat() - 0.5f) * 210f
      p.shape = chooseShape(i, theme, instrument)
    }
  }

  fun spawnCelebrationBurst(width: Float, height: Float) {
    val colors = arrayOf(
      Color(0xFFFF595E),
      Color(0xFFFFCA3A),
      Color(0xFF52C46E),
      Color(0xFF1982C4),
      Color(0xFF9C4FA3),
      Color(0xFFFF85B3)
    )
    for (i in 0 until 72) {
      val p = particles[particleCursor]
      particleCursor = (particleCursor + 1) % maxParticles
      p.active = true
      p.x = width * (0.15f + rng.nextFloat() * 0.70f)
      p.y = height * 0.48f
      val angle = -PI * rng.nextDouble()
      val speed = 220f + rng.nextFloat() * 360f
      p.vx = (cos(angle) * speed).toFloat()
      p.vy = (sin(angle) * speed).toFloat() - 120f
      p.gravity = 280f
      p.size = 12f + rng.nextFloat() * 14f
      p.life = 0f
      p.maxLife = 1.25f + rng.nextFloat() * 0.75f
      p.color = colors[i % colors.size]
      p.rotation = rng.nextFloat() * 360f
      p.vr = (rng.nextFloat() - 0.5f) * 320f
      p.shape = if (i % 2 == 0) ParticleShape.STAR else ParticleShape.CONFETTI
    }
  }

  private fun chooseShape(idx: Int, theme: StageThemeId, instrument: InstrumentId): ParticleShape {
    if (instrument == InstrumentId.BUBBLE_POP || theme == StageThemeId.DEEP_OCEAN) {
      return if (idx % 3 == 0) ParticleShape.SPARKLE else ParticleShape.BUBBLE
    }
    if (instrument == InstrumentId.CAT_PIANO && idx % 3 == 0) return ParticleShape.HEART
    return when (idx % 4) {
      0 -> ParticleShape.STAR
      1 -> ParticleShape.NOTE
      2 -> ParticleShape.SPARKLE
      else -> ParticleShape.STAR
    }
  }

  fun stepAndDraw(scope: DrawScope, dtSec: Float) {
    val clampedDt = dtSec.coerceIn(0.001f, 0.045f)

    // Draw expanding ripples
    for (i in 0 until maxRipples) {
      val r = ripples[i]
      if (!r.active) continue
      r.life += clampedDt
      if (r.life >= r.maxLife) {
        r.active = false
        continue
      }
      val t = r.life / r.maxLife
      val easeOut = 1f - (1f - t) * (1f - t)
      val curRadius = 14f + (r.maxRadius - 14f) * easeOut
      val alpha = (1f - t) * 0.65f
      scope.drawCircle(
        color = r.color.copy(alpha = alpha),
        radius = curRadius,
        center = Offset(r.x, r.y),
        style = Stroke(width = (8f * (1f - t)).coerceAtLeast(1.5f))
      )
      scope.drawCircle(
        color = Color.White.copy(alpha = alpha * 0.45f),
        radius = curRadius * 0.62f,
        center = Offset(r.x, r.y),
        style = Stroke(width = 2.5f)
      )
    }

    // Draw particles
    for (i in 0 until maxParticles) {
      val p = particles[i]
      if (!p.active) continue
      p.life += clampedDt
      if (p.life >= p.maxLife) {
        p.active = false
        continue
      }
      p.vy += p.gravity * clampedDt
      p.x += p.vx * clampedDt
      p.y += p.vy * clampedDt
      p.rotation += p.vr * clampedDt

      val t = p.life / p.maxLife
      val alpha = (1f - t * t).coerceIn(0f, 1f)
      val curSize = p.size * (1f - t * 0.35f)
      val center = Offset(p.x, p.y)

      when (p.shape) {
        ParticleShape.BUBBLE -> {
          scope.drawCircle(
            color = p.color.copy(alpha = alpha * 0.32f),
            radius = curSize,
            center = center
          )
          scope.drawCircle(
            color = Color.White.copy(alpha = alpha * 0.85f),
            radius = curSize,
            center = center,
            style = Stroke(width = 2.2f)
          )
          scope.drawCircle(
            color = Color.White.copy(alpha = alpha * 0.9f),
            radius = curSize * 0.22f,
            center = Offset(p.x - curSize * 0.35f, p.y - curSize * 0.35f)
          )
        }
        ParticleShape.SPARKLE -> {
          scope.drawCircle(
            color = p.color.copy(alpha = alpha * 0.35f),
            radius = curSize * 1.15f,
            center = center
          )
          scope.drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = curSize * 0.48f,
            center = center
          )
        }
        ParticleShape.CONFETTI -> {
          scope.rotate(p.rotation, pivot = center) {
            drawRect(
              color = p.color.copy(alpha = alpha),
              topLeft = Offset(p.x - curSize * 0.55f, p.y - curSize * 0.32f),
              size = Size(curSize * 1.1f, curSize * 0.64f)
            )
          }
        }
        ParticleShape.NOTE -> {
          scope.rotate(p.rotation * 0.25f, pivot = center) {
            val headCenter = Offset(p.x - curSize * 0.2f, p.y + curSize * 0.25f)
            drawCircle(
              color = p.color.copy(alpha = alpha),
              radius = curSize * 0.36f,
              center = headCenter
            )
            drawLine(
              color = p.color.copy(alpha = alpha),
              start = Offset(headCenter.x + curSize * 0.26f, headCenter.y),
              end = Offset(headCenter.x + curSize * 0.26f, headCenter.y - curSize * 1.15f),
              strokeWidth = (curSize * 0.16f).coerceAtLeast(2.2f)
            )
            drawLine(
              color = p.color.copy(alpha = alpha),
              start = Offset(headCenter.x + curSize * 0.26f, headCenter.y - curSize * 1.15f),
              end = Offset(headCenter.x + curSize * 0.78f, headCenter.y - curSize * 0.85f),
              strokeWidth = (curSize * 0.18f).coerceAtLeast(2.4f)
            )
          }
        }
        ParticleShape.HEART -> {
          val r = curSize * 0.42f
          scope.drawCircle(p.color.copy(alpha = alpha), r, Offset(p.x - r * 0.6f, p.y - r * 0.2f))
          scope.drawCircle(p.color.copy(alpha = alpha), r, Offset(p.x + r * 0.6f, p.y - r * 0.2f))
          scope.drawCircle(p.color.copy(alpha = alpha), r * 0.95f, Offset(p.x, p.y + r * 0.35f))
        }
        ParticleShape.STAR -> {
          buildStarPath(starPath, p.x, p.y, curSize * 0.9f, curSize * 0.42f)
          scope.rotate(p.rotation, pivot = center) {
            drawPath(starPath, color = p.color.copy(alpha = alpha))
          }
        }
      }
    }
  }

  private fun buildStarPath(path: Path, cx: Float, cy: Float, outerR: Float, innerR: Float) {
    path.reset()
    val points = 5
    for (i in 0 until points * 2) {
      val r = if (i % 2 == 0) outerR else innerR
      val angle = -PI / 2.0 + i * (PI / points)
      val px = cx + (cos(angle) * r).toFloat()
      val py = cy + (sin(angle) * r).toFloat()
      if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
  }
}
