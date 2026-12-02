package com.playfulnotes.myfirstpiano.ui

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.playfulnotes.myfirstpiano.audio.AudioSynthesizerPort
import com.playfulnotes.myfirstpiano.audio.LowLatencyAudioEngine
import com.playfulnotes.myfirstpiano.core.gamification.GamificationEngine
import com.playfulnotes.myfirstpiano.core.gamification.MascotAccessoryId
import com.playfulnotes.myfirstpiano.core.gamification.MascotMood
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.core.music.AppLanguage
import com.playfulnotes.myfirstpiano.core.music.ChimeType
import com.playfulnotes.myfirstpiano.core.music.EchoGameState
import com.playfulnotes.myfirstpiano.core.music.EchoMemoryEngine
import com.playfulnotes.myfirstpiano.core.music.EchoPhase
import com.playfulnotes.myfirstpiano.core.music.GuidedPlayEngine
import com.playfulnotes.myfirstpiano.core.music.GuidedPlayState
import com.playfulnotes.myfirstpiano.core.music.HitQuality
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.NoteLabelStyle
import com.playfulnotes.myfirstpiano.core.music.PercussionHit
import com.playfulnotes.myfirstpiano.core.music.PianoKeySpec
import com.playfulnotes.myfirstpiano.core.music.PianoPitchMath
import com.playfulnotes.myfirstpiano.core.music.PlayMode
import com.playfulnotes.myfirstpiano.core.music.RecordedMelody
import com.playfulnotes.myfirstpiano.core.music.RecordedNote
import com.playfulnotes.myfirstpiano.core.music.RhythmStyle
import com.playfulnotes.myfirstpiano.core.music.ScaleMode
import com.playfulnotes.myfirstpiano.core.music.SongCatalog
import com.playfulnotes.myfirstpiano.core.music.SongDefinition
import com.playfulnotes.myfirstpiano.core.music.SpeedTier
import com.playfulnotes.myfirstpiano.core.music.WaterfallEngine
import com.playfulnotes.myfirstpiano.core.music.WaterfallState
import com.playfulnotes.myfirstpiano.data.LocalProgressRepository
import com.playfulnotes.myfirstpiano.data.ProgressRepository
import com.playfulnotes.myfirstpiano.hardware.HapticsController
import com.playfulnotes.myfirstpiano.hardware.MotionSensorController
import com.playfulnotes.myfirstpiano.hardware.MotionState
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class ActiveDestination {
  HOME,
  PLAY
}

enum class ActiveSheet {
  NONE,
  SONGBOOK,
  WARDROBE,
  RECORDINGS,
  PARENT_SPACE
}

@Stable
class PianoStudioController(context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  val repository: ProgressRepository = LocalProgressRepository(context)
  val audio: AudioSynthesizerPort = LowLatencyAudioEngine(context)
  val haptics = HapticsController(context)
  val sensors = MotionSensorController(context) {
    scope.launch { onDeviceShaken() }
  }

  val snapshotFlow = repository.snapshot
  val motionFlow: StateFlow<MotionState> = sensors.motionState

  var destination by mutableStateOf(ActiveDestination.HOME)
  var activeSheet by mutableStateOf(ActiveSheet.NONE)
  var showParentalGate by mutableStateOf(false)

  var playMode by mutableStateOf(PlayMode.FREE_PLAY)
  var isDuetMode by mutableStateOf(false)
  var duetFaceToFace by mutableStateOf(true)
  var isFullscreen by mutableStateOf(false)
  var octaveShift by mutableIntStateOf(0)
  var preferredPhoneKeys by mutableIntStateOf(8) // 8 or 11

  var activeRhythm by mutableStateOf(RhythmStyle.NONE)
  var rhythmBpm by mutableIntStateOf(102)
  var showDrumPads by mutableStateOf(false)

  var guidedState by mutableStateOf<GuidedPlayState?>(null)
  var waterfallState by mutableStateOf<WaterfallState?>(null)
  var echoState by mutableStateOf<EchoGameState?>(null)
  var echoHighlightedMidi by mutableStateOf<Int?>(null)
  var lastHitQuality by mutableStateOf<HitQuality?>(null)
  var songCompletionStars by mutableStateOf<Int?>(null)
  var lastCompletedSong by mutableStateOf<SongDefinition?>(null)

  var isRecording by mutableStateOf(false)
  private var recordingStartMs = 0L
  private val recordedBuffer = mutableListOf<RecordedNote>()
  var playingMelodyId by mutableStateOf<String?>(null)

  var mascotMood by mutableStateOf(MascotMood.IDLE)
  var energyBoost by mutableFloatStateOf(0f)

  private var echoJob: Job? = null
  private var playbackJob: Job? = null
  private var moodResetJob: Job? = null
  private var waterfallJob: Job? = null
  private var tiltModulationJob: Job? = null

  private val activePlayingNotes = mutableMapOf<Int, Int>() // keyId -> playedMidi

  fun onAppResume() {
    val snap = repository.snapshot.value
    audio.start()
    audio.setInstrument(snap.progress.selectedInstrument)
    audio.setMasterVolume(snap.settings.masterVolume)
    haptics.enabled = snap.settings.hapticsEnabled
    sensors.tiltEnabled = snap.settings.tiltParallaxEnabled || snap.settings.tiltAudioModulationEnabled
    sensors.shakeEnabled = snap.settings.shakeMaracaEnabled
    sensors.start()

    tiltModulationJob?.cancel()
    tiltModulationJob = scope.launch {
      motionFlow.collect { motion ->
        val s = repository.snapshot.value.settings
        if (s.tiltAudioModulationEnabled) {
          audio.setTiltModulation(
            pitchBendSemitones = motion.tiltY * 0.16f,
            stereoPanBias = motion.tiltX * 0.22f
          )
        } else {
          audio.setTiltModulation(0f, 0f)
        }
        energyBoost = (energyBoost - 0.04f).coerceAtLeast(0f)
      }
    }
  }

  fun onAppPause() {
    tiltModulationJob?.cancel()
    waterfallJob?.cancel()
    echoJob?.cancel()
    playbackJob?.cancel()
    audio.stopRhythm()
    activeRhythm = RhythmStyle.NONE
    audio.allNotesOff()
    audio.stop()
    sensors.stop()
  }

  fun enterFreePlay(duet: Boolean = false) {
    stopAllGameLoops()
    playMode = PlayMode.FREE_PLAY
    isDuetMode = duet
    destination = ActiveDestination.PLAY
    mascotMood = MascotMood.HAPPY
  }

  fun enterLullabyMode() {
    stopAllGameLoops()
    playMode = PlayMode.LULLABY_CALM
    isDuetMode = false
    repository.updateProgress {
      it.copy(
        selectedTheme = StageThemeId.LULLABY_NIGHT,
        selectedInstrument = InstrumentId.MUSIC_BOX
      )
    }
    audio.setInstrument(InstrumentId.MUSIC_BOX)
    destination = ActiveDestination.PLAY
    mascotMood = MascotMood.SLEEPY
  }

  fun startGuidedSong(song: SongDefinition, mode: PlayMode) {
    stopAllGameLoops()
    isDuetMode = false
    playMode = mode
    songCompletionStars = null
    lastCompletedSong = null
    lastHitQuality = null
    val curProg = repository.snapshot.value.progress
    if (song.recommendedInstrument in curProg.unlockedInstruments) {
      selectInstrument(song.recommendedInstrument)
    }
    if (mode == PlayMode.FOLLOW_LIGHT) {
      guidedState = GuidedPlayState(song)
      destination = ActiveDestination.PLAY
      mascotMood = MascotMood.HAPPY
    } else if (mode == PlayMode.WATERFALL) {
      waterfallState = WaterfallEngine.create(song, SpeedTier.BUNNY)
      destination = ActiveDestination.PLAY
      mascotMood = MascotMood.DANCING
      startWaterfallTicker()
    }
  }

  fun startEchoMagic() {
    stopAllGameLoops()
    isDuetMode = false
    playMode = PlayMode.ECHO_MAGIC
    destination = ActiveDestination.PLAY
    launchEchoRound(level = 1, currentScore = 0)
  }

  private fun launchEchoRound(level: Int, currentScore: Int) {
    echoJob?.cancel()
    val state = EchoMemoryEngine.startRound(level) { bound -> Random.nextInt(bound) }
      .copy(score = currentScore)
    echoState = state
    echoJob = scope.launch {
      mascotMood = MascotMood.DANCING
      delay(450L)
      for (midi in state.sequenceMidis) {
        echoHighlightedMidi = midi
        audio.noteOn(midi, 0.85f)
        delay(420L)
        audio.noteOff(midi)
        echoHighlightedMidi = null
        delay(170L)
      }
      echoState = echoState?.copy(phase = EchoPhase.CHILD_TURN)
      mascotMood = MascotMood.HAPPY
    }
  }

  private fun startWaterfallTicker() {
    waterfallJob?.cancel()
    waterfallJob = scope.launch {
      var lastMs = System.currentTimeMillis()
      while (playMode == PlayMode.WATERFALL && destination == ActiveDestination.PLAY) {
        delay(16L)
        val now = System.currentTimeMillis()
        val dt = (now - lastMs).coerceIn(1L, 50L)
        lastMs = now
        val cur = waterfallState ?: break
        val prevBeat = cur.currentBeat
        val next = WaterfallEngine.advance(cur, dt)
        waterfallState = next

        // Trigger gentle chord accompaniment as beats cross song chord events
        for (n in next.notes) {
          if (n.startBeat > prevBeat && n.startBeat <= next.currentBeat) {
            val songEvent = cur.song.notes.getOrNull(n.index)
            if (songEvent != null && songEvent.chordMidis.isNotEmpty()) {
              audio.playAccompanimentChord(songEvent.chordMidis)
            }
          }
        }

        if (next.completed && songCompletionStars == null) {
          onSongFinished(next.song, next.earnedStars())
          break
        }
      }
    }
  }

  fun setWaterfallSpeed(tier: SpeedTier) {
    waterfallState = waterfallState?.copy(speedTier = tier)
  }

  fun onKeyDown(key: PianoKeySpec, isSecondDuetPlayer: Boolean = false) {
    val snap = repository.snapshot.value
    val isPentatonic = (playMode == PlayMode.FREE_PLAY || playMode == PlayMode.LULLABY_CALM) &&
      snap.settings.scaleMode == ScaleMode.PENTATONIC_MAGIC
    val playedMidi = if (isPentatonic) PianoPitchMath.mapToPentatonicMagic(key.note.midi) else key.note.midi

    activePlayingNotes[key.id + if (isSecondDuetPlayer) 10_000 else 0] = playedMidi

    val instOverride = if (isSecondDuetPlayer) InstrumentId.XYLOPHONE else null
    audio.noteOn(playedMidi, 0.88f, instOverride)

    if (key.isBlack) haptics.blackKeyTap() else haptics.whiteKeyTap()

    energyBoost = 1f
    pulseMascotDancing()

    if (isRecording) {
      recordedBuffer.add(
        RecordedNote(
          midi = playedMidi,
          offsetMs = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L),
          instrument = snap.progress.selectedInstrument
        )
      )
    }

    // Gamification note counter
    val reward = GamificationEngine.recordNotePlayed(snap.progress, snap.progress.selectedInstrument)
    repository.updateProgress { reward.updatedProgress }
    if (reward.starsJustEarned > 0) {
      audio.triggerUiChime(ChimeType.STAR_EARNED)
    }

    // Mode-specific evaluation
    when (playMode) {
      PlayMode.FOLLOW_LIGHT -> {
        val g = guidedState ?: return
        val targetEvent = g.targetNote
        val (nextG, matched) = GuidedPlayEngine.onNotePlayed(g, key.note.midi)
        guidedState = nextG
        if (matched) {
          if (targetEvent != null && targetEvent.chordMidis.isNotEmpty()) {
            audio.playAccompanimentChord(targetEvent.chordMidis)
          }
          if (nextG.completed) {
            onSongFinished(nextG.song, nextG.earnedStars())
          }
        }
      }
      PlayMode.WATERFALL -> {
        val w = waterfallState ?: return
        val (nextW, quality) = WaterfallEngine.onNotePressed(w, key.note.midi)
        waterfallState = nextW
        if (quality != null) {
          lastHitQuality = quality
        }
      }
      PlayMode.ECHO_MAGIC -> {
        val e = echoState ?: return
        val (nextE, ok) = EchoMemoryEngine.onChildNote(e, key.note.midi)
        echoState = nextE
        if (ok && nextE.phase == EchoPhase.CELEBRATING_ROUND) {
          audio.triggerUiChime(ChimeType.STAR_EARNED)
          haptics.celebrate()
          repository.updateProgress { it.copy(stars = it.stars + 1) }
          scope.launch {
            mascotMood = MascotMood.CHEERING
            delay(1100L)
            if (playMode == PlayMode.ECHO_MAGIC) {
              launchEchoRound(level = (nextE.level + 1).coerceAtMost(5), currentScore = nextE.score)
            }
          }
        }
      }
      else -> Unit
    }
  }

  fun onKeyUp(key: PianoKeySpec, isSecondDuetPlayer: Boolean = false) {
    val mapKey = key.id + if (isSecondDuetPlayer) 10_000 else 0
    val playedMidi = activePlayingNotes.remove(mapKey) ?: key.note.midi
    audio.noteOff(playedMidi)
  }

  private fun onSongFinished(song: SongDefinition, stars: Int) {
    audio.triggerUiChime(ChimeType.SONG_COMPLETE)
    haptics.celebrate()
    mascotMood = MascotMood.CHEERING
    songCompletionStars = stars
    lastCompletedSong = song
    val reward = GamificationEngine.recordSongCompleted(
      progress = repository.snapshot.value.progress,
      songId = song.id,
      starsEarned = stars
    )
    repository.updateProgress { reward.updatedProgress }
  }

  fun replayCompletedSong() {
    val song = lastCompletedSong ?: return
    val mode = if (playMode == PlayMode.WATERFALL) PlayMode.WATERFALL else PlayMode.FOLLOW_LIGHT
    startGuidedSong(song, mode)
  }

  fun playNextSong() {
    val cur = lastCompletedSong ?: return
    val list = SongCatalog.allSongs
    val idx = list.indexOfFirst { it.id == cur.id }
    val next = list[(idx + 1) % list.size]
    val mode = if (playMode == PlayMode.WATERFALL) PlayMode.WATERFALL else PlayMode.FOLLOW_LIGHT
    startGuidedSong(next, mode)
  }

  fun navigateHome() {
    stopAllGameLoops()
    isFullscreen = false
    destination = ActiveDestination.HOME
    mascotMood = MascotMood.IDLE
  }

  fun toggleFullscreen() {
    haptics.uiTick()
    isFullscreen = !isFullscreen
  }

  fun toggleScaleMode() {
    haptics.uiTick()
    repository.updateSettings {
      val next = if (it.scaleMode == ScaleMode.STANDARD) ScaleMode.PENTATONIC_MAGIC else ScaleMode.STANDARD
      it.copy(scaleMode = next)
    }
  }

  fun selectInstrument(id: InstrumentId) {
    val cur = repository.snapshot.value.progress
    val (updated, ok) = GamificationEngine.unlockOrSelectInstrument(cur, id)
    if (ok) {
      haptics.uiTick()
      repository.updateProgress { updated }
      audio.setInstrument(id)
    }
  }

  fun selectTheme(id: StageThemeId) {
    val cur = repository.snapshot.value.progress
    val (updated, ok) = GamificationEngine.unlockOrSelectTheme(cur, id)
    if (ok) {
      haptics.uiTick()
      audio.triggerUiChime(ChimeType.SPARKLE_UP)
      repository.updateProgress { updated }
    }
  }

  fun selectAccessory(id: MascotAccessoryId) {
    val cur = repository.snapshot.value.progress
    val (updated, ok) = GamificationEngine.unlockOrSelectAccessory(cur, id)
    if (ok) {
      haptics.uiTick()
      audio.triggerUiChime(ChimeType.SPARKLE_UP)
      repository.updateProgress { updated }
    }
  }

  fun toggleRhythm(style: RhythmStyle) {
    haptics.uiTick()
    if (activeRhythm == style || style == RhythmStyle.NONE) {
      activeRhythm = RhythmStyle.NONE
      audio.stopRhythm()
    } else {
      activeRhythm = style
      rhythmBpm = style.defaultBpm
      audio.startRhythm(style, rhythmBpm)
    }
  }

  fun adjustRhythmTempo(newBpm: Int) {
    rhythmBpm = newBpm.coerceIn(60, 145)
    if (activeRhythm != RhythmStyle.NONE) {
      audio.setRhythmTempo(rhythmBpm)
    }
  }

  fun triggerPercussion(hit: PercussionHit) {
    haptics.blackKeyTap()
    audio.triggerPercussion(hit, 0.90f)
    energyBoost = 0.85f
    pulseMascotDancing()
  }

  fun toggleRecording() {
    haptics.uiTick()
    if (!isRecording) {
      recordedBuffer.clear()
      recordingStartMs = System.currentTimeMillis()
      isRecording = true
    } else {
      isRecording = false
      if (recordedBuffer.isNotEmpty()) {
        val melody = RecordedMelody(
          id = UUID.randomUUID().toString(),
          createdAtEpochMs = System.currentTimeMillis(),
          iconIndex = Random.nextInt(5),
          notes = recordedBuffer.toList()
        )
        repository.saveRecording(melody)
        audio.triggerUiChime(ChimeType.STAR_EARNED)
      }
    }
  }

  fun playRecordedMelody(melody: RecordedMelody) {
    playbackJob?.cancel()
    if (playingMelodyId == melody.id) {
      playingMelodyId = null
      audio.allNotesOff()
      return
    }
    playingMelodyId = melody.id
    playbackJob = scope.launch {
      var prevOffset = 0L
      for (n in melody.notes) {
        val wait = (n.offsetMs - prevOffset).coerceIn(0L, 2500L)
        if (wait > 0L) delay(wait)
        prevOffset = n.offsetMs
        audio.noteOn(n.midi, 0.85f, n.instrument)
        delay(240L)
        audio.noteOff(n.midi)
      }
      playingMelodyId = null
    }
  }

  fun onCelestialTap() {
    haptics.uiTick()
    audio.triggerUiChime(ChimeType.SPARKLE_UP)
    val curTheme = repository.snapshot.value.progress.selectedTheme
    val target = if (curTheme == StageThemeId.LULLABY_NIGHT) {
      StageThemeId.ENCHANTED_FOREST
    } else {
      StageThemeId.LULLABY_NIGHT
    }
    repository.updateProgress { it.copy(selectedTheme = target) }
    if (target == StageThemeId.LULLABY_NIGHT) {
      mascotMood = MascotMood.SLEEPY
    } else {
      pulseMascotDancing()
    }
  }

  fun onMascotTap() {
    haptics.uiTick()
    audio.triggerUiChime(ChimeType.GIGGLE_BOOP)
    mascotMood = MascotMood.GIGGLING
    moodResetJob?.cancel()
    moodResetJob = scope.launch {
      delay(900L)
      mascotMood = if (playMode == PlayMode.LULLABY_CALM) MascotMood.SLEEPY else MascotMood.IDLE
    }
  }

  private fun onDeviceShaken() {
    if (!repository.snapshot.value.settings.shakeMaracaEnabled) return
    if (destination != ActiveDestination.PLAY) return
    haptics.maracaShake()
    audio.triggerUiChime(ChimeType.MARACA_SHAKE)
    energyBoost = 0.75f
    pulseMascotDancing()
  }

  private fun pulseMascotDancing() {
    if (playMode == PlayMode.LULLABY_CALM) return
    mascotMood = MascotMood.DANCING
    moodResetJob?.cancel()
    moodResetJob = scope.launch {
      delay(700L)
      mascotMood = if (playMode == PlayMode.LULLABY_CALM) MascotMood.SLEEPY else MascotMood.IDLE
    }
  }

  private fun stopAllGameLoops() {
    waterfallJob?.cancel()
    echoJob?.cancel()
    playbackJob?.cancel()
    isRecording = false
    playingMelodyId = null
    guidedState = null
    waterfallState = null
    echoState = null
    echoHighlightedMidi = null
    songCompletionStars = null
    lastHitQuality = null
    audio.allNotesOff()
  }

  fun setLanguage(language: AppLanguage) {
    repository.updateSettings { it.copy(selectedLanguageCode = language.code) }
  }

  fun setNoteLabelStyle(style: NoteLabelStyle) {
    repository.updateSettings {
      it.copy(
        noteLabelStyle = style,
        showNoteSymbols = style != NoteLabelStyle.HIDDEN
      )
    }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    haptics.enabled = enabled
    repository.updateSettings { it.copy(hapticsEnabled = enabled) }
  }

  fun setTiltParallaxEnabled(enabled: Boolean) {
    repository.updateSettings { s ->
      sensors.tiltEnabled = enabled || s.tiltAudioModulationEnabled
      s.copy(tiltParallaxEnabled = enabled)
    }
  }

  fun setTiltModulationEnabled(enabled: Boolean) {
    repository.updateSettings { s ->
      sensors.tiltEnabled = s.tiltParallaxEnabled || enabled
      s.copy(tiltAudioModulationEnabled = enabled)
    }
  }

  fun setShakeMaracaEnabled(enabled: Boolean) {
    sensors.shakeEnabled = enabled
    repository.updateSettings { it.copy(shakeMaracaEnabled = enabled) }
  }

  fun setMasterVolume(volume: Float) {
    audio.setMasterVolume(volume)
    repository.updateSettings { it.copy(masterVolume = volume) }
  }
}
