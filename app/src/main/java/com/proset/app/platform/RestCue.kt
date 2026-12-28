package com.proset.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

class RestCue(private val context: Context) {

    fun alertSetComplete(style: String) {
        play(style, rest = false)
    }

    fun alertRestOver(style: String) {
        play(style, rest = true)
    }

    fun alertRep(style: String) {
        if (style == "off") return
        vibrate(longArrayOf(0, 18), 18)
        thread(name = "proset-rep") {
            runCatching {
                playNotes(listOf(CueNote(880.0, 48, Wave.TRIANGLE)))
            }
        }
    }

    fun preview(style: String) {
        play(style, rest = true)
    }

    private fun play(style: String, rest: Boolean) {
        if (style == "off") return
        vibrate(
            if (rest) longArrayOf(0, 40, 50, 90, 40, 160) else longArrayOf(0, 30),
            if (rest) 220 else 40
        )
        thread(name = "proset-cue") {
            runCatching { playNotes(notesFor(style, rest)) }
        }
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE }

    private data class CueNote(
        val freq: Double,
        val ms: Int,
        val wave: Wave = Wave.SINE,
        val decay: Boolean = false
    )

    private fun notesFor(style: String, rest: Boolean): List<CueNote> = when (style) {
        "chime" -> if (rest) listOf(
            CueNote(1047.0, 320, Wave.SINE, decay = true),
            CueNote(0.0, 220),
            CueNote(784.0, 480, Wave.SINE, decay = true)
        ) else listOf(
            CueNote(1047.0, 200, Wave.SINE, decay = true),
            CueNote(0.0, 90),
            CueNote(784.0, 280, Wave.SINE, decay = true)
        )
        "pulse" -> if (rest) listOf(
            CueNote(196.0, 90, Wave.SQUARE),
            CueNote(0.0, 50),
            CueNote(392.0, 180, Wave.SQUARE)
        ) else listOf(CueNote(392.0, 100, Wave.SQUARE))
        else -> if (rest) listOf(
            CueNote(523.0, 55, Wave.TRIANGLE),
            CueNote(659.0, 55, Wave.TRIANGLE),
            CueNote(784.0, 55, Wave.TRIANGLE),
            CueNote(1046.0, 110, Wave.TRIANGLE)
        ) else listOf(
            CueNote(659.0, 50, Wave.TRIANGLE),
            CueNote(1046.0, 90, Wave.TRIANGLE)
        )
    }

    private fun playNotes(notes: List<CueNote>) {
        val rate = 22050
        val pcm = notes.flatMap { note -> tone(note, rate).asList() }.toShortArray()
        if (pcm.isEmpty()) return
        val minBytes = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(pcm.size * 2)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(rate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(minBytes)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        val ms = (pcm.size * 1000L / rate) + 40
        Thread.sleep(ms)
        track.stop()
        track.release()
    }

    private fun tone(note: CueNote, rate: Int): ShortArray {
        val n = (rate * note.ms / 1000.0).toInt().coerceAtLeast(1)
        if (note.freq <= 0.0) return ShortArray(n)
        val fade = (n * 0.14).toInt().coerceAtLeast(12)
        val attack = (n * 0.08).toInt().coerceAtLeast(8)
        return ShortArray(n) { i ->
            val env = if (note.decay) {
                when {
                    i < attack -> i / attack.toDouble()
                    else -> exp(-3.2 * (i - attack) / (n - attack).coerceAtLeast(1).toDouble())
                }
            } else {
                when {
                    i < fade -> i / fade.toDouble()
                    i > n - fade -> (n - i).coerceAtLeast(0) / fade.toDouble()
                    else -> 1.0
                }
            }
            val osc = sample(note.freq, i, rate, note.wave)
            (osc * 0.28 * env * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun sample(freq: Double, i: Int, rate: Int, wave: Wave): Double {
        val phase = 2.0 * PI * freq * i / rate
        return when (wave) {
            Wave.SINE -> sin(phase)
            Wave.TRIANGLE -> {
                val p = ((i * freq / rate) % 1.0 + 1.0) % 1.0
                1.0 - 4.0 * abs(p - 0.5)
            }
            Wave.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
        }
    }

    private fun vibrate(timings: LongArray, fallbackMs: Long) {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(fallbackMs)
        }
    }
}
