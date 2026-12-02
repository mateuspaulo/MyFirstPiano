package com.playfulnotes.myfirstpiano.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playfulnotes.myfirstpiano.core.gamification.MascotAccessoryId
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.core.music.AppLanguage
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.NoteLabelStyle
import com.playfulnotes.myfirstpiano.core.music.PlayMode
import com.playfulnotes.myfirstpiano.core.music.SongCatalog
import com.playfulnotes.myfirstpiano.data.LocalSnapshot
import com.playfulnotes.myfirstpiano.i18n.LocalAppStrings
import com.playfulnotes.myfirstpiano.ui.ActiveSheet
import com.playfulnotes.myfirstpiano.ui.PianoStudioController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioModalSheets(
  controller: PianoStudioController,
  snapshot: LocalSnapshot
) {
  val sheet = controller.activeSheet
  if (sheet == ActiveSheet.NONE) return

  ModalBottomSheet(
    onDismissRequest = { controller.activeSheet = ActiveSheet.NONE },
    containerColor = Color(0xFFFFFBF4),
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  ) {
    when (sheet) {
      ActiveSheet.SONGBOOK -> SongbookSheetContent(controller, snapshot)
      ActiveSheet.WARDROBE -> WardrobeSheetContent(controller, snapshot)
      ActiveSheet.RECORDINGS -> RecordingsSheetContent(controller, snapshot)
      ActiveSheet.PARENT_SPACE -> ParentSpaceSheetContent(controller, snapshot)
      ActiveSheet.NONE -> Unit
    }
  }
}

@Composable
private fun SongbookSheetContent(controller: PianoStudioController, snapshot: LocalSnapshot) {
  val strings = LocalAppStrings.current
  val lang = snapshot.settings.resolveLanguage()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(max = 560.dp)
      .padding(horizontal = 20.dp, vertical = 8.dp)
  ) {
    Text(
      text = "🎵 ${strings.songsTitle}",
      fontSize = 22.sp,
      fontWeight = FontWeight.ExtraBold,
      color = Color(0xFF2B2344)
    )
    Spacer(modifier = Modifier.height(10.dp))

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      items(SongCatalog.allSongs, key = { it.id }) { song ->
        val bestStars = snapshot.progress.songBestStars[song.id] ?: 0
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xFFF3ECF9)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE0D2F7)) {
                  Text(
                    text = song.originBadge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4527A0),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
                Text(
                  text = song.titleFor(lang),
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color(0xFF2B2344)
                )
              }
              Text(
                text = "${strings.difficultyLabel(song.difficulty)} • " +
                  if (bestStars > 0) "⭐".repeat(bestStars) else "☆☆☆",
                fontSize = 12.sp,
                color = Color(0xFF5D507A)
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Button(
                onClick = {
                  controller.activeSheet = ActiveSheet.NONE
                  controller.startGuidedSong(song, PlayMode.FOLLOW_LIGHT)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FACFE))
              ) {
                Text("✨", fontSize = 15.sp)
              }
              Button(
                onClick = {
                  controller.activeSheet = ActiveSheet.NONE
                  controller.startGuidedSong(song, PlayMode.WATERFALL)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F5AF0))
              ) {
                Text("🌈", fontSize = 15.sp)
              }
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun WardrobeSheetContent(controller: PianoStudioController, snapshot: LocalSnapshot) {
  val strings = LocalAppStrings.current
  val progress = snapshot.progress

  LazyColumn(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(max = 580.dp)
      .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "🎨 ${strings.wardrobeTitle}",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF2B2344)
          )
          Text(
            text = strings.wardrobeSubtitle,
            fontSize = 13.sp,
            color = Color(0xFF5D507A)
          )
        }
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFFFE082)) {
          Text(
            text = "⭐ ${progress.stars}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = Color(0xFF4A3100),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }

    item {
      SectionTitle(strings.themesLabel)
    }
    items(StageThemeId.entries) { theme ->
      val unlocked = theme in progress.unlockedThemes
      val selected = theme == progress.selectedTheme
      UnlockableRow(
        emoji = when (theme) {
          StageThemeId.ENCHANTED_FOREST -> "🌿"
          StageThemeId.LULLABY_NIGHT -> "🌙"
          StageThemeId.DEEP_OCEAN -> "🐠"
          StageThemeId.COSMIC_GALAXY -> "🪐"
          StageThemeId.CANDY_CLOUD -> "🍭"
        },
        title = strings.themeName(theme),
        unlocked = unlocked,
        selected = selected,
        starCost = theme.starCost,
        canAfford = progress.stars >= theme.starCost,
        onClick = { controller.selectTheme(theme) }
      )
    }

    item {
      SectionTitle(strings.accessoriesLabel)
    }
    items(MascotAccessoryId.entries) { acc ->
      val unlocked = acc in progress.unlockedAccessories
      val selected = acc == progress.selectedAccessory
      UnlockableRow(
        emoji = when (acc) {
          MascotAccessoryId.NONE -> "🦊"
          MascotAccessoryId.STAR_GLASSES -> "🕶️"
          MascotAccessoryId.CONDUCTOR_HAT -> "🎩"
          MascotAccessoryId.RAINBOW_HEADPHONES -> "🎧"
          MascotAccessoryId.WIZARD_CAPE -> "🧙"
        },
        title = strings.accessoryName(acc),
        unlocked = unlocked,
        selected = selected,
        starCost = acc.starCost,
        canAfford = progress.stars >= acc.starCost,
        onClick = { controller.selectAccessory(acc) }
      )
    }

    item {
      SectionTitle(strings.instrumentsLabel)
    }
    items(InstrumentId.entries) { inst ->
      val unlocked = inst in progress.unlockedInstruments
      val selected = inst == progress.selectedInstrument
      UnlockableRow(
        emoji = instrumentEmoji(inst),
        title = strings.instrumentName(inst),
        unlocked = unlocked,
        selected = selected,
        starCost = inst.starCost,
        canAfford = progress.stars >= inst.starCost,
        onClick = { controller.selectInstrument(inst) }
      )
    }

    item { Spacer(modifier = Modifier.height(24.dp)) }
  }
}

@Composable
private fun RecordingsSheetContent(controller: PianoStudioController, snapshot: LocalSnapshot) {
  val strings = LocalAppStrings.current
  val albumIcons = listOf("🎵", "🌟", "🦊", "🌈", "🎹")

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(max = 520.dp)
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "💿 ${strings.myRecordingsTitle}",
      fontSize = 22.sp,
      fontWeight = FontWeight.ExtraBold,
      color = Color(0xFF2B2344)
    )
    if (snapshot.recordings.isEmpty()) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF3ECF9),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = strings.noRecordingsYet,
          fontSize = 15.sp,
          color = Color(0xFF4B3D70),
          modifier = Modifier.padding(20.dp)
        )
      }
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(snapshot.recordings, key = { it.id }) { rec ->
          val playing = controller.playingMelodyId == rec.id
          Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFF3ECF9)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(text = albumIcons[rec.iconIndex % albumIcons.size], fontSize = 26.sp)
                Text(
                  text = "${rec.notes.size} ♪",
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                  color = Color(0xFF2B2344)
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { controller.playRecordedMelody(rec) },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (playing) Color(0xFFFF5252) else Color(0xFF52C46E)
                  )
                ) {
                  Text(if (playing) "⏹ ${strings.recordStop}" else "▶ ${strings.playRecording}")
                }
                OutlinedButton(
                  onClick = { controller.repository.deleteRecording(rec.id) },
                  shape = RoundedCornerShape(14.dp)
                ) {
                  Text("🗑")
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  }
}

@Composable
private fun ParentSpaceSheetContent(controller: PianoStudioController, snapshot: LocalSnapshot) {
  val strings = LocalAppStrings.current
  val settings = snapshot.settings
  val activeLang = settings.resolveLanguage()
  var resetFeedback by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(max = 600.dp)
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Text(
        text = "🔒 ${strings.parentSpaceTitle}",
        fontSize = 21.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFF2B2344)
      )
    }

    // 5 Languages Selector
    item {
      SectionTitle(strings.parentLanguageLabel)
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        AppLanguage.entries.forEach { lang ->
          val selected = lang == activeLang
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) Color(0xFF5E35B1) else Color(0xFFEDE7F6),
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .clickable { controller.setLanguage(lang) }
          ) {
            Column(
              modifier = Modifier.padding(vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = lang.flagBadge,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else Color(0xFF2B2344),
                fontSize = 13.sp
              )
              Text(
                text = lang.nativeLabel,
                color = if (selected) Color(0xFFE0D7F5) else Color(0xFF5D507A),
                fontSize = 10.sp
              )
            }
          }
        }
      }
    }

    // Key Note Label Style (Do-Re-Mi vs C-D-E vs Symbols vs Hidden)
    item {
      SectionTitle(strings.parentLabelsLabel)
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        NoteLabelStyle.entries.forEach { style ->
          val selected = style == settings.noteLabelStyle
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) Color(0xFF1982C4) else Color(0xFFE3F2FD),
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .clickable { controller.setNoteLabelStyle(style) }
          ) {
            Text(
              text = strings.labelStyleName(style),
              color = if (selected) Color.White else Color(0xFF1A3A54),
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
            )
          }
        }
      }
    }

    // Sensors & Immersion Toggles
    item {
      SectionTitle(strings.parentSensorsTitle)
      ToggleRow(strings.parentHapticsLabel, settings.hapticsEnabled) { controller.setHapticsEnabled(it) }
      ToggleRow(strings.parentTiltParallaxLabel, settings.tiltParallaxEnabled) { controller.setTiltParallaxEnabled(it) }
      ToggleRow(strings.parentTiltModulationLabel, settings.tiltAudioModulationEnabled) { controller.setTiltModulationEnabled(it) }
      ToggleRow(strings.parentShakeMaracaLabel, settings.shakeMaracaEnabled) { controller.setShakeMaracaEnabled(it) }
    }

    // Master Volume Slider
    item {
      Text(
        text = "${strings.parentVolumeLabel}: ${(settings.masterVolume * 100).toInt()}%",
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        color = Color(0xFF2B2344)
      )
      Slider(
        value = settings.masterVolume,
        onValueChange = { controller.setMasterVolume(it) },
        valueRange = 0.1f..1.0f
      )
    }

    // Privacy Compliance Card
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFE8F5E9),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "🛡️ ${strings.parentPrivacyTitle}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = Color(0xFF1B5E20)
          )
          Text(
            text = strings.parentPrivacyBody,
            fontSize = 13.sp,
            color = Color(0xFF2E7D32)
          )
        }
      }
    }

    item {
      OutlinedButton(
        onClick = {
          controller.repository.resetProgress()
          resetFeedback = true
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      ) {
        Text(if (resetFeedback) strings.parentResetDone else strings.parentResetProgress)
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun SectionTitle(text: String) {
  Text(
    text = text,
    fontSize = 15.sp,
    fontWeight = FontWeight.ExtraBold,
    color = Color(0xFF4527A0)
  )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(text = label, fontSize = 14.sp, color = Color(0xFF2B2344), modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun UnlockableRow(
  emoji: String,
  title: String,
  unlocked: Boolean,
  selected: Boolean,
  starCost: Int,
  canAfford: Boolean,
  onClick: () -> Unit
) {
  val strings = LocalAppStrings.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (selected) Color(0xFFE8F5E9) else Color(0xFFF3ECF9)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(enabled = unlocked || canAfford, onClick = onClick)
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(text = emoji, fontSize = 24.sp)
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF2B2344))
      }

      val badgeBg = when {
        selected -> Color(0xFF43A047)
        unlocked -> Color(0xFF7F5AF0)
        canAfford -> Color(0xFFFFB300)
        else -> Color(0xFFD0C9DC)
      }
      Surface(shape = RoundedCornerShape(14.dp), color = badgeBg) {
        Text(
          text = when {
            selected -> strings.activeBadge
            unlocked -> strings.unlockedBadge
            else -> "${strings.unlockWithStars} ⭐$starCost"
          },
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
      }
    }
  }
}
