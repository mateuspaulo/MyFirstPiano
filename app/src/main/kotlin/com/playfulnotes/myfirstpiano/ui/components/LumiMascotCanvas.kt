package com.playfulnotes.myfirstpiano.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playfulnotes.myfirstpiano.core.gamification.MascotAccessoryId
import com.playfulnotes.myfirstpiano.core.gamification.MascotMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Handcrafted animated musical firefly-fox companion "Lumi" with blinking eyes,
 * bouncy dance reaction to notes, and equippable accessories.
 */
@Composable
fun LumiMascotCanvas(
  mood: MascotMood,
  accessory: MascotAccessoryId,
  accentColor: Color,
  sizeDp: Dp = 96.dp,
  onTap: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var timeSec by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { now ->
        if (lastNanos != 0L) {
          timeSec += ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        }
        lastNanos = now
      }
    }
  }

  val bounceTarget = when (mood) {
    MascotMood.CHEERING, MascotMood.GIGGLING -> -14f
    MascotMood.DANCING, MascotMood.HAPPY -> -7f
    else -> 0f
  }
  val bounceY by animateFloatAsState(
    targetValue = bounceTarget,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "lumiBounce"
  )

  val earPath = remember { Path() }
  val starPath = remember { Path() }

  val clickMod = if (onTap != null) {
    Modifier.clickable(
      interactionSource = remember { MutableInteractionSource() },
      indication = null,
      onClick = onTap
    )
  } else {
    Modifier
  }

  Canvas(modifier = modifier.size(sizeDp).then(clickMod)) {
    val w = size.width
    val h = size.height
    val idleFloat = sin(timeSec * 2.8f) * h * 0.025f
    val cx = w * 0.5f
    val cy = h * 0.56f + idleFloat + (bounceY / 100f) * h
    val r = minOf(w, h) * 0.30f

    // Glowing firefly tail aura behind body
    val tailSwing = sin(timeSec * (if (mood == MascotMood.DANCING) 7.5f else 3.5f)) * 14f
    val tailCenter = Offset(cx + r * 0.92f, cy + r * 0.35f + tailSwing * 0.25f)
    drawCircle(
      color = Color(0xFFFFEE58).copy(alpha = 0.30f),
      radius = r * 0.68f,
      center = tailCenter
    )
    drawCircle(
      color = Color(0xFFFFD54F),
      radius = r * 0.34f,
      center = tailCenter
    )

    // Wizard Cape behind Lumi
    if (accessory == MascotAccessoryId.WIZARD_CAPE) {
      earPath.reset()
      earPath.moveTo(cx - r * 0.72f, cy + r * 0.1f)
      earPath.lineTo(cx - r * 1.15f, cy + r * 1.05f)
      earPath.lineTo(cx + r * 1.15f, cy + r * 1.05f)
      earPath.lineTo(cx + r * 0.72f, cy + r * 0.1f)
      earPath.close()
      drawPath(earPath, color = Color(0xFF6A1B9A))
    }

    // Cute fox/owl ears
    drawEar(earPath, Offset(cx - r * 0.62f, cy - r * 0.62f), r * 0.52f, -22f, Color(0xFFFF8A50))
    drawEar(earPath, Offset(cx + r * 0.62f, cy - r * 0.62f), r * 0.52f, 22f, Color(0xFFFF8A50))
    drawEar(earPath, Offset(cx - r * 0.60f, cy - r * 0.58f), r * 0.28f, -22f, Color(0xFFFFCCBC))
    drawEar(earPath, Offset(cx + r * 0.60f, cy - r * 0.58f), r * 0.28f, 22f, Color(0xFFFFCCBC))

    // Soft body/head shadow & warm tangerine fur
    drawCircle(
      color = accentColor.copy(alpha = 0.24f),
      radius = r * 1.18f,
      center = Offset(cx, cy)
    )
    drawCircle(
      color = Color(0xFFFF8A50),
      radius = r,
      center = Offset(cx, cy)
    )
    // Cream belly / face mask
    drawOval(
      color = Color(0xFFFFF6EB),
      topLeft = Offset(cx - r * 0.72f, cy - r * 0.18f),
      size = Size(r * 1.44f, r * 1.08f)
    )

    // Rosy cheeks
    drawCircle(Color(0xFFFF80AB).copy(alpha = 0.45f), r * 0.17f, Offset(cx - r * 0.52f, cy + r * 0.16f))
    drawCircle(Color(0xFFFF80AB).copy(alpha = 0.45f), r * 0.17f, Offset(cx + r * 0.52f, cy + r * 0.16f))

    // Expressive blinking or sleepy eyes
    val isBlinking = (timeSec % 4.2f) > 4.05f
    val eyeY = cy - r * 0.14f
    val eyeOffsetX = r * 0.34f
    if (mood == MascotMood.SLEEPY || isBlinking) {
      drawLine(
        color = Color(0xFF2D223B),
        start = Offset(cx - eyeOffsetX - r * 0.13f, eyeY),
        end = Offset(cx - eyeOffsetX + r * 0.13f, eyeY),
        strokeWidth = (r * 0.11f).coerceAtLeast(3f),
        cap = StrokeCap.Round
      )
      drawLine(
        color = Color(0xFF2D223B),
        start = Offset(cx + eyeOffsetX - r * 0.13f, eyeY),
        end = Offset(cx + eyeOffsetX + r * 0.13f, eyeY),
        strokeWidth = (r * 0.11f).coerceAtLeast(3f),
        cap = StrokeCap.Round
      )
    } else {
      drawCircle(Color(0xFF2D223B), r * 0.14f, Offset(cx - eyeOffsetX, eyeY))
      drawCircle(Color(0xFF2D223B), r * 0.14f, Offset(cx + eyeOffsetX, eyeY))
      drawCircle(Color.White, r * 0.055f, Offset(cx - eyeOffsetX - r * 0.04f, eyeY - r * 0.04f))
      drawCircle(Color.White, r * 0.055f, Offset(cx + eyeOffsetX - r * 0.04f, eyeY - r * 0.04f))
    }

    // Cute nose & happy smile
    drawCircle(Color(0xFF3E2723), r * 0.09f, Offset(cx, cy + r * 0.07f))
    drawArc(
      color = Color(0xFF3E2723),
      startAngle = 15f,
      sweepAngle = 150f,
      useCenter = false,
      topLeft = Offset(cx - r * 0.22f, cy + r * 0.10f),
      size = Size(r * 0.44f, r * 0.26f),
      style = Stroke(width = (r * 0.09f).coerceAtLeast(2.5f), cap = StrokeCap.Round)
    )

    // Equipped Accessories!
    when (accessory) {
      MascotAccessoryId.NONE -> Unit
      MascotAccessoryId.STAR_GLASSES -> {
        val gColor = Color(0xFFFFD54F)
        drawStarBadge(starPath, Offset(cx - eyeOffsetX, eyeY), r * 0.28f, gColor)
        drawStarBadge(starPath, Offset(cx + eyeOffsetX, eyeY), r * 0.28f, gColor)
        drawLine(gColor, Offset(cx - eyeOffsetX + r * 0.18f, eyeY), Offset(cx + eyeOffsetX - r * 0.18f, eyeY), strokeWidth = 4f)
      }
      MascotAccessoryId.CONDUCTOR_HAT -> {
        drawRoundRect(
          color = Color(0xFF2B2D42),
          topLeft = Offset(cx - r * 0.65f, cy - r * 1.12f),
          size = Size(r * 1.3f, r * 0.22f),
          cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
          color = Color(0xFF3D348B),
          topLeft = Offset(cx - r * 0.44f, cy - r * 1.62f),
          size = Size(r * 0.88f, r * 0.56f),
          cornerRadius = CornerRadius(14f, 14f)
        )
        drawRect(
          color = Color(0xFFFFD54F),
          topLeft = Offset(cx - r * 0.44f, cy - r * 1.24f),
          size = Size(r * 0.88f, r * 0.12f)
        )
      }
      MascotAccessoryId.RAINBOW_HEADPHONES -> {
        drawArc(
          color = Color(0xFF29B6F6),
          startAngle = 190f,
          sweepAngle = 160f,
          useCenter = false,
          topLeft = Offset(cx - r * 1.08f, cy - r * 1.05f),
          size = Size(r * 2.16f, r * 1.65f),
          style = Stroke(width = (r * 0.18f).coerceAtLeast(4f), cap = StrokeCap.Round)
        )
        drawRoundRect(
          color = Color(0xFFFF5FA2),
          topLeft = Offset(cx - r * 1.20f, cy - r * 0.34f),
          size = Size(r * 0.28f, r * 0.58f),
          cornerRadius = CornerRadius(16f, 16f)
        )
        drawRoundRect(
          color = Color(0xFFFFCA3A),
          topLeft = Offset(cx + r * 0.92f, cy - r * 0.34f),
          size = Size(r * 0.28f, r * 0.58f),
          cornerRadius = CornerRadius(16f, 16f)
        )
      }
      MascotAccessoryId.WIZARD_CAPE -> {
        // Golden clasp star on chest
        drawStarBadge(starPath, Offset(cx, cy + r * 0.65f), r * 0.22f, Color(0xFFFFD54F))
      }
    }
  }
}

private fun DrawScope.drawEar(path: Path, center: Offset, radius: Float, angleDeg: Float, color: Color) {
  path.reset()
  path.moveTo(center.x, center.y - radius)
  path.lineTo(center.x - radius * 0.72f, center.y + radius * 0.65f)
  path.lineTo(center.x + radius * 0.72f, center.y + radius * 0.65f)
  path.close()
  rotate(angleDeg, pivot = center) {
    drawPath(path, color = color)
  }
}

private fun DrawScope.drawStarBadge(path: Path, center: Offset, radius: Float, color: Color) {
  path.reset()
  for (i in 0 until 10) {
    val r = if (i % 2 == 0) radius else radius * 0.48f
    val a = -PI / 2.0 + i * (PI / 5.0)
    val px = center.x + (cos(a) * r).toFloat()
    val py = center.y + (sin(a) * r).toFloat()
    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
  }
  path.close()
  drawPath(path, color = color)
}
