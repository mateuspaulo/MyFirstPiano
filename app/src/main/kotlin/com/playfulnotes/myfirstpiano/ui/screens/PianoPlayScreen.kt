package com.playfulnotes.myfirstpiano.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.core.music.EchoPhase
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.KeyboardCalculator
import com.playfulnotes.myfirstpiano.core.music.KeyboardSpan
import com.playfulnotes.myfirstpiano.core.music.PlayMode
import com.playfulnotes.myfirstpiano.core.music.RhythmStyle
import com.playfulnotes.myfirstpiano.core.music.ScaleMode
import com.playfulnotes.myfirstpiano.core.music.SpeedTier
import com.playfulnotes.myfirstpiano.data.LocalSnapshot
import com.playfulnotes.myfirstpiano.fx.ParticleEngine
import com.playfulnotes.myfirstpiano.hardware.DisplayModeController
import com.playfulnotes.myfirstpiano.hardware.MotionState
import com.playfulnotes.myfirstpiano.i18n.LocalAppStrings
import com.playfulnotes.myfirstpiano.ui.ActiveSheet
import com.playfulnotes.myfirstpiano.ui.PianoStudioController
import com.playfulnotes.myfirstpiano.ui.components.DrumPadStrip
import com.playfulnotes.myfirstpiano.ui.components.InteractivePianoKeyboard
import com.playfulnotes.myfirstpiano.ui.components.LumiMascotCanvas
import com.playfulnotes.myfirstpiano.ui.components.StageBackdropCanvas
import com.playfulnotes.myfirstpiano.ui.components.WaterfallNotesOverlay
import com.playfulnotes.myfirstpiano.ui.components.paletteForTheme

@Composable
fun PianoPlayScreen(
  controller: PianoStudioController,
  snapshot: LocalSnapshot,
  motionState: MotionState,
  modifier: Modifier = Modifier
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val activity = context as? Activity
  val progress = snapshot.progress
  val settings = snapshot.settings
  val language = settings.resolveLanguage()
  val theme = progress.selectedTheme
  val isNightLike = paletteForTheme(theme).isNightLike

  // Apply Android Immersive Sticky Fullscreen directly from Play screen toggle
  LaunchedEffect(controller.isFullscreen) {
    DisplayModeController.applyFullscreen(activity, controller.isFullscreen)
  }
  DisposableEffect(Unit) {
    onDispose {
      DisplayModeController.applyFullscreen(activity, false)
    }
  }

  val particleEngine = remember { ParticleEngine() }
  var stageSize by remember { mutableStateOf(IntSize(1, 1)) }
  var frameTick by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    var last = 0L
    while (true) {
      withFrameNanos { now ->
        if (last != 0L) {
          val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
          frameTick = dt
        }
        last = now
      }
    }
  }

  // Trigger celebratory particles when song finishes
  LaunchedEffect(controller.songCompletionStars) {
    if (controller.songCompletionStars != null && stageSize.width > 10) {
      particleEngine.spawnCelebrationBurst(stageSize.width.toFloat(), stageSize.height.toFloat())
    }
  }

  var showRhythmDrawer by remember { mutableStateOf(false) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isTablet = maxWidth >= 760.dp || (maxWidth >= 600.dp && maxHeight >= 600.dp)
    val isCompactHeight = maxHeight < 480.dp

    // Choose optimal keyboard span automatically for Phone vs Tablet and active Song
    val preferredSpan = when {
      isTablet && !controller.isDuetMode -> KeyboardSpan.TWO_OCTAVES
      isTablet && controller.isDuetMode -> KeyboardSpan.ONE_AND_HALF
      controller.preferredPhoneKeys >= 11 -> KeyboardSpan.ONE_AND_HALF
      else -> KeyboardSpan.ONE_OCTAVE
    }

    val activeSong = controller.guidedState?.song ?: controller.waterfallState?.song
    val (resolvedSpan, resolvedShift) = if (activeSong != null) {
      KeyboardCalculator.spanForSong(activeSong, preferredSpan)
    } else {
      preferredSpan to controller.octaveShift
    }

    val keys = remember(resolvedSpan, resolvedShift) {
      KeyboardCalculator.buildKeys(resolvedSpan, resolvedShift)
    }

    val highlightedMidi: Int? = when (controller.playMode) {
      PlayMode.FOLLOW_LIGHT -> controller.guidedState?.targetNote?.midi
      PlayMode.ECHO_MAGIC -> controller.echoHighlightedMidi
      else -> null
    }

    // 1) Parallax Stage Background
    StageBackdropCanvas(
      theme = theme,
      motionState = if (settings.tiltParallaxEnabled) motionState else MotionState(),
      energyBoost = controller.energyBoost,
      onCelestialTap = controller::onCelestialTap,
      modifier = Modifier.fillMaxSize()
    )

    val safeModifier = if (controller.isFullscreen) {
      Modifier.fillMaxSize()
    } else {
      Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
    }

    Box(modifier = safeModifier) {
      if (controller.isDuetMode) {
        // === DUET MODE (2 Keyboards for Tablet or Landscape Play Together) ===
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (controller.isFullscreen) 10.dp else 14.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (!controller.isFullscreen) {
            DuetTopHud(
              controller = controller,
              onBack = controller::navigateHome
            )
          }

          // Top Player Keyboard (optionally rotated 180 deg for face-to-face play!)
          InteractivePianoKeyboard(
            keys = keys,
            labelStyle = settings.noteLabelStyle,
            showSymbols = settings.showNoteSymbols,
            highlightedMidi = null,
            isNightTheme = isNightLike,
            onKeyDown = { key, xNorm, yNorm ->
              controller.onKeyDown(key, isSecondDuetPlayer = true)
              particleEngine.spawnKeyBurst(
                x = stageSize.width * xNorm,
                y = stageSize.height * (0.22f + yNorm * 0.14f),
                color = Color(key.note.chromaColorHex),
                theme = theme,
                instrument = InstrumentId.XYLOPHONE
              )
            },
            onKeyUp = { key -> controller.onKeyUp(key, isSecondDuetPlayer = true) },
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .rotate(if (controller.duetFaceToFace) 180f else 0f)
          )

          // Center Mascot bridge
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            LumiMascotCanvas(
              mood = controller.mascotMood,
              accessory = progress.selectedAccessory,
              accentColor = Color(0xFFFFCA3A),
              sizeDp = if (isCompactHeight) 52.dp else 68.dp,
              onTap = controller::onMascotTap
            )
          }

          // Bottom Player Keyboard
          InteractivePianoKeyboard(
            keys = keys,
            labelStyle = settings.noteLabelStyle,
            showSymbols = settings.showNoteSymbols,
            highlightedMidi = null,
            isNightTheme = isNightLike,
            onKeyDown = { key, xNorm, yNorm ->
              controller.onKeyDown(key, isSecondDuetPlayer = false)
              particleEngine.spawnKeyBurst(
                x = stageSize.width * xNorm,
                y = stageSize.height * (0.65f + yNorm * 0.14f),
                color = Color(key.note.chromaColorHex),
                theme = theme,
                instrument = progress.selectedInstrument
              )
            },
            onKeyUp = { key -> controller.onKeyUp(key, isSecondDuetPlayer = false) },
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
          )
        }
      } else {
        // === STANDARD SOLO PLAY LAYOUT ===
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(
              horizontal = if (controller.isFullscreen) 6.dp else 12.dp,
              vertical = if (controller.isFullscreen) 4.dp else 8.dp
            )
        ) {
          // Top HUD (Hidden in Fullscreen Mode — Fullscreen toggle is right here outside Settings!)
          AnimatedVisibility(visible = !controller.isFullscreen, enter = fadeIn(), exit = fadeOut()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              PlayTopHudBar(
                controller = controller,
                snapshot = snapshot,
                isTablet = isTablet,
                showRhythmDrawer = showRhythmDrawer,
                onToggleRhythmDrawer = { showRhythmDrawer = !showRhythmDrawer }
              )

              // Quick Instrument Carousel Pill Strip (Free Play & Guided Modes)
              if (!isCompactHeight || controller.playMode == PlayMode.FREE_PLAY) {
                InstrumentSelectorStrip(
                  selected = progress.selectedInstrument,
                  unlocked = progress.unlockedInstruments,
                  onSelect = controller::selectInstrument,
                  onOpenWardrobe = { controller.activeSheet = ActiveSheet.WARDROBE }
                )
              }

              // Optional Rhythm & Percussion Drawer
              AnimatedVisibility(visible = showRhythmDrawer) {
                RhythmAndPadsBar(controller = controller)
              }
            }
          }

          // Stage Area (Mascot, Song Lyrics, Guided Progress, Waterfall Notes, Drum Pads)
          Box(
            modifier = Modifier
              .weight(if (isCompactHeight) 0.38f else 0.44f)
              .fillMaxWidth()
          ) {
            if (controller.playMode == PlayMode.WATERFALL && controller.waterfallState != null) {
              val wState = controller.waterfallState!!
              WaterfallNotesOverlay(
                waterfallState = wState,
                keys = keys,
                modifier = Modifier.fillMaxSize()
              )

              // Speed selector + Progress pill in top-left of stage
              Row(
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                SpeedTier.entries.forEach { tier ->
                  val selected = wState.speedTier == tier
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) Color(0xFFFFCA3A) else Color(0xAAFFFFFF),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { controller.setWaterfallSpeed(tier) }
                  ) {
                    Text(
                      text = strings.speedName(tier),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF2B2344),
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                }
              }

              // Hit quality popup badge
              controller.lastHitQuality?.let { q ->
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = Color(0xE6FFFDF8),
                  modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                ) {
                  Text(
                    text = "${strings.hitLabel(q)}  🔥 ${wState.combo}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Color(0xFF5E35B1),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                  )
                }
              }
            } else {
              // Mascot + Mode Status Banner / Lyrics
              Row(
                modifier = Modifier
                  .align(Alignment.Center)
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                LumiMascotCanvas(
                  mood = controller.mascotMood,
                  accessory = progress.selectedAccessory,
                  accentColor = Color(0xFFFFCA3A),
                  sizeDp = when {
                    isCompactHeight -> 86.dp
                    isTablet -> 148.dp
                    else -> 118.dp
                  },
                  onTap = controller::onMascotTap
                )

                Spacer(modifier = Modifier.width(12.dp))

                when (controller.playMode) {
                  PlayMode.FOLLOW_LIGHT -> {
                    val g = controller.guidedState
                    if (g != null) {
                      Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xDCFFFFFF)
                      ) {
                        Column(
                          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                          verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                          Text(
                            text = g.song.titleFor(language),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2B2344),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                          val lyric = g.targetNote?.syllableByLang?.get(language)
                          if (!lyric.isNullOrBlank()) {
                            Text(
                              text = "♪ $lyric",
                              fontSize = 20.sp,
                              fontWeight = FontWeight.Black,
                              color = Color(0xFF6A1B9A)
                            )
                          }
                          LinearProgressIndicator(
                            progress = { g.progressFraction },
                            modifier = Modifier
                              .width(170.dp)
                              .height(8.dp)
                              .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF52C46E),
                            trackColor = Color(0xFFE0D7F5)
                          )
                        }
                      }
                    }
                  }
                  PlayMode.ECHO_MAGIC -> {
                    val e = controller.echoState
                    if (e != null) {
                      Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xDCFFFFFF)
                      ) {
                        Column(
                          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                          horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                          Text(
                            text = "${strings.echoRoundLabel} ${e.level} • ⭐ ${e.score}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF5C4D7D)
                          )
                          Text(
                            text = when (e.phase) {
                              EchoPhase.LISTENING_TO_MASCOT -> strings.listenToLumi
                              EchoPhase.CHILD_TURN -> strings.yourTurn
                              EchoPhase.CELEBRATING_ROUND -> strings.echoGreat
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2B2344)
                          )
                        }
                      }
                    }
                  }
                  else -> {
                    if (controller.showDrumPads && !controller.isFullscreen) {
                      DrumPadStrip(onPercussionTap = controller::triggerPercussion)
                    }
                  }
                }
              }
            }
          }

          // Interactive Tactile Toybox Piano Keyboard
          InteractivePianoKeyboard(
            keys = keys,
            labelStyle = settings.noteLabelStyle,
            showSymbols = settings.showNoteSymbols,
            highlightedMidi = highlightedMidi,
            isNightTheme = isNightLike,
            onKeyDown = { key, xNorm, yNorm ->
              controller.onKeyDown(key)
              val keyboardTopPx = stageSize.height * 0.54f
              particleEngine.spawnKeyBurst(
                x = stageSize.width * xNorm,
                y = keyboardTopPx + (stageSize.height - keyboardTopPx) * yNorm * 0.55f,
                color = Color(key.note.chromaColorHex),
                theme = theme,
                instrument = progress.selectedInstrument
              )
            },
            onKeyUp = { key -> controller.onKeyUp(key) },
            modifier = Modifier
              .weight(if (isCompactHeight) 0.62f else 0.56f)
              .fillMaxWidth()
          )
        }
      }

      // Direct Exit Fullscreen Floating Pill (visible ONLY when in Immersive Fullscreen)
      if (controller.isFullscreen) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0x99201836),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(14.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { controller.toggleFullscreen() }
        ) {
          Text(
            text = "⤢ ${strings.fullscreenExit}",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
          )
        }
      }

      // Song Completion Celebration Overlay
      val earnedStars = controller.songCompletionStars
      if (earnedStars != null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88140C28)),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFFFFFBF4),
            modifier = Modifier.padding(24.dp)
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Text(
                text = "⭐".repeat(earnedStars) + "☆".repeat((3 - earnedStars).coerceAtLeast(0)),
                fontSize = 38.sp
              )
              Text(
                text = strings.songCompleteTitle,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2B2344)
              )
              Text(
                text = strings.songCompleteSub,
                fontSize = 15.sp,
                color = Color(0xFF5C507A)
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = controller::navigateHome,
                  shape = RoundedCornerShape(16.dp)
                ) {
                  Text(strings.homeButton)
                }
                OutlinedButton(
                  onClick = controller::replayCompletedSong,
                  shape = RoundedCornerShape(16.dp)
                ) {
                  Text(strings.playAgain)
                }
                Button(
                  onClick = controller::playNextSong,
                  shape = RoundedCornerShape(16.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F5AF0))
                ) {
                  Text(strings.nextSong)
                }
              }
            }
          }
        }
      }
    }

    // 2) Full-screen Stage Particle Overlay rendered cleanly ABOVE keys without blocking touch
    Canvas(modifier = Modifier.fillMaxSize().onSizeChanged { stageSize = it }) {
      val dt = frameTick
      particleEngine.stepAndDraw(this, dt)
    }
  }
}

@Composable
private fun PlayTopHudBar(
  controller: PianoStudioController,
  snapshot: LocalSnapshot,
  isTablet: Boolean,
  showRhythmDrawer: Boolean,
  onToggleRhythmDrawer: () -> Unit
) {
  val strings = LocalAppStrings.current
  val isFreeOrLullaby = controller.playMode == PlayMode.FREE_PLAY || controller.playMode == PlayMode.LULLABY_CALM
  val isPentatonic = snapshot.settings.scaleMode == ScaleMode.PENTATONIC_MAGIC

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Back Home
      HudChip(text = "🏠 ${strings.backLabel}", container = Color(0xDCFFFFFF)) {
        controller.navigateHome()
      }

      // Pentatonic Magic vs Real Piano toggle (Free Play / Lullaby)
      if (isFreeOrLullaby) {
        HudChip(
          text = if (isPentatonic) "✨ ${strings.pentatonicMagic}" else "🎹 ${strings.normalScale}",
          container = if (isPentatonic) Color(0xFFFFE082) else Color(0xDCFFFFFF)
        ) {
          controller.toggleScaleMode()
        }

        // Record / Stop button
        HudChip(
          text = if (controller.isRecording) "⏹ ${strings.recordStop}" else "⏺ ${strings.recordStart}",
          container = if (controller.isRecording) Color(0xFFFF5252) else Color(0xDCFFFFFF),
          textColor = if (controller.isRecording) Color.White else Color(0xFF2B2344)
        ) {
          controller.toggleRecording()
        }

        // Drum Pads & Rhythm Drawer Toggle
        HudChip(
          text = "🥁 ${strings.rhythmLabel}",
          container = if (showRhythmDrawer || controller.activeRhythm != RhythmStyle.NONE) Color(0xFF80DEEA) else Color(0xDCFFFFFF)
        ) {
          onToggleRhythmDrawer()
        }
      }

      // Phone key span & octave controls
      if (!isTablet && isFreeOrLullaby) {
        HudChip(
          text = "${strings.keysCountLabel}: ${controller.preferredPhoneKeys}",
          container = Color(0xDCFFFFFF)
        ) {
          controller.preferredPhoneKeys = if (controller.preferredPhoneKeys == 8) 11 else 8
        }
        HudChip(text = "◀", container = Color(0xDCFFFFFF)) {
          controller.octaveShift = (controller.octaveShift - 1).coerceIn(-1, 1)
        }
        HudChip(text = "▶", container = Color(0xDCFFFFFF)) {
          controller.octaveShift = (controller.octaveShift + 1).coerceIn(-1, 1)
        }
      }

      // Songs shortcut
      HudChip(text = "🎵 ${strings.songsTitle}", container = Color(0xDCFFFFFF)) {
        controller.activeSheet = ActiveSheet.SONGBOOK
      }
    }

    // DIRECT FULLSCREEN BUTTON pinned on far right (always visible without scrolling, OUTSIDE Settings!)
    HudChip(
      text = if (isTablet) "⛶ ${strings.fullscreenEnter}" else "⛶",
      container = Color(0xFF6C4CE0),
      textColor = Color.White,
      semanticsLabel = strings.fullscreenEnter
    ) {
      controller.toggleFullscreen()
    }
  }
}

@Composable
private fun DuetTopHud(
  controller: PianoStudioController,
  onBack: () -> Unit
) {
  val strings = LocalAppStrings.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    HudChip(text = "🏠 ${strings.backLabel}", container = Color(0xDCFFFFFF), onClick = onBack)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      HudChip(
        text = "🔄 ${strings.duetFlipLabel}",
        container = if (controller.duetFaceToFace) Color(0xFFFFE082) else Color(0xDCFFFFFF)
      ) {
        controller.duetFaceToFace = !controller.duetFaceToFace
      }
      HudChip(
        text = "⛶ ${strings.fullscreenEnter}",
        container = Color(0xFF6C4CE0),
        textColor = Color.White
      ) {
        controller.toggleFullscreen()
      }
    }
  }
}

@Composable
private fun InstrumentSelectorStrip(
  selected: InstrumentId,
  unlocked: Set<InstrumentId>,
  onSelect: (InstrumentId) -> Unit,
  onOpenWardrobe: () -> Unit
) {
  val strings = LocalAppStrings.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    InstrumentId.entries.forEach { inst ->
      val isUnlocked = inst in unlocked
      val isSelected = inst == selected
      val emoji = instrumentEmoji(inst)
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
          isSelected -> Color(0xFFFFCA3A)
          isUnlocked -> Color(0xCCFFFFFF)
          else -> Color(0x77FFFFFF)
        },
        modifier = Modifier
          .clip(RoundedCornerShape(18.dp))
          .clickable {
            if (isUnlocked) onSelect(inst) else onOpenWardrobe()
          }
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(text = emoji, fontSize = 15.sp)
          Text(
            text = strings.instrumentName(inst),
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = Color(0xFF2B2344)
          )
          if (!isUnlocked) {
            Text(text = "⭐${inst.starCost}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7B4A00))
          }
        }
      }
    }
  }
}

@Composable
private fun RhythmAndPadsBar(controller: PianoStudioController) {
  val strings = LocalAppStrings.current
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color(0xDCFFFFFF),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      HudChip(
        text = if (controller.showDrumPads) "🥁 Pads ✓" else "🥁 Pads",
        container = if (controller.showDrumPads) Color(0xFFFFCA3A) else Color(0xFFF0EBF9)
      ) {
        controller.showDrumPads = !controller.showDrumPads
      }
      RhythmStyle.entries.forEach { style ->
        val active = controller.activeRhythm == style
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (active) Color(0xFF52C46E) else Color(0xFFF0EBF9),
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { controller.toggleRhythm(style) }
        ) {
          Text(
            text = strings.rhythmName(style),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else Color(0xFF2B2344),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }
      }
      if (controller.activeRhythm != RhythmStyle.NONE) {
        HudChip(text = "🐢", container = Color(0xFFF0EBF9)) {
          controller.adjustRhythmTempo(controller.rhythmBpm - 12)
        }
        Text(
          text = "${controller.rhythmBpm} BPM",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF2B2344)
        )
        HudChip(text = "🐇", container = Color(0xFFF0EBF9)) {
          controller.adjustRhythmTempo(controller.rhythmBpm + 12)
        }
      }
    }
  }
}

@Composable
private fun HudChip(
  text: String,
  container: Color,
  textColor: Color = Color(0xFF2B2344),
  semanticsLabel: String? = null,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = container,
    modifier = Modifier
      .clip(RoundedCornerShape(18.dp))
      .then(
        if (semanticsLabel != null) {
          Modifier.semantics { contentDescription = semanticsLabel }
        } else {
          Modifier
        }
      )
      .clickable(onClick = onClick)
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    )
  }
}

fun instrumentEmoji(id: InstrumentId): String = when (id) {
  InstrumentId.GRAND_PIANO -> "🎹"
  InstrumentId.MUSIC_BOX -> "🎵"
  InstrumentId.XYLOPHONE -> "🪵"
  InstrumentId.FLUTE -> "🪈"
  InstrumentId.UKULELE -> "🎸"
  InstrumentId.SPACE_SYNTH -> "🛸"
  InstrumentId.TRUMPET -> "🎺"
  InstrumentId.MAGIC_BELL -> "🔔"
  InstrumentId.CAT_PIANO -> "🐱"
  InstrumentId.FROG_PIANO -> "🐸"
  InstrumentId.DUCK_PIANO -> "🦆"
  InstrumentId.BUBBLE_POP -> "🫧"
}
