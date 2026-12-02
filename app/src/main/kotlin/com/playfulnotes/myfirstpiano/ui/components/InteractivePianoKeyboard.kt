package com.playfulnotes.myfirstpiano.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playfulnotes.myfirstpiano.core.music.KeyboardCalculator
import com.playfulnotes.myfirstpiano.core.music.NoteLabelStyle
import com.playfulnotes.myfirstpiano.core.music.NoteSymbol
import com.playfulnotes.myfirstpiano.core.music.PianoKeySpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile multi-touch & glissando-capable Toybox piano keyboard rendered cleanly on Canvas
 * with ChromaNotes colors, pre-reader note symbols, 3D depth, and guided target highlights.
 */
@Composable
fun InteractivePianoKeyboard(
  keys: List<PianoKeySpec>,
  labelStyle: NoteLabelStyle,
  showSymbols: Boolean,
  highlightedMidi: Int?,
  isNightTheme: Boolean,
  onKeyDown: (key: PianoKeySpec, stageXNorm: Float, stageYNorm: Float) -> Unit,
  onKeyUp: (key: PianoKeySpec) -> Unit,
  modifier: Modifier = Modifier
) {
  val latestKeys by rememberUpdatedState(keys)
  val latestOnKeyDown by rememberUpdatedState(onKeyDown)
  val latestOnKeyUp by rememberUpdatedState(onKeyUp)

  // Tracks active pointer -> currently held PianoKeySpec for true multi-touch & glissando
  val activePointers = remember { mutableStateMapOf<PointerId, PianoKeySpec>() }
  val pressedKeyIds = remember { mutableStateMapOf<Int, Long>() }

  var pulsePhase by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(highlightedMidi) {
    if (highlightedMidi == null) return@LaunchedEffect
    var last = 0L
    while (true) {
      withFrameNanos { now ->
        if (last != 0L) {
          pulsePhase += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f) * 5.5f
        }
        last = now
      }
    }
  }

  val textMeasurer = rememberTextMeasurer()
  val symbolPath = remember { Path() }

  val chassisGradient = if (isNightTheme) {
    Brush.verticalGradient(listOf(Color(0xFF28204E), Color(0xFF1A1436)))
  } else {
    Brush.verticalGradient(listOf(Color(0xFFF6D5A9), Color(0xFFE0B27A)))
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
      .background(chassisGradient)
      .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
      val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(Unit) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent()
                val currentKeys = latestKeys
                for (change in event.changes) {
                  val pointerId = change.id
                  if (change.pressed) {
                    val normX = (change.position.x / widthPx).coerceIn(0f, 1f)
                    val normY = (change.position.y / heightPx).coerceIn(0f, 1f)
                    val hit = KeyboardCalculator.hitTest(normX, normY, currentKeys)
                    val prev = activePointers[pointerId]
                    if (hit != null && prev?.id != hit.id) {
                      if (prev != null) {
                        val stillHeldByOther = activePointers.any { (pid, k) -> pid != pointerId && k.id == prev.id }
                        if (!stillHeldByOther) {
                          pressedKeyIds.remove(prev.id)
                          latestOnKeyUp(prev)
                        }
                      }
                      activePointers[pointerId] = hit
                      pressedKeyIds[hit.id] = System.currentTimeMillis()
                      val centerX = (hit.xStartNorm + hit.xEndNorm) * 0.5f
                      val yOrigin = if (hit.isBlack) 0.25f else 0.72f
                      latestOnKeyDown(hit, centerX, yOrigin)
                    } else if (hit == null && prev != null) {
                      activePointers.remove(pointerId)
                      val stillHeldByOther = activePointers.any { it.value.id == prev.id }
                      if (!stillHeldByOther) {
                        pressedKeyIds.remove(prev.id)
                        latestOnKeyUp(prev)
                      }
                    }
                    change.consume()
                  } else {
                    val prev = activePointers.remove(pointerId)
                    if (prev != null) {
                      val stillHeldByOther = activePointers.any { it.value.id == prev.id }
                      if (!stillHeldByOther) {
                        pressedKeyIds.remove(prev.id)
                        latestOnKeyUp(prev)
                      }
                    }
                    change.consume()
                  }
                }
              }
            }
          }
      ) {
        val w = size.width
        val h = size.height
        val gap = (w * 0.0045f).coerceIn(2f, 6f)
        val whiteKeys = keys.filter { !it.isBlack }
        val blackKeys = keys.filter { it.isBlack }

        // 1) Draw White Keys
        for (key in whiteKeys) {
          val isPressed = pressedKeyIds.containsKey(key.id)
          val isTarget = highlightedMidi == key.note.midi
          val noteColor = Color(key.note.chromaColorHex)
          val glowColor = Color(key.note.glowColorHex)

          val left = key.xStartNorm * w + gap * 0.5f
          val keyW = (key.xEndNorm - key.xStartNorm) * w - gap
          val pressOffset = if (isPressed) h * 0.022f else 0f
          val keyTop = pressOffset
          val keyH = h - pressOffset - h * 0.02f
          val corner = (keyW * 0.16f).coerceIn(10f, 24f)

          // Drop shadow / physical lip beneath white key
          drawRoundRect(
            color = if (isPressed) noteColor.copy(alpha = 0.65f) else Color(0x451D132B),
            topLeft = Offset(left, keyTop + if (isPressed) 3f else 9f),
            size = Size(keyW, keyH),
            cornerRadius = CornerRadius(corner, corner)
          )

          // Main white/ivory key surface with subtle Chroma tint
          val keyBrush = when {
            isPressed -> Brush.verticalGradient(listOf(glowColor, noteColor))
            isTarget -> Brush.verticalGradient(
              listOf(
                Color(0xFFFFFFFF),
                glowColor.copy(alpha = 0.52f + 0.25f * sin(pulsePhase))
              )
            )
            else -> Brush.verticalGradient(
              listOf(
                Color(0xFFFFFEFA),
                Color(0xFFF6EFE5)
              )
            )
          }

          drawRoundRect(
            brush = keyBrush,
            topLeft = Offset(left, keyTop),
            size = Size(keyW, keyH),
            cornerRadius = CornerRadius(corner, corner)
          )

          // Colored rainbow bottom strip so kids visually connect colors even before pressing
          val stripH = (keyH * 0.09f).coerceIn(9f, 20f)
          val stripTop = keyTop + keyH - stripH - 7f
          drawRoundRect(
            color = if (isPressed) Color.White.copy(alpha = 0.78f) else noteColor,
            topLeft = Offset(left + keyW * 0.10f, stripTop),
            size = Size(keyW * 0.80f, stripH),
            cornerRadius = CornerRadius(stripH * 0.5f, stripH * 0.5f)
          )

          // Target Halo Ring in Guided / Echo Modes
          if (isTarget) {
            val pulse = 0.65f + 0.35f * sin(pulsePhase)
            drawRoundRect(
              color = noteColor.copy(alpha = pulse),
              topLeft = Offset(left + 2f, keyTop + 2f),
              size = Size(keyW - 4f, keyH - 4f),
              cornerRadius = CornerRadius(corner, corner),
              style = Stroke(width = 6f)
            )
            drawCircle(
              color = noteColor.copy(alpha = 0.90f),
              radius = (keyW * 0.20f).coerceIn(10f, 22f),
              center = Offset(left + keyW * 0.5f, keyTop + keyH * 0.66f)
            )
            drawCircle(
              color = Color.White,
              radius = (keyW * 0.09f).coerceIn(4f, 10f),
              center = Offset(left + keyW * 0.5f, keyTop + keyH * 0.66f)
            )
          }

          // Pre-reader Note Symbol + Optional Label cleanly separated vertically
          val text = key.note.displayLabel(labelStyle)
          val fontSizeSp = (keyW * 0.21f).coerceIn(11f, 17f)
          val labelY = stripTop - (keyW * 0.24f).coerceIn(14f, 24f)
          if (showSymbols && !isTarget) {
            val symR = (keyW * 0.125f).coerceIn(6f, 12f)
            val symY = if (text.isNotEmpty()) {
              labelY - fontSizeSp * 1.15f - symR * 1.15f
            } else {
              labelY - symR * 0.4f
            }
            drawNoteSymbol(
              path = symbolPath,
              symbol = key.note.symbol,
              center = Offset(left + keyW * 0.5f, symY),
              radius = symR,
              color = if (isPressed) Color.White else noteColor.copy(alpha = 0.88f)
            )
          }

          if (text.isNotEmpty()) {
            drawKeyLabel(
              textMeasurer = textMeasurer,
              label = text,
              centerX = left + keyW * 0.5f,
              centerY = labelY,
              fontSizeSp = fontSizeSp,
              color = if (isPressed) Color.White else Color(0xFF332948)
            )
          }
        }

        // 2) Draw Elevated Glossy Black Keys on Top
        val blackH = h * 0.58f
        for (key in blackKeys) {
          val isPressed = pressedKeyIds.containsKey(key.id)
          val isTarget = highlightedMidi == key.note.midi
          val noteColor = Color(key.note.chromaColorHex)

          val left = key.xStartNorm * w
          val keyW = (key.xEndNorm - key.xStartNorm) * w
          val pressOffset = if (isPressed) h * 0.018f else 0f
          val keyH = blackH - pressOffset
          val corner = (keyW * 0.24f).coerceIn(7f, 16f)

          // Shadow under black key
          drawRoundRect(
            color = Color(0x660B0718),
            topLeft = Offset(left - 1f, pressOffset + 6f),
            size = Size(keyW + 2f, keyH),
            cornerRadius = CornerRadius(corner, corner)
          )

          val blackBrush = when {
            isPressed -> Brush.verticalGradient(listOf(Color(key.note.glowColorHex), noteColor))
            isTarget -> Brush.verticalGradient(listOf(noteColor.copy(alpha = 0.9f), Color(0xFF312854)))
            else -> Brush.verticalGradient(listOf(Color(0xFF433A63), Color(0xFF1F1A33)))
          }

          drawRoundRect(
            brush = blackBrush,
            topLeft = Offset(left, pressOffset),
            size = Size(keyW, keyH),
            cornerRadius = CornerRadius(corner, corner)
          )

          // Specular glossy highlight
          drawRoundRect(
            color = Color.White.copy(alpha = if (isPressed) 0.45f else 0.16f),
            topLeft = Offset(left + keyW * 0.16f, pressOffset + 6f),
            size = Size(keyW * 0.68f, keyH * 0.14f),
            cornerRadius = CornerRadius(8f, 8f)
          )

          if (isTarget) {
            val pulse = 0.65f + 0.35f * sin(pulsePhase)
            drawRoundRect(
              color = Color.White.copy(alpha = pulse),
              topLeft = Offset(left + 2f, pressOffset + 2f),
              size = Size(keyW - 4f, keyH - 4f),
              cornerRadius = CornerRadius(corner, corner),
              style = Stroke(width = 4.5f)
            )
            drawCircle(
              color = Color(0xFFFFEB3B),
              radius = (keyW * 0.22f).coerceIn(6f, 13f),
              center = Offset(left + keyW * 0.5f, pressOffset + keyH * 0.72f)
            )
          }
        }
      }
    }
  }
}

private fun DrawScope.drawKeyLabel(
  textMeasurer: TextMeasurer,
  label: String,
  centerX: Float,
  centerY: Float,
  fontSizeSp: Float,
  color: Color
) {
  val measured = textMeasurer.measure(
    text = label,
    style = TextStyle(
      fontSize = fontSizeSp.sp,
      fontWeight = FontWeight.ExtraBold,
      color = color
    )
  )
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(
      x = centerX - measured.size.width * 0.5f,
      y = centerY - measured.size.height * 0.5f
    )
  )
}

private fun DrawScope.drawNoteSymbol(
  path: Path,
  symbol: NoteSymbol,
  center: Offset,
  radius: Float,
  color: Color
) {
  when (symbol) {
    NoteSymbol.STAR -> {
      path.reset()
      for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val a = -PI / 2.0 + i * (PI / 5.0)
        val px = center.x + (cos(a) * r).toFloat()
        val py = center.y + (sin(a) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
      }
      path.close()
      drawPath(path, color = color)
    }
    NoteSymbol.SUN -> {
      drawCircle(color, radius * 0.65f, center)
      for (i in 0 until 8) {
        val a = i * (PI / 4.0)
        drawLine(
          color = color,
          start = Offset(center.x + (cos(a) * radius * 0.78f).toFloat(), center.y + (sin(a) * radius * 0.78f).toFloat()),
          end = Offset(center.x + (cos(a) * radius * 1.05f).toFloat(), center.y + (sin(a) * radius * 1.05f).toFloat()),
          strokeWidth = 2.4f
        )
      }
    }
    NoteSymbol.DROP -> {
      path.reset()
      path.moveTo(center.x, center.y - radius)
      path.quadraticTo(center.x + radius, center.y + radius * 0.15f, center.x, center.y + radius)
      path.quadraticTo(center.x - radius, center.y + radius * 0.15f, center.x, center.y - radius)
      path.close()
      drawPath(path, color = color)
    }
    NoteSymbol.LEAF -> {
      drawOval(color, Offset(center.x - radius * 0.75f, center.y - radius * 0.48f), Size(radius * 1.5f, radius * 0.96f))
    }
    NoteSymbol.FLOWER -> {
      for (i in 0 until 5) {
        val a = i * (2.0 * PI / 5.0)
        drawCircle(
          color = color,
          radius = radius * 0.42f,
          center = Offset(center.x + (cos(a) * radius * 0.48f).toFloat(), center.y + (sin(a) * radius * 0.48f).toFloat())
        )
      }
      drawCircle(Color.White, radius * 0.25f, center)
    }
    NoteSymbol.MOON -> {
      drawCircle(color, radius * 0.82f, center)
      drawCircle(Color(0xFFFFFEFA), radius * 0.62f, Offset(center.x + radius * 0.32f, center.y - radius * 0.16f))
    }
    NoteSymbol.HEART -> {
      val r = radius * 0.48f
      drawCircle(color, r, Offset(center.x - r * 0.55f, center.y - r * 0.2f))
      drawCircle(color, r, Offset(center.x + r * 0.55f, center.y - r * 0.2f))
      path.reset()
      path.moveTo(center.x - radius * 0.9f, center.y)
      path.lineTo(center.x, center.y + radius * 0.95f)
      path.lineTo(center.x + radius * 0.9f, center.y)
      path.close()
      drawPath(path, color = color)
    }
    NoteSymbol.DIAMOND -> {
      path.reset()
      path.moveTo(center.x, center.y - radius * 0.9f)
      path.lineTo(center.x + radius * 0.75f, center.y)
      path.lineTo(center.x, center.y + radius * 0.9f)
      path.lineTo(center.x - radius * 0.75f, center.y)
      path.close()
      drawPath(path, color = color)
    }
  }
}
