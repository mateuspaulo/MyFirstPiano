package com.playfulnotes.myfirstpiano.core.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreMusicTests {
  @Test
  fun midiToHz_a4Is440_c4IsNear261() {
    assertEquals(440.0, PianoPitchMath.midiToHz(69), 0.01)
    assertEquals(261.63, PianoPitchMath.midiToHz(60), 0.05)
  }

  @Test
  fun pentatonicMagic_mapsEveryChromaticNoteIntoPentatonicSet() {
    val allowedPitchClasses = setOf(0, 2, 4, 7, 9) // C, D, E, G, A
    for (midi in 60..84) {
      val mapped = PianoPitchMath.mapToPentatonicMagic(midi)
      assertTrue("Midi $midi mapped to $mapped not in pentatonic", (mapped % 12) in allowedPitchClasses)
    }
  }

  @Test
  fun keyboardCalculator_buildsCorrectSpansAndPrioritizesBlackKeysOnUpperTap() {
    val oneOctave = KeyboardCalculator.buildKeys(KeyboardSpan.ONE_OCTAVE)
    assertEquals(8, oneOctave.count { !it.isBlack })
    assertEquals(5, oneOctave.count { it.isBlack })

    val twoOctaves = KeyboardCalculator.buildKeys(KeyboardSpan.TWO_OCTAVES)
    assertEquals(15, twoOctaves.count { !it.isBlack })
    assertEquals(10, twoOctaves.count { it.isBlack })

    // Upper region between C4 (0..0.125) and D4 (0.125..0.25) hits C#4 (midi 61)
    val upperHit = KeyboardCalculator.hitTest(0.12f, 0.25f, oneOctave)
    assertNotNull(upperHit)
    assertTrue(upperHit!!.isBlack)
    assertEquals(61, upperHit.note.midi)

    // Lower region at same X hits white key C4 or D4
    val lowerHit = KeyboardCalculator.hitTest(0.10f, 0.85f, oneOctave)
    assertNotNull(lowerHit)
    assertFalse(lowerHit!!.isBlack)
    assertEquals(60, lowerHit.note.midi)
  }

  @Test
  fun songCatalog_hasAllFiveLanguageTitlesAndNonEmptyNotes() {
    assertTrue(SongCatalog.allSongs.size >= 12)
    SongCatalog.allSongs.forEach { song ->
      assertTrue("Song ${song.id} has no notes", song.notes.isNotEmpty())
      AppLanguage.entries.forEach { lang ->
        assertTrue("Song ${song.id} missing title for $lang", song.titleFor(lang).isNotBlank())
      }
    }
  }

  @Test
  fun guidedPlayEngine_waitsOnMistakeAndAdvancesOnCorrectNote() {
    val song = SongCatalog.findById("twinkle")!!
    var state = GuidedPlayState(song)
    val firstTarget = state.targetNote!!.midi

    val (afterWrong, matchedWrong) = GuidedPlayEngine.onNotePlayed(state, firstTarget + 1)
    assertFalse(matchedWrong)
    assertEquals(0, afterWrong.currentStepIndex)
    assertEquals(1, afterWrong.mistakesCount)

    val (afterRight, matchedRight) = GuidedPlayEngine.onNotePlayed(afterWrong, firstTarget)
    assertTrue(matchedRight)
    assertEquals(1, afterRight.currentStepIndex)
  }

  @Test
  fun waterfallEngine_scoresPerfectHitWithinWindow() {
    val song = SongCatalog.findById("ode_to_joy")!!
    var state = WaterfallEngine.create(song, SpeedTier.BUNNY)
    // Advance until currentBeat reaches ~0.0 (first note)
    state = state.copy(currentBeat = 0.05f)
    val firstMidi = song.notes.first().midi
    val (afterHit, quality) = WaterfallEngine.onNotePressed(state, firstMidi)
    assertEquals(HitQuality.PERFECT, quality)
    assertEquals(1, afterHit.perfectHits)
    assertEquals(1, afterHit.combo)
  }
}
