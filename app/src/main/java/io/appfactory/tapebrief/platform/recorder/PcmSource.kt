package io.appfactory.tapebrief.platform.recorder

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoAudioSynth
import io.appfactory.tapebrief.domain.demo.DemoScript
import io.appfactory.tapebrief.domain.demo.DemoScripts
import java.io.Closeable

/** Abstracts PCM16 mono audio capture so hardware mic and emulator bench share one recording pipeline. */
interface PcmSource : Closeable {
    fun start()

    fun read(buffer: ShortArray): Int

    fun stop()
}

/** Live microphone source capturing 16 kHz mono PCM16 frames via AudioRecord. */
class MicPcmSource(private val sampleRate: Int = WaveformMath.SAMPLE_RATE) : PcmSource {
    private var audioRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    override fun start() {
        val existing = audioRecord
        if (existing != null) {
            if (existing.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                existing.startRecording()
            }
            return
        }
        val minBuf =
            AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        val bufferBytes = maxOf(minBuf * 2, sampleRate * WaveformMath.BYTES_PER_SAMPLE / 5)
        val record =
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes,
            )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            error("Microphone hardware could not be initialized.")
        }
        audioRecord = record
        record.startRecording()
    }

    override fun read(buffer: ShortArray): Int {
        val record = audioRecord ?: return 0
        return record.read(buffer, 0, buffer.size)
    }

    override fun stop() {
        runCatching {
            val record = audioRecord
            if (record != null && record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                record.stop()
            }
        }
    }

    override fun close() {
        stop()
        runCatching { audioRecord?.release() }
        audioRecord = null
    }
}

/**
 * Real-time-paced synthetic PCM source backed by [DemoAudioSynth] so the live recorder,
 * scrolling waveform, bookmarks, and 5-second crash-safe flushing run on emulators without a mic.
 */
class SyntheticPcmSource(
    script: DemoScript = DemoScripts.lecture,
    private val sampleRate: Int = WaveformMath.SAMPLE_RATE,
    private val realTimePaced: Boolean = true,
) : PcmSource {
    private val synth = DemoAudioSynth(script, sampleRate)

    @Volatile
    private var running = false

    override fun start() {
        running = true
    }

    override fun read(buffer: ShortArray): Int {
        if (!running) return 0
        if (synth.isFinished) {
            synth.rewind()
        }
        val readCount = synth.read(buffer)
        if (realTimePaced && readCount > 0) {
            val frameMs = (readCount * 1_000L / sampleRate).coerceAtLeast(10L)
            try {
                Thread.sleep(frameMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return 0
            }
        }
        return readCount
    }

    override fun stop() {
        running = false
    }

    override fun close() {
        running = false
    }
}
