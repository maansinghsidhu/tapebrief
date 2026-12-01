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
    private val sortedLines = script.lines.sortedBy { it.offsetMs }
    private var lineCursor = 0
    private var sampleIndex = 0L
    private val totalSamples = script.durationMs * sampleRate / 1_000L

    val isFinished: Boolean get() = sampleIndex >= totalSamples

    /** Fills [buffer] with the next block of samples; returns samples written (0 when finished). */
    fun read(buffer: ShortArray): Int {
        var written = 0
        var cachedSyllable = 0.0
        var cachedF0 = BASE_F0
        var cachedLineOffset = Long.MIN_VALUE
        var envCounter = 0

        while (written < buffer.size && sampleIndex < totalSamples) {
            val tMs = sampleIndex * 1_000L / sampleRate
            while (
                lineCursor < sortedLines.size &&
                tMs >= sortedLines[lineCursor].offsetMs + sortedLines[lineCursor].durationMs
            ) {
                lineCursor++
            }
            val line = sortedLines.getOrNull(lineCursor)?.takeIf { tMs >= it.offsetMs }
            val noiseFloor = (random.nextFloat() - 0.5f) * NOISE_FLOOR
            if (line == null) {
                buffer[written] = (noiseFloor * Short.MAX_VALUE).toInt().toShort()
            } else {
                if (line.offsetMs != cachedLineOffset || envCounter == 0) {
                    val local = (tMs - line.offsetMs).toDouble() / 1_000.0
                    cachedSyllable = 0.5 + 0.5 * sin(2 * PI * SYLLABLE_HZ * local - PI / 2)
                    cachedF0 = BASE_F0 + PITCH_SWING * sin(2 * PI * 0.7 * local + line.offsetMs)
                    cachedLineOffset = line.offsetMs
                    envCounter = ENVELOPE_STEP_SAMPLES
                }
                envCounter--
                val t = sampleIndex.toDouble() / sampleRate
                val fundamental = 2 * PI * cachedF0 * t
                val voiced = sin(fundamental) * 0.65 + sin(fundamental * 2.0) * 0.25
                val breath = (random.nextDouble() - 0.5) * 0.16
                val value = (voiced + breath) * cachedSyllable * AMPLITUDE + noiseFloor
                buffer[written] = (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            written++
            sampleIndex++
        }
        return written
    }

    /** Restarts from the beginning (the live bench loops the lecture). */
    fun rewind() {
        sampleIndex = 0L
        lineCursor = 0
    }

    private companion object {
        const val NOISE_FLOOR = 0.004f
        const val SYLLABLE_HZ = 4.2
        const val BASE_F0 = 145.0
        const val PITCH_SWING = 22.0
        const val AMPLITUDE = 0.42
        const val ENVELOPE_STEP_SAMPLES = 160
    }
}
