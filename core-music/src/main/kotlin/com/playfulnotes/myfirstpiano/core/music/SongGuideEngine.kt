package com.playfulnotes.myfirstpiano.core.music

import kotlin.math.abs
import kotlinx.serialization.Serializable

enum class PlayMode {
  FREE_PLAY,
  FOLLOW_LIGHT,
  WATERFALL,
  ECHO_MAGIC,
  LULLABY_CALM
}

enum class SpeedTier(val multiplier: Float) {
  TURTLE(0.65f),
  BUNNY(1.0f),
  ROCKET(1.35f)
}

enum class HitQuality {
  PERFECT,
  GOOD,
  NICE
}

data class GuidedPlayState(
  val song: SongDefinition,
  val currentStepIndex: Int = 0,
  val mistakesCount: Int = 0,
  val combo: Int = 0,
  val completed: Boolean = false
) {
  val targetNote: SongNoteEvent?
    get() = song.notes.getOrNull(currentStepIndex)

  val progressFraction: Float
    get() = if (song.notes.isEmpty()) 1f else currentStepIndex.toFloat() / song.notes.size.toFloat()

  fun earnedStars(): Int = when {
    !completed -> 0
    mistakesCount <= 2 -> 3
    mistakesCount <= 7 -> 2
    else -> 1
  }
}

object GuidedPlayEngine {
  fun onNotePlayed(state: GuidedPlayState, playedMidi: Int): Pair<GuidedPlayState, Boolean> {
    if (state.completed) return state to false
    val target = state.targetNote ?: return state.copy(completed = true) to false
    return if (playedMidi == target.midi) {
      val nextIdx = state.currentStepIndex + 1
      val isDone = nextIdx >= state.song.notes.size
      state.copy(
        currentStepIndex = nextIdx,
        combo = state.combo + 1,
        completed = isDone
      ) to true
    } else {
      state.copy(
        mistakesCount = state.mistakesCount + 1,
        combo = 0
      ) to false
    }
  }
}

data class WaterfallNote(
  val index: Int,
  val midi: Int,
  val startBeat: Float,
  val durationBeats: Float,
  val hit: Boolean = false,
  val missed: Boolean = false
)

data class WaterfallState(
  val song: SongDefinition,
  val notes: List<WaterfallNote>,
  val currentBeat: Float = -2.2f, // Lead-in beats before first note reaches bottom line
  val speedTier: SpeedTier = SpeedTier.BUNNY,
  val combo: Int = 0,
  val perfectHits: Int = 0,
  val goodHits: Int = 0,
  val totalNotes: Int = notes.size,
  val completed: Boolean = false,
  val lastHitQuality: HitQuality? = null
) {
  val progressFraction: Float
    get() {
      val totalBeats = (notes.maxOfOrNull { it.startBeat + it.durationBeats } ?: 1f).coerceAtLeast(1f)
      return (currentBeat / totalBeats).coerceIn(0f, 1f)
    }

  fun earnedStars(): Int {
    if (!completed || totalNotes == 0) return 0
    val ratio = (perfectHits + goodHits * 0.7f) / totalNotes.toFloat()
    return when {
      ratio >= 0.75f -> 3
      ratio >= 0.45f -> 2
      else -> 1
    }
  }
}

object WaterfallEngine {
  fun create(song: SongDefinition, speedTier: SpeedTier = SpeedTier.BUNNY): WaterfallState {
    var cursor = 0f
    val list = song.notes.mapIndexed { idx, event ->
      val item = WaterfallNote(
        index = idx,
        midi = event.midi,
        startBeat = cursor,
        durationBeats = event.durationBeats
      )
      cursor += event.durationBeats
      item
    }
    return WaterfallState(
      song = song,
      notes = list,
      speedTier = speedTier
    )
  }

  fun advance(state: WaterfallState, deltaMs: Long): WaterfallState {
    if (state.completed || deltaMs <= 0L) return state
    val beatsPerSecond = (state.song.defaultBpm * state.speedTier.multiplier) / 60f
    val nextBeat = state.currentBeat + beatsPerSecond * (deltaMs / 1000f)
    val missWindow = 0.85f
    var updatedCombo = state.combo
    val updatedNotes = state.notes.map { note ->
      if (!note.hit && !note.missed && nextBeat - note.startBeat > missWindow) {
        updatedCombo = 0
        note.copy(missed = true)
      } else {
        note
      }
    }
    val lastEnd = (updatedNotes.maxOfOrNull { it.startBeat + it.durationBeats } ?: 0f) + 1.0f
    return state.copy(
      notes = updatedNotes,
      currentBeat = nextBeat,
      combo = updatedCombo,
      completed = nextBeat >= lastEnd
    )
  }

  fun onNotePressed(state: WaterfallState, midi: Int): Pair<WaterfallState, HitQuality?> {
    if (state.completed) return state to null
    val hitWindow = 0.85f
    val candidate = state.notes
      .filter { !it.hit && !it.missed && it.midi == midi && abs(it.startBeat - state.currentBeat) <= hitWindow }
      .minByOrNull { abs(it.startBeat - state.currentBeat) }
      ?: return state to null

    val dist = abs(candidate.startBeat - state.currentBeat)
    val quality = when {
      dist <= 0.28f -> HitQuality.PERFECT
      dist <= 0.56f -> HitQuality.GOOD
      else -> HitQuality.NICE
    }
    val updatedNotes = state.notes.map {
      if (it.index == candidate.index) it.copy(hit = true) else it
    }
    return state.copy(
      notes = updatedNotes,
      combo = state.combo + 1,
      perfectHits = state.perfectHits + if (quality == HitQuality.PERFECT) 1 else 0,
      goodHits = state.goodHits + if (quality != HitQuality.PERFECT) 1 else 0,
      lastHitQuality = quality
    ) to quality
  }
}

enum class EchoPhase {
  LISTENING_TO_MASCOT,
  CHILD_TURN,
  CELEBRATING_ROUND
}

data class EchoGameState(
  val level: Int = 1,
  val sequenceMidis: List<Int> = emptyList(),
  val inputIndex: Int = 0,
  val phase: EchoPhase = EchoPhase.LISTENING_TO_MASCOT,
  val score: Int = 0
)

object EchoMemoryEngine {
  private val friendlyMidis = listOf(60, 62, 64, 65, 67, 69, 71, 72)

  fun startRound(level: Int, seedRandom: (Int) -> Int): EchoGameState {
    val length = (2 + level - 1).coerceIn(2, 6)
    val seq = List(length) { friendlyMidis[seedRandom(friendlyMidis.size)] }
    return EchoGameState(
      level = level,
      sequenceMidis = seq,
      inputIndex = 0,
      phase = EchoPhase.LISTENING_TO_MASCOT
    )
  }

  fun onChildNote(state: EchoGameState, midi: Int): Pair<EchoGameState, Boolean> {
    if (state.phase != EchoPhase.CHILD_TURN) return state to false
    val expected = state.sequenceMidis.getOrNull(state.inputIndex) ?: return state to false
    return if (midi == expected) {
      val nextIdx = state.inputIndex + 1
      if (nextIdx >= state.sequenceMidis.size) {
        state.copy(
          inputIndex = nextIdx,
          phase = EchoPhase.CELEBRATING_ROUND,
          score = state.score + state.level
        ) to true
      } else {
        state.copy(inputIndex = nextIdx) to true
      }
    } else {
      state.copy(inputIndex = 0) to false
    }
  }
}

@Serializable
data class RecordedNote(
  val midi: Int,
  val offsetMs: Long,
  val instrument: InstrumentId
)

@Serializable
data class RecordedMelody(
  val id: String,
  val createdAtEpochMs: Long,
  val iconIndex: Int,
  val notes: List<RecordedNote>
)
