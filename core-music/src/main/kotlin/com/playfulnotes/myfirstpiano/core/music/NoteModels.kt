package com.playfulnotes.myfirstpiano.core.music

import kotlin.math.pow
import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val code: String, val nativeLabel: String, val flagBadge: String) {
  EN("en", "English", "EN"),
  PT("pt", "Português", "PT"),
  IT("it", "Italiano", "IT"),
  FR("fr", "Français", "FR"),
  ES("es", "Español", "ES");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
  }
}

@Serializable
enum class NoteLabelStyle {
  SOLFEGE,
  LETTER,
  SYMBOL_ONLY,
  HIDDEN
}

@Serializable
enum class ScaleMode {
  STANDARD,
  PENTATONIC_MAGIC
}

@Serializable
enum class NoteSymbol {
  STAR,
  SUN,
  DROP,
  LEAF,
  FLOWER,
  MOON,
  HEART,
  DIAMOND
}

@Serializable
enum class InstrumentId(val isFreeStarter: Boolean, val starCost: Int) {
  GRAND_PIANO(isFreeStarter = true, starCost = 0),
  MUSIC_BOX(isFreeStarter = true, starCost = 0),
  XYLOPHONE(isFreeStarter = true, starCost = 0),
  FLUTE(isFreeStarter = true, starCost = 0),
  SPACE_SYNTH(isFreeStarter = true, starCost = 0),
  CAT_PIANO(isFreeStarter = true, starCost = 0),
  UKULELE(isFreeStarter = false, starCost = 3),
  FROG_PIANO(isFreeStarter = false, starCost = 4),
  TRUMPET(isFreeStarter = false, starCost = 6),
  MAGIC_BELL(isFreeStarter = false, starCost = 8),
  DUCK_PIANO(isFreeStarter = false, starCost = 10),
  BUBBLE_POP(isFreeStarter = false, starCost = 12)
}

@Serializable
enum class RhythmStyle(val defaultBpm: Int) {
  NONE(100),
  HAPPY_POP(112),
  LULLABY(72),
  MARCH(118),
  BOSSA_SUAVE(98),
  WALTZ(96)
}

enum class PercussionHit {
  KICK,
  BRUSH_SNARE,
  SHAKER,
  WOODBLOCK,
  BELL
}

enum class ChimeType {
  SPARKLE_UP,
  STAR_EARNED,
  SONG_COMPLETE,
  GIGGLE_BOOP,
  MARACA_SHAKE
}

data class PianoNote(
  val midi: Int,
  val letterName: String,
  val solfegeName: String,
  val isBlack: Boolean,
  val chromaColorHex: Long,
  val glowColorHex: Long,
  val symbol: NoteSymbol,
  val frequencyHz: Double
) {
  fun displayLabel(style: NoteLabelStyle): String = when (style) {
    NoteLabelStyle.SOLFEGE -> solfegeName
    NoteLabelStyle.LETTER -> letterName
    NoteLabelStyle.SYMBOL_ONLY, NoteLabelStyle.HIDDEN -> ""
  }
}

object PianoPitchMath {
  private val letterNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
  private val solfegeNames = arrayOf("Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá", "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si")
  private val isBlackFlags = booleanArrayOf(false, true, false, true, false, false, true, false, true, false, true, false)

  // ChromaNotes / Boomwhacker-inspired joyful pastel-vibrant rainbow mapping
  private val chromaColors = longArrayOf(
    0xFFFF595E, // C - Coral Red
    0xFFFF7A5A, // C#
    0xFFFF924C, // D - Sunny Tangerine
    0xFFFFB43B, // D#
    0xFFFFCA3A, // E - Golden Sun
    0xFF52C46E, // F - Fresh Mint Green
    0xFF2CC5A1, // F#
    0xFF1982C4, // G - Sky Ocean Blue
    0xFF4267D6, // G#
    0xFF6A4C93, // A - Berry Violet
    0xFF9C4FA3, // A#
    0xFFFF5FA2  // B - Blossom Pink
  )

  private val glowColors = longArrayOf(
    0xFFFF9AA0,
    0xFFFFB29E,
    0xFFFFBE92,
    0xFFFFD389,
    0xFFFFE58F,
    0xFF9BE7AD,
    0xFF84EAD2,
    0xFF7EC8F8,
    0xFF91AEFA,
    0xFFB39DDB,
    0xFFD199D8,
    0xFFFFA6CD
  )

  private val symbols = arrayOf(
    NoteSymbol.HEART,
    NoteSymbol.DIAMOND,
    NoteSymbol.SUN,
    NoteSymbol.DIAMOND,
    NoteSymbol.STAR,
    NoteSymbol.LEAF,
    NoteSymbol.DIAMOND,
    NoteSymbol.DROP,
    NoteSymbol.DIAMOND,
    NoteSymbol.FLOWER,
    NoteSymbol.DIAMOND,
    NoteSymbol.MOON
  )

  private val cPentatonicSemitones = intArrayOf(0, 2, 4, 7, 9)

  fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

  fun noteForMidi(midi: Int): PianoNote {
    val pitchClass = ((midi % 12) + 12) % 12
    val octave = (midi / 12) - 1
    return PianoNote(
      midi = midi,
      letterName = "${letterNames[pitchClass]}$octave",
      solfegeName = solfegeNames[pitchClass],
      isBlack = isBlackFlags[pitchClass],
      chromaColorHex = chromaColors[pitchClass],
      glowColorHex = glowColors[pitchClass],
      symbol = symbols[pitchClass],
      frequencyHz = midiToHz(midi)
    )
  }

  /**
   * Maps any key index or MIDI pitch onto a harmonious C Major Pentatonic scale
   * so toddlers can freely press any key and always create pleasant music.
   */
  fun mapToPentatonicMagic(midi: Int): Int {
    val baseMidi = 60 // C4
    val offset = (midi - baseMidi).coerceAtLeast(0)
    // Walk up chromatic steps into smooth pentatonic steps
    val stepIndex = when (offset % 12) {
      0 -> 0
      1, 2 -> 1
      3, 4 -> 2
      5, 6, 7 -> 3
      8, 9 -> 4
      else -> 5
    }
    val octaveShift = offset / 12
    val totalStep = octaveShift * 5 + stepIndex
    val pentOctave = totalStep / 5
    val pentDegree = cPentatonicSemitones[totalStep % 5]
    return baseMidi + pentOctave * 12 + pentDegree
  }
}
