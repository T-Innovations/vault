package com.tinnovations.vault.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural sound effects for Vault.
 *
 * The original web build calls into the Web Audio API to synthesize blips,
 * clicks, and chords on the fly. This is the Kotlin equivalent: short
 * 16-bit PCM buffers rendered into [AudioTrack] in MODE_STATIC. Doing it
 * this way keeps the APK ~tiny (no audio assets) and means there are no
 * encoded media decoders / DRM paths in the call stack — useful when
 * answering Play Console's content-rating and permissions questionnaires.
 *
 * No microphone, no audio capture, no streaming. Just outbound tones.
 */
class SoundEngine {

    private val sampleRate = 44_100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var winLoseJob: Job? = null

    fun release() {
        scope.cancel()
    }

    // ── Public sound effects ───────────────────────────────────────────

    fun digit() = play(tone(freq = 880.0, durationMs = 80, type = WaveType.Sine, peak = 0.18f))

    fun delete() = play(tone(freq = 440.0, durationMs = 70, type = WaveType.Sine, peak = 0.15f))

    fun submit() {
        play(
            mix(
                tone(220.0, 140, WaveType.Sine, peak = 0.22f),
                tone(330.0, 120, WaveType.Triangle, peak = 0.14f),
            )
        )
    }

    fun exact(count: Int) {
        val freqs = doubleArrayOf(
            523.0, 659.0, 784.0, 988.0, 1175.0,
            1397.0, 1568.0, 1760.0, 1976.0, 2349.0,
        )
        val n = count.coerceIn(1, freqs.size)
        scope.launch {
            for (i in 0 until n) {
                play(tone(freqs[i], 160, WaveType.Sine, peak = 0.2f))
                delay(70)
            }
        }
    }

    fun misplaced() = play(tone(392.0, 110, WaveType.Triangle, peak = 0.18f))

    fun wrong() = play(tone(165.0, 200, WaveType.Sine, peak = 0.18f, sustain = 0.7f))

    fun win() {
        winLoseJob?.cancel()
        winLoseJob = scope.launch {
            play(tone(110.0, 420, WaveType.Sine, peak = 0.26f, attack = 0.01f, sustain = 0.6f))
            delay(250)
            play(chord(440, doubleArrayOf(523.0, 659.0, 784.0)))
            delay(360)
            play(chord(440, doubleArrayOf(659.0, 784.0, 988.0)))
        }
    }

    fun lose() {
        winLoseJob?.cancel()
        winLoseJob = scope.launch {
            play(tone(196.0, 380, WaveType.Sine, peak = 0.22f, sustain = 0.5f))
            delay(60)
            play(tone(147.0, 540, WaveType.Sine, peak = 0.24f, sustain = 0.5f))
        }
    }

    fun unlock() {
        scope.launch {
            val notes = doubleArrayOf(659.0, 784.0, 988.0, 1175.0, 1397.0, 1568.0)
            for (n in notes) {
                play(tone(n, 200, WaveType.Sine, peak = 0.2f))
                delay(80)
            }
        }
    }

    /**
     * Alarm siren — a gentle two-tone wail played when the player trips the
     * alarm (runs out of attempts). Short, sine-based, modest volume so it
     * reads as "alarm" without being grating. Mirrors iOS SoundEngine.siren().
     */
    fun siren() {
        scope.launch {
            val lo = 600.0
            val hi = 845.0
            val stepMs = 190
            val toneMs = (stepMs * 0.92).toInt()
            repeat(4) {
                play(tone(lo, toneMs, WaveType.Sine, peak = 0.11f))
                delay(stepMs.toLong())
                play(tone(hi, toneMs, WaveType.Sine, peak = 0.11f))
                delay(stepMs.toLong())
            }
        }
    }

    /** Soft blip for an incoming chat message. Mirrors iOS SoundEngine.chat(). */
    fun chat() = play(tone(660.0, 60, WaveType.Sine, peak = 0.06f))

    // ── Synthesis primitives ───────────────────────────────────────────

    private enum class WaveType { Sine, Triangle }

    /**
     * Render one tone into a normalized float buffer with a simple ADS-R
     * envelope. The numbers are chosen to match the JS build's voicing.
     */
    private fun tone(
        freq: Double,
        durationMs: Int,
        type: WaveType,
        peak: Float = 0.2f,
        attack: Float = 0.005f,   // seconds
        decay: Float = 0.0f,
        sustain: Float = 1.0f,
        release: Float = 0.05f,
    ): FloatArray {
        val totalSeconds = durationMs / 1000.0 + release
        val totalSamples = (totalSeconds * sampleRate).toInt().coerceAtLeast(8)
        val out = FloatArray(totalSamples)
        val omega = 2.0 * PI * freq / sampleRate
        val attackSamples = (attack * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (decay * sampleRate).toInt()
        val mainSamples = (durationMs / 1000.0 * sampleRate).toInt()
        val releaseSamples = (release * sampleRate).toInt().coerceAtLeast(1)

        for (i in 0 until totalSamples) {
            val phase = i * omega
            val raw = when (type) {
                WaveType.Sine -> sin(phase)
                WaveType.Triangle -> {
                    // Triangle from sine — cheap and band-limited enough.
                    val s = sin(phase)
                    (2.0 / PI) * Math.asin(s.coerceIn(-1.0, 1.0))
                }
            }
            val envelope: Float = when {
                i < attackSamples -> i.toFloat() / attackSamples
                i < attackSamples + decaySamples -> {
                    val t = (i - attackSamples).toFloat() / decaySamples.coerceAtLeast(1)
                    1f + (sustain - 1f) * t
                }
                i < mainSamples -> sustain
                else -> {
                    // Exponential tail-out — same shape as the JS exponentialRampTo.
                    val t = (i - mainSamples).toFloat() / releaseSamples
                    sustain * exp(-6.0 * t).toFloat()
                }
            }
            out[i] = (raw.toFloat() * envelope * peak).coerceIn(-1f, 1f)
        }
        return out
    }

    /** Sum two equal-length-or-padded buffers, clamped to [-1, 1]. */
    private fun mix(a: FloatArray, b: FloatArray): FloatArray {
        val n = maxOf(a.size, b.size)
        val out = FloatArray(n)
        for (i in 0 until n) {
            val sa = if (i < a.size) a[i] else 0f
            val sb = if (i < b.size) b[i] else 0f
            out[i] = (sa + sb).coerceIn(-1f, 1f)
        }
        return out
    }

    /** Play several frequencies as a single short chord. */
    private fun chord(durationMs: Int, freqs: DoubleArray): FloatArray {
        var acc = FloatArray(0)
        for (f in freqs) {
            val t = tone(f, durationMs, WaveType.Sine, peak = 0.13f, attack = 0.02f, sustain = 1f, release = 0.4f)
            acc = if (acc.isEmpty()) t else mix(acc, t)
        }
        return acc
    }

    private fun play(buffer: FloatArray) {
        // Convert float [-1, 1] to 16-bit PCM short.
        val pcm = ShortArray(buffer.size)
        for (i in buffer.indices) {
            pcm[i] = (buffer[i] * 32_000).toInt().coerceIn(-32_000, 32_000).toShort()
        }
        // Build and start the track on a worker — AudioTrack.write blocks.
        scope.launch {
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                // AudioTrack will auto-release after STATIC playback finishes;
                // give it a beat then dispose.
                val ms = (pcm.size * 1000L) / sampleRate + 80
                delay(ms)
            } catch (t: Throwable) {
                // Audio is best-effort — never let a glitch crash the game.
            } finally {
                try { track.release() } catch (_: Throwable) { }
            }
        }
    }

    // For use from the (silent) AudioManager-based focus check, if needed
    // in the future. Stubbed today — we never request audio focus because
    // SFX are short and non-essential.
    @Suppress("unused")
    private val _audioManagerHook: Class<AudioManager> = AudioManager::class.java
}
