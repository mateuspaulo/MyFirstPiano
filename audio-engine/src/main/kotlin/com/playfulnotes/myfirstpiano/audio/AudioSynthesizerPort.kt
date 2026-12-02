package com.playfulnotes.myfirstpiano.audio

import com.playfulnotes.myfirstpiano.core.music.ChimeType
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.PercussionHit
import com.playfulnotes.myfirstpiano.core.music.RhythmStyle

/**
 * Pure abstraction separating musical/UI logic from low-latency audio synthesis.
 */
interface AudioSynthesizerPort {
  fun start()
  fun stop()
  fun noteOn(midi: Int, velocity: Float = 0.85f, instrumentOverride: InstrumentId? = null)
  fun noteOff(midi: Int)
  fun allNotesOff()
  fun setInstrument(instrument: InstrumentId)
  fun setMasterVolume(volume: Float)
  fun setTiltModulation(pitchBendSemitones: Float, stereoPanBias: Float)
  fun startRhythm(style: RhythmStyle, bpm: Int)
  fun setRhythmTempo(bpm: Int)
  fun stopRhythm()
  fun triggerPercussion(hit: PercussionHit, velocity: Float = 0.85f)
  fun triggerUiChime(chimeType: ChimeType)
  fun playAccompanimentChord(midis: List<Int>)
}
