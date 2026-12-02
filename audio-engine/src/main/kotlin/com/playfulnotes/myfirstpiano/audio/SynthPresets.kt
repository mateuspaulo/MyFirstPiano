package com.playfulnotes.myfirstpiano.audio

import com.playfulnotes.myfirstpiano.core.music.InstrumentId

internal enum class SynthFamily {
  HAMMER_PIANO,
  MUSIC_BOX_BELL,
  WOOD_MALLET,
  BREATH_FLUTE,
  PLUCK_STRING,
  DETUNED_PAD,
  BRASS_HORN,
  CAT_MEOW,
  FROG_RIBBIT,
  DUCK_QUACK,
  WATER_BUBBLE
}

internal data class SynthPreset(
  val family: SynthFamily,
  val attackSec: Float,
  val decaySec: Float,
  val sustainLevel: Float,
  val releaseSec: Float,
  val brightness: Float,
  val reverbSend: Float,
  val gain: Float
)

internal object SynthPresets {
  private val presets = mapOf(
    InstrumentId.GRAND_PIANO to SynthPreset(
      family = SynthFamily.HAMMER_PIANO,
      attackSec = 0.005f,
      decaySec = 1.35f,
      sustainLevel = 0.14f,
      releaseSec = 0.28f,
      brightness = 0.72f,
      reverbSend = 0.20f,
      gain = 0.62f
    ),
    InstrumentId.MUSIC_BOX to SynthPreset(
      family = SynthFamily.MUSIC_BOX_BELL,
      attackSec = 0.002f,
      decaySec = 0.95f,
      sustainLevel = 0.04f,
      releaseSec = 0.35f,
      brightness = 0.85f,
      reverbSend = 0.32f,
      gain = 0.50f
    ),
    InstrumentId.XYLOPHONE to SynthPreset(
      family = SynthFamily.WOOD_MALLET,
      attackSec = 0.002f,
      decaySec = 0.55f,
      sustainLevel = 0.0f,
      releaseSec = 0.12f,
      brightness = 0.68f,
      reverbSend = 0.16f,
      gain = 0.62f
    ),
    InstrumentId.FLUTE to SynthPreset(
      family = SynthFamily.BREATH_FLUTE,
      attackSec = 0.055f,
      decaySec = 0.35f,
      sustainLevel = 0.78f,
      releaseSec = 0.20f,
      brightness = 0.42f,
      reverbSend = 0.25f,
      gain = 0.52f
    ),
    InstrumentId.UKULELE to SynthPreset(
      family = SynthFamily.PLUCK_STRING,
      attackSec = 0.003f,
      decaySec = 0.75f,
      sustainLevel = 0.05f,
      releaseSec = 0.18f,
      brightness = 0.65f,
      reverbSend = 0.18f,
      gain = 0.60f
    ),
    InstrumentId.SPACE_SYNTH to SynthPreset(
      family = SynthFamily.DETUNED_PAD,
      attackSec = 0.040f,
      decaySec = 0.85f,
      sustainLevel = 0.62f,
      releaseSec = 0.38f,
      brightness = 0.58f,
      reverbSend = 0.36f,
      gain = 0.48f
    ),
    InstrumentId.TRUMPET to SynthPreset(
      family = SynthFamily.BRASS_HORN,
      attackSec = 0.032f,
      decaySec = 0.30f,
      sustainLevel = 0.72f,
      releaseSec = 0.16f,
      brightness = 0.78f,
      reverbSend = 0.18f,
      gain = 0.48f
    ),
    InstrumentId.MAGIC_BELL to SynthPreset(
      family = SynthFamily.MUSIC_BOX_BELL,
      attackSec = 0.002f,
      decaySec = 1.45f,
      sustainLevel = 0.08f,
      releaseSec = 0.45f,
      brightness = 0.92f,
      reverbSend = 0.38f,
      gain = 0.48f
    ),
    InstrumentId.CAT_PIANO to SynthPreset(
      family = SynthFamily.CAT_MEOW,
      attackSec = 0.025f,
      decaySec = 0.42f,
      sustainLevel = 0.28f,
      releaseSec = 0.14f,
      brightness = 0.75f,
      reverbSend = 0.12f,
      gain = 0.58f
    ),
    InstrumentId.FROG_PIANO to SynthPreset(
      family = SynthFamily.FROG_RIBBIT,
      attackSec = 0.008f,
      decaySec = 0.28f,
      sustainLevel = 0.0f,
      releaseSec = 0.08f,
      brightness = 0.80f,
      reverbSend = 0.10f,
      gain = 0.62f
    ),
    InstrumentId.DUCK_PIANO to SynthPreset(
      family = SynthFamily.DUCK_QUACK,
      attackSec = 0.012f,
      decaySec = 0.26f,
      sustainLevel = 0.15f,
      releaseSec = 0.09f,
      brightness = 0.85f,
      reverbSend = 0.10f,
      gain = 0.56f
    ),
    InstrumentId.BUBBLE_POP to SynthPreset(
      family = SynthFamily.WATER_BUBBLE,
      attackSec = 0.003f,
      decaySec = 0.16f,
      sustainLevel = 0.0f,
      releaseSec = 0.05f,
      brightness = 0.90f,
      reverbSend = 0.26f,
      gain = 0.66f
    )
  )

  fun forInstrument(id: InstrumentId): SynthPreset = presets[id] ?: presets.getValue(InstrumentId.GRAND_PIANO)
}
