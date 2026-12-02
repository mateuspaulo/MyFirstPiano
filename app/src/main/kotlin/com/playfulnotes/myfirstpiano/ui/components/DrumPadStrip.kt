package com.playfulnotes.myfirstpiano.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playfulnotes.myfirstpiano.core.music.PercussionHit

private data class DrumPadSpec(
  val hit: PercussionHit,
  val emoji: String,
  val topColor: Color,
  val bottomColor: Color
)

private val drumPads = listOf(
  DrumPadSpec(PercussionHit.KICK, "🥁", Color(0xFFFF7043), Color(0xFFD84315)),
  DrumPadSpec(PercussionHit.BRUSH_SNARE, "✨", Color(0xFFFFCA28), Color(0xFFF57F17)),
  DrumPadSpec(PercussionHit.WOODBLOCK, "🪵", Color(0xFF66BB6A), Color(0xFF2E7D32)),
  DrumPadSpec(PercussionHit.SHAKER, "🪇", Color(0xFF29B6F6), Color(0xFF0277BD)),
  DrumPadSpec(PercussionHit.BELL, "🔔", Color(0xFFAB47BC), Color(0xFF6A1B9A))
)

@Composable
fun DrumPadStrip(
  onPercussionTap: (PercussionHit) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    drumPads.forEach { pad ->
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .background(Brush.verticalGradient(listOf(pad.topColor, pad.bottomColor)))
          .clickable { onPercussionTap(pad.hit) }
          .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(text = pad.emoji, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}
