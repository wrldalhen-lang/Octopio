package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural arcade synthesizer — zero external audio files needed.
 */
class SoundEffects {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  @Volatile var enabled: Boolean = true
  private var lastShotTimeMs: Long = 0L

  private val sampleRate = 22050

  fun play(event: GameEvent) {
    if (!enabled) return
    val now = System.currentTimeMillis()
    when (event) {
      GameEvent.SHOT_HARPOON -> {
        if (now - lastShotTimeMs < 75L) return
        lastShotTimeMs = now
        playSweep(680.0, 290.0, 0.065, 0.10)
      }
      GameEvent.SHOT_SPREAD -> {
        if (now - lastShotTimeMs < 85L) return
        lastShotTimeMs = now
        playSweep(820.0, 340.0, 0.08, 0.11)
      }
      GameEvent.SHOT_LASER -> {
        if (now - lastShotTimeMs < 95L) return
        lastShotTimeMs = now
        playSweep(1180.0, 460.0, 0.11, 0.13, harmonic = true)
      }
      GameEvent.SHOT_NOVA -> {
        if (now - lastShotTimeMs < 95L) return
        lastShotTimeMs = now
        playSweep(520.0, 980.0, 0.10, 0.11, harmonic = true)
      }
      GameEvent.OCTOPUS_HIT -> playSweep(260.0, 140.0, 0.04, 0.08)
      GameEvent.OCTOPUS_POP -> playPop()
      GameEvent.POWERUP_PICKUP -> playArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), 0.055, 0.18)
      GameEvent.SHIELD_BREAK -> playSweep(420.0, 110.0, 0.22, 0.20, harmonic = true)
      GameEvent.SHIP_HIT -> playSweep(190.0, 58.0, 0.24, 0.24)
      GameEvent.SONAR_PULSE -> playSweep(940.0, 180.0, 0.36, 0.24, harmonic = true)
      GameEvent.LEVEL_CLEAR -> playArpeggio(listOf(392.0, 523.25, 659.25, 783.99), 0.085, 0.20)
      GameEvent.BOSS_DEFEATED -> playArpeggio(listOf(261.63, 392.0, 523.25, 659.25, 783.99, 1046.5), 0.09, 0.24)
      GameEvent.GAME_OVER -> playArpeggio(listOf(330.0, 261.63, 220.0, 146.83), 0.12, 0.20)
    }
  }

  private fun playSweep(
    startFreq: Double,
    endFreq: Double,
    durationSec: Double,
    volume: Double,
    harmonic: Boolean = false,
  ) {
    scope.launch {
      val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
      val samples = ShortArray(count)
      var phase = 0.0
      for (i in 0 until count) {
        val t = i.toDouble() / count
        val freq = startFreq + (endFreq - startFreq) * t
        phase += 2.0 * PI * freq / sampleRate
        val env = exp(-t * 3.5) * (1.0 - t * 0.65)
        var wave = sin(phase)
        if (harmonic) wave = (wave + 0.4 * sin(phase * 1.98)) / 1.4
        samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
      writePcm(samples)
    }
  }

  private fun playPop() {
    scope.launch {
      val count = (sampleRate * 0.11).toInt()
      val samples = ShortArray(count)
      var phase = 0.0
      for (i in 0 until count) {
        val t = i.toDouble() / count
        val freq = 340.0 * exp(-t * 2.2) + 95.0
        phase += 2.0 * PI * freq / sampleRate
        val env = (1.0 - t) * exp(-t * 4.0)
        samples[i] = (sin(phase) * env * 0.2 * Short.MAX_VALUE).toInt().toShort()
      }
      writePcm(samples)
    }
  }

  private fun playArpeggio(notes: List<Double>, stepSec: Double, volume: Double) {
    scope.launch {
      val stepCount = (sampleRate * stepSec).toInt().coerceAtLeast(1)
      val total = stepCount * notes.size
      val samples = ShortArray(total)
      var phase = 0.0
      for (nIdx in notes.indices) {
        val freq = notes[nIdx]
        for (i in 0 until stepCount) {
          val global = nIdx * stepCount + i
          val localT = i.toDouble() / stepCount
          phase += 2.0 * PI * freq / sampleRate
          val env = (1.0 - localT * 0.55) * exp(-localT * 1.6)
          samples[global] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
      }
      writePcm(samples)
    }
  }

  private fun writePcm(samples: ShortArray) {
    runCatching {
      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
      val bufBytes = maxOf(minBuf, samples.size * 2)
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(bufBytes)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
      track.write(samples, 0, samples.size)
      track.play()
      Thread.sleep(((samples.size * 1000L) / sampleRate) + 40L)
      track.release()
    }
  }

  fun release() {
    scope.cancel()
  }
}
