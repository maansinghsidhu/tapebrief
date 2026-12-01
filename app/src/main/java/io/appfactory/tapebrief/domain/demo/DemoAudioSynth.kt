package io.appfactory.tapebrief.domain.demo

import io.appfactory.tapebrief.domain.audio.WaveformMath
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders a deterministic "speech-like" PCM signal for a demo script: voiced syllable bursts during every
 * line and near-silence between lines. It lets the waveform, silence-skipping player, live recorder bench
 * and transcription pipeline be exercised on emulators and in unit tests with no microphone.
 */
class DemoAudioSynth(
    private val script: DemoScript,
    private val sampleRate: Int = WaveformMath.SAMPLE_RATE,
    seed: Int = script.key.hashCode(),
) {
    private val random = Random(seed)
    private var sampleIndex = 0L
    private val totalSamples = script.durationMs * sampleRate / 1_000L

    val isFinished: Boolean get() = sampleIndex >= totalSamples

    /** Fills [buffer] with the next block of samples; returns samples written (0 when finished). */
    fun read(buffer: ShortArray): Int {
        var written = 0
        while (written < buffer.size && sampleIndex < totalSamples) {
            buffer[written] = sampleAt(sampleIndex)
            written++
            sampleIndex++
        }
        return written
    }

    /** Restarts from the beginning (the live bench loops the lecture). */
    fun rewind() {
        sampleIndex = 0
    }

    private fun sampleAt(index: Long): Short {
        val tMs = index * 1_000L / sampleRate
        val line = script.lines.firstOrNull { tMs >= it.offsetMs && tMs < it.offsetMs + it.durationMs }
        val noiseFloor = (random.nextFloat() - 0.5f) * NOISE_FLOOR
        if (line == null) return (noiseFloor * Short.MAX_VALUE).toInt().toShort()
        val t = index.toDouble() / sampleRate
        val local = (tMs - line.offsetMs).toDouble() / 1_000.0
        val syllable = 0.5 + 0.5 * sin(2 * PI * SYLLABLE_HZ * local - PI / 2)
        val f0 = BASE_F0 + PITCH_SWING * sin(2 * PI * 0.7 * local + line.offsetMs)
        val voiced =
            sin(2 * PI * f0 * t) * 0.55 +
                sin(2 * PI * f0 * 2 * t) * 0.25 +
                sin(2 * PI * f0 * 3 * t) * 0.12
        val breath = (random.nextDouble() - 0.5) * 0.18
        val value = (voiced + breath) * syllable * AMPLITUDE + noiseFloor
        return (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }

    private companion object {
        const val NOISE_FLOOR = 0.004f
        const val SYLLABLE_HZ = 4.2
        const val BASE_F0 = 145.0
        const val PITCH_SWING = 22.0
        const val AMPLITUDE = 0.42
    }
}
