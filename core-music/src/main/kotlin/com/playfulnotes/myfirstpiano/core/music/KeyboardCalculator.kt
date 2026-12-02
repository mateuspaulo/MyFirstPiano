package com.playfulnotes.myfirstpiano.core.music

enum class KeyboardSpan(val whiteKeyCount: Int) {
  ONE_OCTAVE(8),      // C4..C5 (Ideal for Phones)
  ONE_AND_HALF(11),   // C4..F5 (Medium / Landscape Phone)
  TWO_OCTAVES(15)     // C4..C6 (Ideal for Tablets)
}

data class PianoKeySpec(
  val id: Int,
  val note: PianoNote,
  val xStartNorm: Float,
  val xEndNorm: Float,
  val isBlack: Boolean,
  val whiteOrderIndex: Int
)

object KeyboardCalculator {
  private val whiteOffsetsInOctave = intArrayOf(0, 2, 4, 5, 7, 9, 11)

  /**
   * Builds normalized [0f..1f] horizontal coordinates for white and black keys.
   * Ensures every requested span ends cleanly on a white key and places black keys
   * slightly asymmetrically like a real acoustic piano for visual realism.
   */
  fun buildKeys(span: KeyboardSpan, octaveShift: Int = 0): List<PianoKeySpec> {
    val clampedShift = octaveShift.coerceIn(-1, 1)
    val startMidi = 60 + clampedShift * 12
    val totalWhite = span.whiteKeyCount
    val whiteWidth = 1f / totalWhite

    val whiteKeys = ArrayList<PianoKeySpec>(totalWhite)
    val blackKeys = ArrayList<PianoKeySpec>(totalWhite)

    var idCounter = 0
    for (w in 0 until totalWhite) {
      val octaveIndex = w / 7
      val degreeInOctave = w % 7
      val midi = startMidi + octaveIndex * 12 + whiteOffsetsInOctave[degreeInOctave]
      val xStart = w * whiteWidth
      val xEnd = (w + 1) * whiteWidth
      whiteKeys.add(
        PianoKeySpec(
          id = idCounter++,
          note = PianoPitchMath.noteForMidi(midi),
          xStartNorm = xStart,
          xEndNorm = xEnd,
          isBlack = false,
          whiteOrderIndex = w
        )
      )

      // Check if there is a sharp key to the right of this white key (all except E and B, and not past the last white key)
      val hasSharpAfter = degreeInOctave != 2 && degreeInOctave != 6 && w < totalWhite - 1
      if (hasSharpAfter) {
        val blackWidth = whiteWidth * 0.62f
        val nudge = when (degreeInOctave) {
          0 -> -0.04f * whiteWidth // C# slightly left
          1 -> 0.04f * whiteWidth  // D# slightly right
          3 -> -0.05f * whiteWidth // F# slightly left
          5 -> 0.05f * whiteWidth  // A# slightly right
          else -> 0f
        }
        val center = xEnd + nudge
        blackKeys.add(
          PianoKeySpec(
            id = idCounter++,
            note = PianoPitchMath.noteForMidi(midi + 1),
            xStartNorm = (center - blackWidth / 2f).coerceIn(0f, 1f),
            xEndNorm = (center + blackWidth / 2f).coerceIn(0f, 1f),
            isBlack = true,
            whiteOrderIndex = w
          )
        )
      }
    }

    return whiteKeys + blackKeys
  }

  /**
   * Recommends the minimum octave shift & span so all notes of a song are comfortably playable.
   */
  fun spanForSong(song: SongDefinition, preferredSpan: KeyboardSpan): Pair<KeyboardSpan, Int> {
    val maxMidi = song.notes.maxOfOrNull { it.midi } ?: 72
    val minMidi = song.notes.minOfOrNull { it.midi } ?: 60
    return when {
      maxMidi <= 72 && minMidi >= 60 -> preferredSpan to 0
      maxMidi <= 77 && minMidi >= 60 -> {
        val span = if (preferredSpan == KeyboardSpan.ONE_OCTAVE) KeyboardSpan.ONE_AND_HALF else preferredSpan
        span to 0
      }
      else -> KeyboardSpan.TWO_OCTAVES to 0
    }
  }

  /**
   * Multi-touch / glissando hit-tester in normalized [0..1] keyboard space.
   * Prioritizes black keys in the upper 61% of the keyboard height.
   */
  fun hitTest(normX: Float, normY: Float, keys: List<PianoKeySpec>): PianoKeySpec? {
    if (normX < 0f || normX > 1f || normY < 0f || normY > 1f) return null
    if (normY <= 0.61f) {
      val blackHit = keys.firstOrNull { it.isBlack && normX in it.xStartNorm..it.xEndNorm }
      if (blackHit != null) return blackHit
    }
    return keys.firstOrNull { !it.isBlack && normX in it.xStartNorm..it.xEndNorm }
  }
}
