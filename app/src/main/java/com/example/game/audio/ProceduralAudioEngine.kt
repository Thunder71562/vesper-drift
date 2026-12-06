package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.Biome
import com.example.game.model.ComfortSettings
import com.example.game.model.GameMap
import com.example.game.model.ShiftForm
import com.example.game.model.SoundEvent
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * 100% code-generated real-time soothing PCM synthesizer using Android AudioTrack.
 * Generates lush breathing major-9th twilight pads, soft celestial harp/kalimba melodies,
 * subtle breeze shimmer while gliding, and crisp harmonic gameplay SFX.
 */
class ProceduralAudioEngine {
  private val sampleRate = 22050
  private val chunkFrames = 512
  private val sfxQueue = ConcurrentLinkedQueue<ActiveVoice>()
  private val activeVoices = mutableListOf<ActiveVoice>()

  @Volatile private var running = false
  @Volatile private var settings = ComfortSettings()
  @Volatile private var currentRootFreq = midiToFreq(Biome.AMBER_REEDLANDS.rootMidiNote)
  @Volatile private var currentMap: GameMap = GameMap.MERIDIAN_EXPANSE
  @Volatile private var energyLevel = 0.25f
  @Volatile private var isPlayingRun = false
  @Volatile private var isGliding = false

  private var audioThread: Thread? = null
  private var audioTrack: AudioTrack? = null
  private val noiseRng = Random(1337L)

  fun updateComfortSettings(newSettings: ComfortSettings) {
    settings = newSettings
  }

  fun updateMusicalContext(
    biome: Biome,
    flowMultiplier: Int,
    speedMps: Float,
    activeRun: Boolean,
    gliding: Boolean,
  ) {
    currentRootFreq = midiToFreq(biome.rootMidiNote)
    currentMap = biome.map
    val speedNorm = ((speedMps - 10f) / 12f).coerceIn(0f, 1f)
    val flowNorm = ((flowMultiplier - 1) / 4f).coerceIn(0f, 1f)
    energyLevel = (speedNorm * 0.55f + flowNorm * 0.45f).coerceIn(0.15f, 1f)
    isPlayingRun = activeRun
    isGliding = gliding
  }

  fun playEvent(event: SoundEvent) {
    if (!settings.masterAudio || !settings.sfxEnabled) return
    when (event) {
      SoundEvent.Leap -> {
        enqueueVoice(startFreq = 350f, endFreq = 700f, duration = 0.14f, gain = 0.20f, wave = Wave.SINE)
        enqueueVoice(startFreq = 700f, endFreq = 1050f, duration = 0.11f, gain = 0.08f, wave = Wave.SINE)
      }
      is SoundEvent.Shift -> when (event.form) {
        ShiftForm.STRIDER -> {
          enqueueVoice(startFreq = 440f, endFreq = 660f, duration = 0.16f, gain = 0.19f, wave = Wave.TRIANGLE)
          enqueueVoice(startFreq = 880f, endFreq = 880f, duration = 0.20f, gain = 0.10f, wave = Wave.SINE)
        }
        ShiftForm.ZEPHYR -> {
          enqueueVoice(startFreq = 780f, endFreq = 1320f, duration = 0.24f, gain = 0.16f, wave = Wave.SINE)
          enqueueVoice(startFreq = 1175f, endFreq = 1568f, duration = 0.28f, gain = 0.10f, wave = Wave.SINE)
        }
        ShiftForm.BASTION -> {
          enqueueVoice(startFreq = 210f, endFreq = 90f, duration = 0.18f, gain = 0.26f, wave = Wave.TRIANGLE)
          enqueueVoice(startFreq = 315f, endFreq = 158f, duration = 0.12f, gain = 0.11f, wave = Wave.NOISE_BURST)
        }
      }
      SoundEvent.Shatter -> {
        enqueueVoice(startFreq = 165f, endFreq = 48f, duration = 0.26f, gain = 0.34f, wave = Wave.TRIANGLE)
        enqueueVoice(startFreq = 1200f, endFreq = 2400f, duration = 0.20f, gain = 0.13f, wave = Wave.NOISE_BURST)
        enqueueVoice(startFreq = 880f, endFreq = 1320f, duration = 0.32f, gain = 0.14f, wave = Wave.SINE)
      }
      is SoundEvent.Mote -> {
        val pentatonic = floatArrayOf(1f, 1.125f, 1.25f, 1.5f, 1.667f, 2f, 2.25f, 2.5f)
        val note = pentatonic[(event.comboIndex - 1).coerceAtLeast(0) % pentatonic.size]
        val freq = currentRootFreq * 2f * note
        enqueueVoice(startFreq = freq, endFreq = freq * 1.008f, duration = 0.18f, gain = 0.13f, wave = Wave.SINE)
      }
      SoundEvent.SpringPad -> {
        val f = currentRootFreq * 1.5f
        enqueueVoice(startFreq = f, endFreq = f * 2.5f, duration = 0.28f, gain = 0.20f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 2f, endFreq = f * 3f, duration = 0.26f, gain = 0.12f, wave = Wave.SINE)
      }
      SoundEvent.OverdriveStart -> {
        val f = currentRootFreq
        enqueueVoice(startFreq = f, endFreq = f * 2f, duration = 0.65f, gain = 0.22f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.25f, endFreq = f * 2.5f, duration = 0.68f, gain = 0.18f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.5f, endFreq = f * 3f, duration = 0.72f, gain = 0.16f, wave = Wave.TRIANGLE)
      }
      SoundEvent.PrismRing -> {
        val f = currentRootFreq * 2f
        enqueueVoice(startFreq = f, endFreq = f * 1.5f, duration = 0.32f, gain = 0.20f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.5f, endFreq = f * 2f, duration = 0.36f, gain = 0.14f, wave = Wave.SINE)
      }
      SoundEvent.Updraft -> {
        enqueueVoice(startFreq = 260f, endFreq = 980f, duration = 0.34f, gain = 0.18f, wave = Wave.SINE)
        enqueueVoice(startFreq = 520f, endFreq = 1240f, duration = 0.28f, gain = 0.09f, wave = Wave.NOISE_BURST)
      }
      SoundEvent.Clutch -> {
        val f = currentRootFreq * 2.5f
        enqueueVoice(startFreq = f, endFreq = f, duration = 0.28f, gain = 0.15f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.25f, endFreq = f * 1.25f, duration = 0.32f, gain = 0.14f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.5f, endFreq = f * 1.5f, duration = 0.36f, gain = 0.12f, wave = Wave.SINE)
      }
      SoundEvent.Stumble -> {
        enqueueVoice(startFreq = 195f, endFreq = 68f, duration = 0.26f, gain = 0.28f, wave = Wave.TRIANGLE)
        enqueueVoice(startFreq = 160f, endFreq = 82f, duration = 0.18f, gain = 0.14f, wave = Wave.NOISE_BURST)
      }
      SoundEvent.SanctuaryGate -> {
        val f = currentRootFreq
        enqueueVoice(startFreq = f, endFreq = f * 2f, duration = 0.60f, gain = 0.19f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.5f, endFreq = f * 3f, duration = 0.65f, gain = 0.14f, wave = Wave.SINE)
      }
      SoundEvent.SparkRestored -> {
        val f = currentRootFreq * 2f
        enqueueVoice(startFreq = f, endFreq = f * 2f, duration = 0.44f, gain = 0.19f, wave = Wave.SINE)
        enqueueVoice(startFreq = f * 1.25f, endFreq = f * 2.5f, duration = 0.48f, gain = 0.14f, wave = Wave.SINE)
      }
      SoundEvent.RunOver -> {
        enqueueVoice(startFreq = 260f, endFreq = 110f, duration = 0.58f, gain = 0.21f, wave = Wave.SINE)
        enqueueVoice(startFreq = 195f, endFreq = 82f, duration = 0.64f, gain = 0.17f, wave = Wave.TRIANGLE)
      }
    }
  }

  private fun enqueueVoice(
    startFreq: Float,
    endFreq: Float,
    duration: Float,
    gain: Float,
    wave: Wave,
  ) {
    if (sfxQueue.size < 24) {
      sfxQueue.add(
        ActiveVoice(
          startFreq = startFreq,
          endFreq = endFreq,
          durationSamples = (duration * sampleRate).toInt().coerceAtLeast(1),
          gain = gain,
          wave = wave,
        )
      )
    }
  }

  fun start() {
    if (running) return
    running = true
    audioThread =
      Thread(
        {
          try {
            val minBuf =
              AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
              )
            if (minBuf <= 0) return@Thread

            val track =
              AudioTrack.Builder()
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
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, chunkFrames * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()
            synthLoop(track)
          } catch (_: Throwable) {
          }
        },
        "VesperAudioSynth",
      ).apply {
        priority = Thread.NORM_PRIORITY
        isDaemon = true
        start()
      }
  }

  fun stop() {
    running = false
    try {
      audioTrack?.pause()
      audioTrack?.flush()
      audioTrack?.release()
    } catch (_: Throwable) {
    }
    audioTrack = null
    audioThread = null
  }

  private fun synthLoop(track: AudioTrack) {
    val buffer = ShortArray(chunkFrames)
    var padPhase1 = 0.0
    var padPhase2 = 0.0
    var padPhase3 = 0.0
    var padPhase4 = 0.0
    var harpPhase = 0.0
    var harpHarmonicPhase = 0.0
    var breezeLp = 0.0
    var smoothGlide = 0.0
    var sampleCounter = 0L
    var smoothRoot = currentRootFreq.toDouble()
    var smoothChordRoot = 1.0

    // Soothing 4-bar chord progression multipliers (I -> IV -> vi -> V)
    val chordProgression = doubleArrayOf(1.0, 1.3333, 0.8333, 1.125)
    // Gentle celestial harp pentatonic melody for Meridian Expanse
    val meridianMelody = doubleArrayOf(1.0, 1.25, 1.5, 2.0, 1.5, 1.25, 1.125, 1.5, 2.25, 2.0, 1.5, 1.25)
    // Japanese Hirajoshi-inspired soothing koto/harp scale for Sakura Cloudfall
    val sakuraMelody = doubleArrayOf(1.0, 1.125, 1.5, 1.667, 2.0, 1.667, 1.5, 1.125, 2.25, 2.0, 1.5, 1.0)

    val twoPi = 2.0 * PI
    val chordSamples = sampleRate * 4 // 4 seconds per lush chord change

    while (running) {
      while (true) {
        val next = sfxQueue.poll() ?: break
        if (activeVoices.size < 20) activeVoices.add(next)
      }

      val cfg = settings
      val playMusic = cfg.masterAudio && cfg.musicEnabled
      val playSfx = cfg.masterAudio && cfg.sfxEnabled
      val targetRoot = currentRootFreq.toDouble()
      val energy = energyLevel.toDouble()
      val melody = if (currentMap == GameMap.SAKURA_CLOUDFALL) sakuraMelody else meridianMelody
      val harpStepSamples =
        if (isPlayingRun) ((sampleRate * (0.44 - energy * 0.14))).toInt().coerceAtLeast(4800)
        else (sampleRate * 0.62).toInt()

      for (i in 0 until chunkFrames) {
        smoothRoot += (targetRoot - smoothRoot) * 0.0004
        val chordIdx = ((sampleCounter / chordSamples) % chordProgression.size).toInt()
        smoothChordRoot += (chordProgression[chordIdx] - smoothChordRoot) * 0.00035
        smoothGlide += ((if (isGliding) 1.0 else 0.0) - smoothGlide) * 0.001

        var sample = 0.0

        if (playMusic) {
          // 1. Warm lush breathing twilight choir/pad (sub-root + root + fifth + major 9th)
          val base = smoothRoot * smoothChordRoot
          val fSub = base * 0.25
          val f1 = base * 0.5
          val f2 = base * 0.75
          val f3 = base * 1.125

          padPhase1 = (padPhase1 + twoPi * fSub / sampleRate) % twoPi
          padPhase2 = (padPhase2 + twoPi * f1 / sampleRate) % twoPi
          padPhase3 = (padPhase3 + twoPi * f2 / sampleRate) % twoPi
          padPhase4 = (padPhase4 + twoPi * f3 / sampleRate) % twoPi

          val breathe = 0.72 + 0.28 * sin(sampleCounter * 0.00014)
          val shimmer = 0.5 + 0.5 * sin(sampleCounter * 0.00023)
          val padMix =
            sin(padPhase1) * 0.34 +
              sin(padPhase2) * 0.32 +
              sin(padPhase3) * 0.20 +
              sin(padPhase4) * (0.14 * shimmer)
          val padGain = if (isPlayingRun) 0.115 else 0.095
          sample += padMix * padGain * breathe

          // 2. Soft celestial harp / kalimba plucked melody
          val stepIdx = ((sampleCounter / harpStepSamples) % melody.size).toInt()
          val posInStep = (sampleCounter % harpStepSamples).toDouble() / harpStepSamples
          val attack = (posInStep * 28.0).coerceAtMost(1.0)
          val decay = exp(-posInStep * 4.4)
          val noteFreq = smoothRoot * melody[stepIdx]
          val vibrato = 1.0 + 0.003 * sin(sampleCounter * 0.0014)

          harpPhase = (harpPhase + twoPi * noteFreq * vibrato / sampleRate) % twoPi
          harpHarmonicPhase = (harpHarmonicPhase + twoPi * noteFreq * 2.0 / sampleRate) % twoPi

          val harpTone = sin(harpPhase) * 0.78 + sin(harpHarmonicPhase) * 0.22 * exp(-posInStep * 9.0)
          val harpGain = (if (isPlayingRun) 0.075 + energy * 0.035 else 0.055) * attack * decay
          sample += harpTone * harpGain

          // 3. Soft soothing aerial wind shimmer (swells gently when gliding in Zephyr)
          val white = noiseRng.nextDouble() * 2.0 - 1.0
          breezeLp += (white - breezeLp) * (0.04 + smoothGlide * 0.05)
          sample += breezeLp * (0.012 + smoothGlide * 0.038)
        }

        if (playSfx && activeVoices.isNotEmpty()) {
          var vIdx = activeVoices.size - 1
          while (vIdx >= 0) {
            val v = activeVoices[vIdx]
            val progress = v.samplePos.toDouble() / v.durationSamples
            if (progress >= 1.0) {
              activeVoices.removeAt(vIdx)
            } else {
              val freq = v.startFreq + (v.endFreq - v.startFreq) * progress
              val attack = (progress * 18.0).coerceAtMost(1.0)
              val decay = (1.0 - progress).pow(1.6)
              v.phase = (v.phase + twoPi * freq / sampleRate) % twoPi
              val osc =
                when (v.wave) {
                  Wave.SINE -> sin(v.phase)
                  Wave.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(v.phase))
                  Wave.NOISE_BURST -> (noiseRng.nextDouble() * 2.0 - 1.0) * 0.55 + sin(v.phase) * 0.45
                }
              sample += osc * v.gain * attack * decay
              v.samplePos++
            }
            vIdx--
          }
        }

        val limited = tanh(sample * 1.12)
        buffer[i] = (limited * 31500.0).toInt().coerceIn(-32767, 32767).toShort()
        sampleCounter++
      }

      val written = track.write(buffer, 0, chunkFrames)
      if (written < 0) break
    }
  }

  private enum class Wave {
    SINE,
    TRIANGLE,
    NOISE_BURST,
  }

  private class ActiveVoice(
    val startFreq: Float,
    val endFreq: Float,
    val durationSamples: Int,
    val gain: Float,
    val wave: Wave,
    var samplePos: Int = 0,
    var phase: Double = 0.0,
  )

  companion object {
    private fun midiToFreq(midi: Int): Float = (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
  }
}
