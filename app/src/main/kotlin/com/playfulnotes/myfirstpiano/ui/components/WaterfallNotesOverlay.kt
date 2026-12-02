package com.playfulnotes.myfirstpiano.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.playfulnotes.myfirstpiano.core.music.PianoKeySpec
import com.playfulnotes.myfirstpiano.core.music.PianoPitchMath
import com.playfulnotes.myfirstpiano.core.music.WaterfallState

/**
 * Renders falling ChromaNotes-colored jelly bars synchronized with the piano key lanes below.
 */
@Composable
fun WaterfallNotesOverlay(
  waterfallState: WaterfallState,
  keys: List<PianoKeySpec>,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val visibleBeatsWindow = 4.2f
    val hitLineY = h * 0.92f

    // Subtle target horizon beam
    drawLine(
      color = Color.White.copy(alpha = 0.45f),
      start = Offset(0f, hitLineY),
      end = Offset(w, hitLineY),
      strokeWidth = 4f
    )

    val keyByMidi = keys.associateBy { it.note.midi }
    for (note in waterfallState.notes) {
      if (note.hit) continue
      val key = keyByMidi[note.midi] ?: continue
      val beatsUntilHit = note.startBeat - waterfallState.currentBeat
      if (beatsUntilHit > visibleBeatsWindow || beatsUntilHit + note.durationBeats < -0.9f) continue

      val left = key.xStartNorm * w + 4f
      val barW = ((key.xEndNorm - key.xStartNorm) * w - 8f).coerceAtLeast(16f)
      val pixelsPerBeat = hitLineY / visibleBeatsWindow
      val bottomY = hitLineY - beatsUntilHit * pixelsPerBeat
      val barH = (note.durationBeats * pixelsPerBeat * 0.85f).coerceIn(28f, h * 0.65f)
      val topY = bottomY - barH

      val noteInfo = PianoPitchMath.noteForMidi(note.midi)
      val baseColor = Color(noteInfo.chromaColorHex)
      val glowColor = Color(noteInfo.glowColorHex)
      val alpha = if (note.missed) 0.25f else 0.95f

      drawRoundRect(
        color = glowColor.copy(alpha = alpha * 0.35f),
        topLeft = Offset(left - 3f, topY - 3f),
        size = Size(barW + 6f, barH + 6f),
        cornerRadius = CornerRadius(18f, 18f)
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(glowColor.copy(alpha = alpha), baseColor.copy(alpha = alpha))),
        topLeft = Offset(left, topY),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(16f, 16f)
      )
      // Glossy top shine
      drawRoundRect(
        color = Color.White.copy(alpha = alpha * 0.45f),
        topLeft = Offset(left + 5f, topY + 4f),
        size = Size((barW - 10f).coerceAtLeast(4f), (barH * 0.22f).coerceAtMost(14f)),
        cornerRadius = CornerRadius(8f, 8f)
      )
    }
  }
}
