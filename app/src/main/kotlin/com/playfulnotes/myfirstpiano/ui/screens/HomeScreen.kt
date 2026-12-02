package com.playfulnotes.myfirstpiano.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playfulnotes.myfirstpiano.core.gamification.GentleMissionId
import com.playfulnotes.myfirstpiano.core.music.AppLanguage
import com.playfulnotes.myfirstpiano.data.LocalSnapshot
import com.playfulnotes.myfirstpiano.hardware.MotionState
import com.playfulnotes.myfirstpiano.i18n.LocalAppStrings
import com.playfulnotes.myfirstpiano.ui.ActiveSheet
import com.playfulnotes.myfirstpiano.ui.PianoStudioController
import com.playfulnotes.myfirstpiano.ui.components.LumiMascotCanvas
import com.playfulnotes.myfirstpiano.ui.components.StageBackdropCanvas

private data class HomeModeCardItem(
  val id: String,
  val emoji: String,
  val title: String,
  val subtitle: String,
  val gradientTop: Color,
  val gradientBottom: Color,
  val onClick: () -> Unit
)

@Composable
fun HomeScreen(
  controller: PianoStudioController,
  snapshot: LocalSnapshot,
  motionState: MotionState,
  modifier: Modifier = Modifier
) {
  val strings = LocalAppStrings.current
  val currentLang = snapshot.settings.resolveLanguage()
  val progress = snapshot.progress

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isTabletOrWide = maxWidth >= 680.dp
    val isWideTablet = maxWidth >= 900.dp

    StageBackdropCanvas(
      theme = progress.selectedTheme,
      motionState = if (snapshot.settings.tiltParallaxEnabled) motionState else MotionState(),
      energyBoost = controller.energyBoost,
      onCelestialTap = controller::onCelestialTap,
      modifier = Modifier.fillMaxSize()
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = if (isTabletOrWide) 28.dp else 16.dp, vertical = 12.dp)
    ) {
      // Top Header Bar: Brand, Stars, Quick Language Cycle, Parent Lock
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xCCFFFFFF)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(text = "🎹", fontSize = 22.sp)
            Text(
              text = strings.appName,
              fontSize = 19.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF2B2344)
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Star Balance Pill (opens Themes & Wardrobe)
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFFE082),
            modifier = Modifier
              .clip(RoundedCornerShape(20.dp))
              .clickable { controller.activeSheet = ActiveSheet.WARDROBE }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Text(text = "⭐", fontSize = 16.sp)
              Text(
                text = "${progress.stars}",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = Color(0xFF4A3100)
              )
            }
          }

          // Quick Language Cycle Pill (EN / PT / IT / FR / ES)
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCCFFFFFF),
            modifier = Modifier
              .clip(RoundedCornerShape(20.dp))
              .clickable {
                val langs = AppLanguage.entries
                val next = langs[(langs.indexOf(currentLang) + 1) % langs.size]
                controller.setLanguage(next)
              }
          ) {
            Text(
              text = "🌐 ${currentLang.flagBadge}",
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              color = Color(0xFF2B2344)
            )
          }

          // Parent Gate Lock Icon (Grown-Ups Only)
          Surface(
            shape = CircleShape,
            color = Color(0xCCFFFFFF),
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .clickable { controller.showParentalGate = true }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(text = "🔒", fontSize = 18.sp)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      val cards = buildList {
        add(
          HomeModeCardItem(
            id = "free",
            emoji = "🎹",
            title = strings.freePlayTitle,
            subtitle = strings.freePlayDesc,
            gradientTop = Color(0xFFFF758C),
            gradientBottom = Color(0xFFFF7EB3),
            onClick = { controller.enterFreePlay(duet = false) }
          )
        )
        add(
          HomeModeCardItem(
            id = "follow",
            emoji = "✨",
            title = strings.followLightsTitle,
            subtitle = strings.followLightsDesc,
            gradientTop = Color(0xFF4FACFE),
            gradientBottom = Color(0xFF00C6FB),
            onClick = { controller.activeSheet = ActiveSheet.SONGBOOK }
          )
        )
        add(
          HomeModeCardItem(
            id = "waterfall",
            emoji = "🌈",
            title = strings.waterfallTitle,
            subtitle = strings.waterfallDesc,
            gradientTop = Color(0xFFA18CD1),
            gradientBottom = Color(0xFF7F5AF0),
            onClick = { controller.activeSheet = ActiveSheet.SONGBOOK }
          )
        )
        add(
          HomeModeCardItem(
            id = "echo",
            emoji = "🦊",
            title = strings.echoMagicTitle,
            subtitle = strings.echoMagicDesc,
            gradientTop = Color(0xFFFFA751),
            gradientBottom = Color(0xFFFF7043),
            onClick = { controller.startEchoMagic() }
          )
        )
        add(
          HomeModeCardItem(
            id = "lullaby",
            emoji = "🌙",
            title = strings.lullabyTitle,
            subtitle = strings.lullabyDesc,
            gradientTop = Color(0xFF4B6CB7),
            gradientBottom = Color(0xFF2B357A),
            onClick = { controller.enterLullabyMode() }
          )
        )
        add(
          HomeModeCardItem(
            id = "duet",
            emoji = "🤝",
            title = strings.duetTitle,
            subtitle = strings.duetDesc,
            gradientTop = Color(0xFF43E97B),
            gradientBottom = Color(0xFF1DB97F),
            onClick = { controller.enterFreePlay(duet = true) }
          )
        )
        add(
          HomeModeCardItem(
            id = "wardrobe",
            emoji = "🎨",
            title = strings.wardrobeTitle,
            subtitle = strings.wardrobeSubtitle,
            gradientTop = Color(0xFFFFB74D),
            gradientBottom = Color(0xFFF57C00),
            onClick = { controller.activeSheet = ActiveSheet.WARDROBE }
          )
        )
        add(
          HomeModeCardItem(
            id = "album",
            emoji = "💿",
            title = strings.myRecordingsTitle,
            subtitle = strings.myRecordingsDesc,
            gradientTop = Color(0xFFEC407A),
            gradientBottom = Color(0xFFC2185B),
            onClick = { controller.activeSheet = ActiveSheet.RECORDINGS }
          )
        )
      }

      val columns = when {
        isWideTablet -> 4
        isTabletOrWide -> 3
        else -> 2
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f)
      ) {
        // Hero Mascot + Gentle Goals Banner
        item(span = { GridItemSpan(columns) }) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF6FFFDF8),
            shadowElevation = 4.dp
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              LumiMascotCanvas(
                mood = controller.mascotMood,
                accessory = progress.selectedAccessory,
                accentColor = Color(0xFFFFCA3A),
                sizeDp = if (isTabletOrWide) 108.dp else 84.dp,
                onTap = controller::onMascotTap
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = strings.subtitleHero,
                  fontSize = if (isTabletOrWide) 21.sp else 17.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color(0xFF2B2344)
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  val noteDone = GentleMissionId.PLAY_NOTES in progress.claimedMissions
                  val instDone = GentleMissionId.TRY_INSTRUMENTS in progress.claimedMissions
                  MissionChip(
                    text = "${if (noteDone) "✅" else "🎵"} ${progress.missionNoteCounter.coerceAtMost(15)}/15",
                    done = noteDone
                  )
                  MissionChip(
                    text = "${if (instDone) "✅" else "🎺"} ${progress.missionInstrumentsTried.size.coerceAtMost(2)}/2",
                    done = instDone
                  )
                }
                Text(
                  text = strings.tapSunMoonHint,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFF6B5F88)
                )
              }
            }
          }
        }

        items(cards, key = { it.id }) { card ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(if (isTabletOrWide) 136.dp else 124.dp)
              .clip(RoundedCornerShape(26.dp))
              .background(Brush.verticalGradient(listOf(card.gradientTop, card.gradientBottom)))
              .clickable(onClick = card.onClick)
              .padding(16.dp)
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(text = card.emoji, fontSize = 30.sp)
                Surface(shape = CircleShape, color = Color(0x40FFFFFF)) {
                  Text(
                    text = "▶",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                  )
                }
              }
              Column {
                Text(
                  text = card.title,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = card.subtitle,
                  fontSize = 12.sp,
                  lineHeight = 15.sp,
                  color = Color(0xEBFFFFFF),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MissionChip(text: String, done: Boolean) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (done) Color(0xFFD7F9E3) else Color(0xFFF3ECF9)
  ) {
    Text(
      text = text,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      color = if (done) Color(0xFF1A7440) else Color(0xFF4B3D70),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
    )
  }
}
