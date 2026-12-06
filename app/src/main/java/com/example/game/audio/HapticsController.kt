package com.example.game.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.model.ShiftForm
import com.example.game.model.SoundEvent

/**
 * Tactile haptic feedback engine synchronized to shapeshifting, shatters, lotus vaults, and Overdrive.
 */
class HapticsController(context: Context) {
  @Volatile var enabled: Boolean = true

  private val vibrator: Vibrator? =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    } catch (_: Throwable) {
      null
    }

  fun onGameEvent(event: SoundEvent) {
    if (!enabled) return
    val v = vibrator ?: return
    if (!v.hasVibrator()) return

    try {
      when (event) {
        SoundEvent.Leap -> pulse(durationMs = 14L, amplitude = 70)
        is SoundEvent.Shift -> when (event.form) {
          ShiftForm.STRIDER -> pulse(durationMs = 16L, amplitude = 95)
          ShiftForm.ZEPHYR -> pulse(durationMs = 12L, amplitude = 60)
          ShiftForm.BASTION -> pulse(durationMs = 24L, amplitude = 165)
        }
        is SoundEvent.Mote -> pulse(durationMs = 8L, amplitude = 42)
        SoundEvent.SpringPad -> waveform(longArrayOf(0, 14, 18, 22), intArrayOf(0, 90, 0, 150))
        SoundEvent.PrismRing -> waveform(longArrayOf(0, 16, 16, 20), intArrayOf(0, 110, 0, 175))
        SoundEvent.Updraft -> pulse(durationMs = 26L, amplitude = 85)
        SoundEvent.Clutch -> waveform(longArrayOf(0, 12, 20, 18), intArrayOf(0, 120, 0, 185))
        SoundEvent.Shatter -> waveform(longArrayOf(0, 32, 18, 18), intArrayOf(0, 235, 0, 140))
        SoundEvent.OverdriveStart -> waveform(longArrayOf(0, 22, 16, 28, 14, 42), intArrayOf(0, 110, 0, 175, 0, 240))
        SoundEvent.SanctuaryGate -> waveform(longArrayOf(0, 18, 22, 26), intArrayOf(0, 95, 0, 145))
        SoundEvent.SparkRestored -> waveform(longArrayOf(0, 14, 18, 14), intArrayOf(0, 90, 0, 130))
        SoundEvent.Stumble -> waveform(longArrayOf(0, 42, 28, 36), intArrayOf(0, 210, 0, 170))
        SoundEvent.RunOver -> waveform(longArrayOf(0, 55, 35, 65), intArrayOf(0, 160, 0, 110))
      }
    } catch (_: Throwable) {
      // Ignore if hardware vibrator is restricted
    }
  }

  private fun pulse(durationMs: Long, amplitude: Int) {
    val v = vibrator ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
    } else {
      @Suppress("DEPRECATION")
      v.vibrate(durationMs)
    }
  }

  private fun waveform(timings: LongArray, amplitudes: IntArray) {
    val v = vibrator ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    } else {
      @Suppress("DEPRECATION")
      v.vibrate(timings, -1)
    }
  }
}
