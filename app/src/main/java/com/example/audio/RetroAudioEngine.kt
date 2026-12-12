package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
    JUMP,
    COIN,
    POWER_UP,
    FIREBALL,
    BRICK_BREAK,
    BLOCK_BUMP,
    STOMP,
    SHELL_KICK,
    SHRINK,
    STAGE_CLEAR,
    GAME_OVER
}

class RetroAudioEngine {
    @Volatile
    var soundEnabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    fun play(effect: SoundEffect) {
        if (!soundEnabled) return
        executor.execute {
            runCatching {
                val samples = synthesize(effect)
                playPcm(samples)
            }
        }
    }

    private fun synthesize(effect: SoundEffect): ShortArray {
        return when (effect) {
            SoundEffect.JUMP -> sweepSquare(260f, 620f, 0.14f, 0.24f)
            SoundEffect.COIN -> twoToneSquare(987.77f, 0.06f, 1318.51f, 0.16f, 0.25f)
            SoundEffect.POWER_UP -> arpeggioSquare(floatArrayOf(523f, 659f, 784f, 1046f, 1318f), 0.055f, 0.26f)
            SoundEffect.FIREBALL -> sweepSquare(780f, 240f, 0.09f, 0.22f)
            SoundEffect.BRICK_BREAK -> noiseBurst(0.14f, 0.28f)
            SoundEffect.BLOCK_BUMP -> sweepSquare(190f, 110f, 0.08f, 0.24f)
            SoundEffect.STOMP -> sweepSquare(420f, 160f, 0.10f, 0.26f)
            SoundEffect.SHELL_KICK -> twoToneSquare(340f, 0.04f, 540f, 0.07f, 0.24f)
            SoundEffect.SHRINK -> sweepSquare(540f, 180f, 0.26f, 0.26f)
            SoundEffect.STAGE_CLEAR -> arpeggioSquare(
                floatArrayOf(523f, 659f, 784f, 1046f, 784f, 1046f, 1318f, 1568f),
                0.085f,
                0.28f
            )
            SoundEffect.GAME_OVER -> arpeggioSquare(
                floatArrayOf(494f, 440f, 392f, 330f, 262f),
                0.13f,
                0.26f
            )
        }
    }

    private fun sweepSquare(startHz: Float, endHz: Float, durationSec: Float, gain: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - t).coerceIn(0f, 1f)
            val wave = if (sin(phase) >= 0.0) 1f else -1f
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun twoToneSquare(f1: Float, d1: Float, f2: Float, d2: Float, gain: Float): ShortArray {
        val n1 = (sampleRate * d1).toInt()
        val n2 = (sampleRate * d2).toInt()
        val out = ShortArray(n1 + n2)
        var phase = 0.0
        for (i in 0 until n1) {
            phase += 2.0 * PI * f1 / sampleRate
            val wave = if (sin(phase) >= 0.0) 1f else -1f
            out[i] = (wave * gain * Short.MAX_VALUE).toInt().toShort()
        }
        for (i in 0 until n2) {
            phase += 2.0 * PI * f2 / sampleRate
            val t = i.toFloat() / n2
            val env = (1f - t * 0.85f).coerceIn(0f, 1f)
            val wave = if (sin(phase) >= 0.0) 1f else -1f
            out[n1 + i] = (wave * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun arpeggioSquare(freqs: FloatArray, stepSec: Float, gain: Float): ShortArray {
        val stepSamples = (sampleRate * stepSec).toInt()
        val out = ShortArray(stepSamples * freqs.size)
        var phase = 0.0
        for (idx in freqs.indices) {
            val f = freqs[idx]
            val offset = idx * stepSamples
            for (i in 0 until stepSamples) {
                phase += 2.0 * PI * f / sampleRate
                val t = i.toFloat() / stepSamples
                val env = (1f - t * 0.45f).coerceIn(0f, 1f)
                val wave = if (sin(phase) >= 0.0) 1f else -1f
                out[offset + i] = (wave * env * gain * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun noiseBurst(durationSec: Float, gain: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var held = 0f
        for (i in 0 until count) {
            if (i % 6 == 0) {
                held = Random.nextFloat() * 2f - 1f
            }
            val env = 1f - (i.toFloat() / count)
            out[i] = (held * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = maxOf(minBuf, samples.size * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / sampleRate + 30L
            Thread.sleep(durationMs)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
