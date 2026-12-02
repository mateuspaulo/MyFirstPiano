package com.playfulnotes.myfirstpiano.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import com.playfulnotes.myfirstpiano.core.music.ChimeType
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.PercussionHit
import com.playfulnotes.myfirstpiano.core.music.PianoPitchMath
import com.playfulnotes.myfirstpiano.core.music.RhythmStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Allocation-free real-time polyphonic synthesizer and drum arranger built on
 * AudioTrack PERFORMANCE_MODE_LOW_LATENCY running on an urgent audio thread.
 */
class LowLatencyAudioEngine(context: Context) : AudioSynthesizerPort {

  private val sampleRate: Int
  private val framesPerBurst: Int

  init {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    sampleRate = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()?.coerceIn(22050, 48000) ?: 44100
    framesPerBurst = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()?.coerceIn(128, 1024) ?: 256
  }

  private val sinTableSize = 4096
  private val sinTableMask = sinTableSize - 1
  private val sinTable = FloatArray(sinTableSize) { i ->
    sin(2.0 * PI * i / sinTableSize).toFloat()
  }

  private fun fastSin(phase01: Double): Float {
    val wrapped = phase01 - phase01.toLong()
    val scaled = (if (wrapped < 0.0) wrapped + 1.0 else wrapped) * sinTableSize
    val idx0 = scaled.toInt() and sinTableMask
    val idx1 = (idx0 + 1) and sinTableMask
    val frac = (scaled - idx0).toFloat()
    return sinTable[idx0] + (sinTable[idx1] - sinTable[idx0]) * frac
  }

  private class MelodicVoice {
    @Volatile var active = false
    var midi = 60
    var baseFreqHz = 261.63
    var velocity = 0.85f
    var preset = SynthPresets.forInstrument(InstrumentId.GRAND_PIANO)
    var phase1 = 0.0
    var phase2 = 0.0
    var ageSec = 0f
    var env = 0f
    var releasing = false
    var releaseStartEnv = 0f
    var releaseAgeSec = 0f
    var pan = 0.5f
    var isAccompaniment = false
    var ageStamp = 0L
  }

  private class DrumVoice {
    @Volatile var active = false
    var hit = PercussionHit.KICK
    var velocity = 0.85f
    var ageSec = 0f
    var phase = 0.0
    var maxAgeSec = 0.25f
  }

  private val maxVoices = 16
  private val voices = Array(maxVoices) { MelodicVoice() }
  private val maxDrums = 8
  private val drumVoices = Array(maxDrums) { DrumVoice() }

  private val commandLock = Any()
  private var voiceAgeCounter = 0L

  @Volatile private var currentInstrument = InstrumentId.GRAND_PIANO
  @Volatile private var masterVolume = 0.88f
  @Volatile private var tiltPitchBendSemitones = 0f
  @Volatile private var tiltPanBias = 0f

  @Volatile private var activeRhythm = RhythmStyle.NONE
  @Volatile private var rhythmBpm = 100
  private var rhythmStepSample = 0L
  private var rhythmStepIndex = 0

  @Volatile private var running = false
  private var renderThread: Thread? = null
  private var audioTrack: AudioTrack? = null

  // Simple circular stereo echo buffer (~55ms left, ~78ms right)
  private val delaySizeL = (sampleRate * 0.055f).toInt().coerceAtLeast(512)
  private val delaySizeR = (sampleRate * 0.078f).toInt().coerceAtLeast(512)
  private val delayBufL = FloatArray(delaySizeL)
  private val delayBufR = FloatArray(delaySizeR)
  private var delayIdxL = 0
  private var delayIdxR = 0

  // Pre-allocated audio render buffer (framesPerBurst * 2 stereo channels)
  private val chunkFrames = framesPerBurst.coerceAtLeast(192)
  private val pcmShortBuffer = ShortArray(chunkFrames * 2)
  private val rng = Random(42)

  override fun start() {
    if (running) return
    val minBytes = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_STEREO,
      AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(chunkFrames * 4)
    val bufferBytes = minBytes.coerceAtLeast(chunkFrames * 4 * 2)

    val track = AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build()
      )
      .setAudioFormat(
        AudioFormat.Builder()
          .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
          .setSampleRate(sampleRate)
          .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
          .build()
      )
      .setTransferMode(AudioTrack.MODE_STREAM)
      .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
      .setBufferSizeInBytes(bufferBytes)
      .build()

    audioTrack = track
    running = true
    track.play()

    renderThread = Thread({
      Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
      renderLoop(track)
    }, "MyFirstPiano-Audio").apply {
      isDaemon = true
      start()
    }
  }

  override fun stop() {
    running = false
    renderThread?.join(400)
    renderThread = null
    try {
      audioTrack?.pause()
      audioTrack?.flush()
      audioTrack?.release()
    } catch (_: Throwable) {
    }
    audioTrack = null
  }

  override fun noteOn(midi: Int, velocity: Float, instrumentOverride: InstrumentId?) {
    val inst = instrumentOverride ?: currentInstrument
    val preset = SynthPresets.forInstrument(inst)
    val freq = PianoPitchMath.midiToHz(midi)
    // Gentle stereo image from left (low notes) to right (high notes)
    val pan = ((midi - 58f) / 26f).coerceIn(0.18f, 0.82f)
    synchronized(commandLock) {
      // Reuse same MIDI voice if already active or pick oldest inactive/active voice
      val slot = voices.firstOrNull { !it.active }
        ?: voices.firstOrNull { it.releasing }
        ?: voices.minByOrNull { it.ageStamp }
        ?: voices[0]
      slot.midi = midi
      slot.baseFreqHz = freq
      slot.velocity = velocity.coerceIn(0.15f, 1.0f)
      slot.preset = preset
      slot.phase1 = 0.0
      slot.phase2 = 0.0
      slot.ageSec = 0f
      slot.env = 0f
      slot.releasing = false
      slot.releaseStartEnv = 0f
      slot.releaseAgeSec = 0f
      slot.pan = pan
      slot.isAccompaniment = false
      slot.ageStamp = ++voiceAgeCounter
      slot.active = true
    }
  }

  override fun noteOff(midi: Int) {
    synchronized(commandLock) {
      for (v in voices) {
        if (v.active && !v.releasing && !v.isAccompaniment && v.midi == midi) {
          v.releasing = true
          v.releaseStartEnv = v.env
          v.releaseAgeSec = 0f
        }
      }
    }
  }

  override fun allNotesOff() {
    synchronized(commandLock) {
      for (v in voices) {
        if (v.active && !v.releasing) {
          v.releasing = true
          v.releaseStartEnv = v.env
          v.releaseAgeSec = 0f
        }
      }
    }
  }

  override fun setInstrument(instrument: InstrumentId) {
    currentInstrument = instrument
  }

  override fun setMasterVolume(volume: Float) {
    masterVolume = volume.coerceIn(0f, 1f)
  }

  override fun setTiltModulation(pitchBendSemitones: Float, stereoPanBias: Float) {
    tiltPitchBendSemitones = pitchBendSemitones.coerceIn(-0.45f, 0.45f)
    tiltPanBias = stereoPanBias.coerceIn(-0.28f, 0.28f)
  }

  override fun startRhythm(style: RhythmStyle, bpm: Int) {
    synchronized(commandLock) {
      activeRhythm = style
      rhythmBpm = bpm.coerceIn(55, 160)
      rhythmStepSample = 0L
      rhythmStepIndex = 0
    }
  }

  override fun setRhythmTempo(bpm: Int) {
    rhythmBpm = bpm.coerceIn(55, 160)
  }

  override fun stopRhythm() {
    synchronized(commandLock) {
      activeRhythm = RhythmStyle.NONE
      rhythmStepIndex = 0
    }
  }

  override fun triggerPercussion(hit: PercussionHit, velocity: Float) {
    synchronized(commandLock) {
      val slot = drumVoices.firstOrNull { !it.active } ?: drumVoices[0]
      slot.hit = hit
      slot.velocity = velocity.coerceIn(0.2f, 1.0f)
      slot.ageSec = 0f
      slot.phase = 0.0
      slot.maxAgeSec = when (hit) {
        PercussionHit.KICK -> 0.24f
        PercussionHit.BRUSH_SNARE -> 0.16f
        PercussionHit.SHAKER -> 0.07f
        PercussionHit.WOODBLOCK -> 0.11f
        PercussionHit.BELL -> 0.40f
      }
      slot.active = true
    }
  }

  override fun triggerUiChime(chimeType: ChimeType) {
    when (chimeType) {
      ChimeType.SPARKLE_UP -> {
        noteOn(72, 0.45f, InstrumentId.MAGIC_BELL)
        noteOn(76, 0.45f, InstrumentId.MAGIC_BELL)
        noteOn(79, 0.48f, InstrumentId.MAGIC_BELL)
      }
      ChimeType.STAR_EARNED -> {
        noteOn(76, 0.55f, InstrumentId.MUSIC_BOX)
        noteOn(84, 0.60f, InstrumentId.MAGIC_BELL)
      }
      ChimeType.SONG_COMPLETE -> {
        noteOn(60, 0.55f, InstrumentId.MAGIC_BELL)
        noteOn(64, 0.55f, InstrumentId.MAGIC_BELL)
        noteOn(67, 0.55f, InstrumentId.MAGIC_BELL)
        noteOn(72, 0.65f, InstrumentId.MAGIC_BELL)
      }
      ChimeType.GIGGLE_BOOP -> {
        noteOn(74, 0.50f, InstrumentId.BUBBLE_POP)
        noteOn(79, 0.52f, InstrumentId.BUBBLE_POP)
      }
      ChimeType.MARACA_SHAKE -> {
        triggerPercussion(PercussionHit.SHAKER, 0.85f)
        triggerPercussion(PercussionHit.BELL, 0.35f)
      }
    }
  }

  override fun playAccompanimentChord(midis: List<Int>) {
    if (midis.isEmpty()) return
    synchronized(commandLock) {
      for (m in midis.take(3)) {
        val slot = voices.firstOrNull { !it.active }
          ?: voices.firstOrNull { it.isAccompaniment }
          ?: continue
        slot.midi = m
        slot.baseFreqHz = PianoPitchMath.midiToHz(m)
        slot.velocity = 0.28f
        slot.preset = SynthPresets.forInstrument(InstrumentId.SPACE_SYNTH)
        slot.phase1 = 0.0
        slot.phase2 = 0.0
        slot.ageSec = 0f
        slot.env = 0f
        slot.releasing = false
        slot.releaseStartEnv = 0f
        slot.releaseAgeSec = 0f
        slot.pan = 0.5f
        slot.isAccompaniment = true
        slot.ageStamp = ++voiceAgeCounter
        slot.active = true
      }
    }
  }

  private fun renderLoop(track: AudioTrack) {
    val dt = 1f / sampleRate.toFloat()
    val invSr = 1.0 / sampleRate.toDouble()

    while (running) {
      val pitchMultiplier = 2.0.pow(tiltPitchBendSemitones / 12.0)

      // Advance rhythm clock
      val style = activeRhythm
      val samplesPerEighth = if (style != RhythmStyle.NONE) {
        ((60.0 / rhythmBpm.toDouble()) * 0.5 * sampleRate).toLong().coerceAtLeast(2000L)
      } else {
        Long.MAX_VALUE
      }

      for (frame in 0 until chunkFrames) {
        if (style != RhythmStyle.NONE) {
          if (rhythmStepSample <= 0L) {
            triggerRhythmPattern(style, rhythmStepIndex)
            rhythmStepIndex = (rhythmStepIndex + 1) % 12
            rhythmStepSample = samplesPerEighth
          }
          rhythmStepSample--
        }

        var mixL = 0f
        var mixR = 0f
        var wetSendL = 0f
        var wetSendR = 0f

        // Render active melodic voices (no allocations)
        for (i in 0 until maxVoices) {
          val v = voices[i]
          if (!v.active) continue

          val p = v.preset
          v.ageSec += dt

          // Envelope
          val env: Float
          if (!v.releasing) {
            val attackEnv = if (p.attackSec > 0.0005f) (v.ageSec / p.attackSec).coerceAtMost(1f) else 1f
            val decayProgress = (v.ageSec - p.attackSec).coerceAtLeast(0f)
            val decayEnv = p.sustainLevel + (1f - p.sustainLevel) * exp(-decayProgress * 2.6f / p.decaySec)
            env = attackEnv * decayEnv
            v.env = env
            // Auto release accompaniment chords or one-shot percussive instruments
            if ((v.isAccompaniment && v.ageSec > 0.65f) ||
              (p.sustainLevel <= 0.01f && decayEnv < 0.004f) ||
              v.ageSec > 4.0f
            ) {
              v.releasing = true
              v.releaseStartEnv = env
              v.releaseAgeSec = 0f
            }
          } else {
            v.releaseAgeSec += dt
            val relT = (v.releaseAgeSec / p.releaseSec).coerceIn(0f, 1f)
            env = v.releaseStartEnv * (1f - relT) * (1f - relT)
            v.env = env
            if (relT >= 1f || env < 0.0008f) {
              v.active = false
              continue
            }
          }

          val sample = synthesizeSample(v, pitchMultiplier, invSr) * env * v.velocity * p.gain
          val effPan = (v.pan + tiltPanBias).coerceIn(0.08f, 0.92f)
          val gainL = 1f - effPan * 0.55f
          val gainR = 0.45f + effPan * 0.55f

          val outL = sample * gainL
          val outR = sample * gainR
          mixL += outL
          mixR += outR
          wetSendL += outL * p.reverbSend
          wetSendR += outR * p.reverbSend
        }

        // Render percussion voices
        for (i in 0 until maxDrums) {
          val d = drumVoices[i]
          if (!d.active) continue
          d.ageSec += dt
          if (d.ageSec >= d.maxAgeSec) {
            d.active = false
            continue
          }
          val ds = synthesizeDrum(d, dt, invSr) * d.velocity * 0.42f
          mixL += ds
          mixR += ds
        }

        // Circular stereo shimmer echo
        val delayedL = delayBufL[delayIdxL]
        val delayedR = delayBufR[delayIdxR]
        delayBufL[delayIdxL] = wetSendL + delayedR * 0.24f
        delayBufR[delayIdxR] = wetSendR + delayedL * 0.24f
        delayIdxL = (delayIdxL + 1) % delaySizeL
        delayIdxR = (delayIdxR + 1) % delaySizeR

        mixL = (mixL + delayedL * 0.42f) * masterVolume
        mixR = (mixR + delayedR * 0.42f) * masterVolume

        // Gentle ear-safe soft-clip limiter
        val safeL = softClip(mixL)
        val safeR = softClip(mixR)

        val outIdx = frame * 2
        pcmShortBuffer[outIdx] = (safeL * 30500f).toInt().coerceIn(-32767, 32767).toShort()
        pcmShortBuffer[outIdx + 1] = (safeR * 30500f).toInt().coerceIn(-32767, 32767).toShort()
      }

      if (running) {
        track.write(pcmShortBuffer, 0, pcmShortBuffer.size, AudioTrack.WRITE_BLOCKING)
      }
    }
  }

  private fun synthesizeSample(v: MelodicVoice, pitchMultiplier: Double, invSr: Double): Float {
    val freq = v.baseFreqHz * pitchMultiplier
    val t = v.ageSec
    val p = v.preset
    return when (p.family) {
      SynthFamily.HAMMER_PIANO -> {
        v.phase1 += freq * invSr
        val p1 = v.phase1
        val brightDecay = exp(-t * 3.4f)
        val h1 = fastSin(p1)
        val h2 = fastSin(p1 * 2.0) * 0.42f * brightDecay
        val h3 = fastSin(p1 * 3.0) * 0.22f * brightDecay * brightDecay
        val h4 = fastSin(p1 * 4.0) * 0.10f * brightDecay * brightDecay
        val hammerClick = if (t < 0.008f) (1f - t / 0.008f) * 0.16f * fastSin(p1 * 7.0) else 0f
        (h1 + h2 + h3 + h4 + hammerClick) * 0.72f
      }
      SynthFamily.MUSIC_BOX_BELL -> {
        v.phase1 += freq * invSr
        v.phase2 += freq * 3.5 * invSr
        val mod = fastSin(v.phase2) * 1.1f * exp(-t * 14f)
        val body = fastSin(v.phase1 + mod * 0.15)
        val sparkle = fastSin(v.phase1 * 2.0) * 0.25f * exp(-t * 6f)
        (body + sparkle) * 0.82f
      }
      SynthFamily.WOOD_MALLET -> {
        v.phase1 += freq * invSr
        val strike = exp(-t * 28f)
        val f1 = fastSin(v.phase1)
        val f4 = fastSin(v.phase1 * 3.98) * 0.34f * strike
        (f1 + f4) * 0.85f
      }
      SynthFamily.BREATH_FLUTE -> {
        val vib = 1.0 + 0.006 * fastSin(t * 5.2)
        v.phase1 += freq * vib * invSr
        val fundamental = fastSin(v.phase1)
        val third = fastSin(v.phase1 * 3.0) * 0.14f
        val breath = if (t < 0.08f) (rng.nextFloat() - 0.5f) * 0.07f * (1f - t / 0.08f) else 0f
        (fundamental + third + breath) * 0.85f
      }
      SynthFamily.PLUCK_STRING -> {
        v.phase1 += freq * invSr
        val damp = exp(-t * 4.8f)
        val s1 = fastSin(v.phase1)
        val s2 = fastSin(v.phase1 * 2.0) * 0.45f * damp
        val s3 = fastSin(v.phase1 * 3.0) * 0.26f * damp * damp
        val s5 = fastSin(v.phase1 * 5.0) * 0.12f * damp * damp
        (s1 + s2 + s3 + s5) * 0.74f
      }
      SynthFamily.DETUNED_PAD -> {
        v.phase1 += freq * 0.9965 * invSr
        v.phase2 += freq * 1.0035 * invSr
        val a = fastSin(v.phase1) + fastSin(v.phase1 * 2.0) * 0.25f
        val b = fastSin(v.phase2) + fastSin(v.phase2 * 2.0) * 0.25f
        (a + b) * 0.42f
      }
      SynthFamily.BRASS_HORN -> {
        v.phase1 += freq * invSr
        val swell = (t / 0.07f).coerceAtMost(1f)
        val mod = fastSin(v.phase1) * (0.45f + 0.45f * swell)
        val b1 = fastSin(v.phase1 + mod * 0.18)
        val b2 = fastSin(v.phase1 * 2.0) * 0.35f * swell
        (b1 + b2) * 0.72f
      }
      SynthFamily.CAT_MEOW -> {
        // Pitch scoop up then gentle downward meow tail
        val scoop = if (t < 0.09f) 0.86 + 0.16 * (t / 0.09) else 1.02 - ((t - 0.09) * 0.18).coerceAtMost(0.08)
        v.phase1 += freq * scoop * invSr
        val formant = fastSin(v.phase1) * 0.7f +
          fastSin(v.phase1 * 2.0) * 0.36f +
          fastSin(v.phase1 * 3.0) * 0.24f * exp(-t * 4f)
        formant * 0.78f
      }
      SynthFamily.FROG_RIBBIT -> {
        val pulse = if (t < 0.09f) t / 0.09f else ((t - 0.11f) / 0.12f).coerceIn(0f, 1f)
        val glide = 0.75 + 0.45 * pulse
        v.phase1 += freq * 0.5 * glide * invSr
        val gate = if (t in 0.085f..0.11f) 0.18f else 1.0f
        (fastSin(v.phase1) * 0.75f + fastSin(v.phase1 * 2.0) * 0.35f) * gate
      }
      SynthFamily.DUCK_QUACK -> {
        v.phase1 += freq * invSr
        val nasal = abs(fastSin(v.phase1 * 0.5)) * 0.4f +
          fastSin(v.phase1 * 2.0) * 0.45f +
          fastSin(v.phase1 * 3.0) * 0.35f
        val flutter = 0.72f + 0.28f * fastSin((t * 36.0))
        nasal * flutter * 0.65f
      }
      SynthFamily.WATER_BUBBLE -> {
        val sweep = 0.68 + (t / 0.10).coerceAtMost(1.0) * 0.85
        v.phase1 += freq * sweep * invSr
        fastSin(v.phase1) * 0.92f
      }
    }
  }

  private fun synthesizeDrum(d: DrumVoice, dt: Float, invSr: Double): Float {
    val t = d.ageSec
    return when (d.hit) {
      PercussionHit.KICK -> {
        val pitch = 135.0 * exp(-t * 22.0) + 48.0
        d.phase += pitch * invSr
        fastSin(d.phase) * exp(-t * 14f)
      }
      PercussionHit.BRUSH_SNARE -> {
        val noise = (rng.nextFloat() * 2f - 1f)
        d.phase += 190.0 * invSr
        val body = fastSin(d.phase) * 0.35f * exp(-t * 22f)
        (noise * 0.65f * exp(-t * 24f)) + body
      }
      PercussionHit.SHAKER -> {
        val noise = (rng.nextFloat() * 2f - 1f)
        noise * 0.45f * exp(-t * 48f)
      }
      PercussionHit.WOODBLOCK -> {
        d.phase += 780.0 * invSr
        (fastSin(d.phase) + fastSin(d.phase * 1.48) * 0.35f) * exp(-t * 32f)
      }
      PercussionHit.BELL -> {
        d.phase += 1320.0 * invSr
        (fastSin(d.phase) + fastSin(d.phase * 2.5) * 0.3f) * exp(-t * 10f)
      }
    }
  }

  private fun triggerRhythmPattern(style: RhythmStyle, step: Int) {
    when (style) {
      RhythmStyle.NONE -> Unit
      RhythmStyle.HAPPY_POP -> {
        val s = step % 8
        when (s) {
          0, 4 -> triggerPercussion(PercussionHit.KICK, 0.72f)
          2, 6 -> triggerPercussion(PercussionHit.BRUSH_SNARE, 0.56f)
        }
        triggerPercussion(PercussionHit.SHAKER, if (s % 2 == 0) 0.42f else 0.25f)
      }
      RhythmStyle.LULLABY -> {
        val s = step % 6
        when (s) {
          0 -> triggerPercussion(PercussionHit.BELL, 0.32f)
          3 -> triggerPercussion(PercussionHit.SHAKER, 0.22f)
        }
      }
      RhythmStyle.MARCH -> {
        val s = step % 4
        when (s) {
          0, 2 -> triggerPercussion(PercussionHit.KICK, 0.75f)
          1, 3 -> triggerPercussion(PercussionHit.WOODBLOCK, 0.60f)
        }
      }
      RhythmStyle.BOSSA_SUAVE -> {
        val s = step % 8
        if (s == 0 || s == 3 || s == 6) triggerPercussion(PercussionHit.KICK, 0.62f)
        if (s == 0 || s == 3 || s == 6 || s == 4) triggerPercussion(PercussionHit.WOODBLOCK, 0.45f)
        triggerPercussion(PercussionHit.SHAKER, 0.30f)
      }
      RhythmStyle.WALTZ -> {
        val s = step % 6
        when (s) {
          0 -> triggerPercussion(PercussionHit.KICK, 0.68f)
          2, 4 -> triggerPercussion(PercussionHit.BRUSH_SNARE, 0.40f)
        }
      }
    }
  }

  private fun softClip(x: Float): Float = x / (1f + abs(x) * 0.45f)
}
