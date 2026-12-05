package io.appfactory.tapebrief.platform.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.data.repository.PREVIEW_WAVEFORM_BUCKETS
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Decodes local audio files (WAV, M4A, MP3, OGG, FLAC) shared or picked by the user into
 * 16 kHz mono PCM16 WAV + per-100 ms level stream for offline playback, transcription, and briefs.
 */
class AudioImporter(private val context: Context, private val dao: TapeDao, private val files: TapeFiles) {
    suspend fun importUri(uri: Uri, kind: TapeKind = TapeKind.LECTURE): Result<Long> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val dir = files.newTapeDir(now)
        runCatching {
            val outWav = files.audioFile(dir)
            val title = resolveDisplayName(uri)
            val pcmSamples = decodeToMono16k(uri)
            require(pcmSamples.isNotEmpty()) { "Audio file contained no decodable audio frames." }

            WavCodec.writeWav(pcmSamples, outWav)
            val durationMs = WaveformMath.bytesToMs(pcmSamples.size * 2L)
            val frameSamples = (WaveformMath.SAMPLE_RATE * WaveformMath.LEVEL_FRAME_MS / 1_000L).toInt()
            val levels =
                (pcmSamples.indices step frameSamples).map { start ->
                    val chunk = pcmSamples.copyOfRange(start, minOf(pcmSamples.size, start + frameSamples))
                    WaveformMath.level(chunk)
                }
            LevelTrack.write(files.levelsFile(dir), levels)

            dao.insertTape(
                TapeEntity(
                    title = title,
                    kind = kind.name,
                    status = TapeStatus.SAVED.name,
                    createdAtMillis = now,
                    durationMs = durationMs,
                    audioPath = outWav.absolutePath,
                    chunkDir = null,
                    waveformCsv = LevelTrack.toCsv(WaveformMath.downsample(levels, PREVIEW_WAVEFORM_BUCKETS)),
                    note = "Imported audio · ready for local transcription",
                ),
            )
        }.onFailure {
            files.deleteTapeDir(dir)
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        val raw =
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "Imported Tape"
        return raw.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { "Imported Tape" }
    }

    private fun decodeToMono16k(uri: Uri): ShortArray {
        val temp = File.createTempFile("import_", ".audio", context.cacheDir)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { out -> copyBounded(input, out, MAX_IMPORT_BYTES) }
            } ?: error("Cannot open audio URI.")
            decodeFileWithExtractor(temp)
        } finally {
            temp.delete()
        }
    }

    private fun copyBounded(input: java.io.InputStream, out: FileOutputStream, maxBytes: Long) {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "Audio file exceeds the 96 MB import limit." }
            out.write(buffer, 0, read)
        }
    }

    private fun decodeFileWithExtractor(file: File): ShortArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val trackIndex = selectAudioTrack(extractor) ?: error("No audio track found in file.")
            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Unknown audio MIME type.")
            var srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var srcChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val (monoSamples, finalRate) = runDecodeLoop(codec, extractor, srcRate, srcChannels)
            return resampleTo16k(monoSamples, finalRate)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun runDecodeLoop(
        codec: MediaCodec,
        extractor: MediaExtractor,
        initialRate: Int,
        initialChannels: Int,
    ): Pair<ShortArray, Int> {
        var srcRate = initialRate
        var srcChannels = initialChannels
        val monoSamples = ShortSampleBuffer(srcRate.coerceAtMost(48_000) * 10)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var idleIterations = 0

        while (!outputDone) {
            var progressed = false
            if (!inputDone) {
                val fed = feedInput(codec, extractor)
                if (fed) {
                    inputDone = true
                    progressed = true
                }
            }
            val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
            if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                progressed = true
                val outFmt = codec.outputFormat
                if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    srcRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                }
            } else if (outIndex >= 0) {
                progressed = true
                outputDone = drainOutputBuffer(codec, outIndex, info, srcChannels, monoSamples)
            }
            if (progressed) {
                idleIterations = 0
            } else {
                idleIterations++
                require(idleIterations < MAX_IDLE_ITERATIONS) { "Audio decoder timed out on malformed stream." }
            }
        }
        return monoSamples.toShortArray() to srcRate
    }

    private fun drainOutputBuffer(
        codec: MediaCodec,
        outIndex: Int,
        info: MediaCodec.BufferInfo,
        channels: Int,
        out: ShortSampleBuffer,
    ): Boolean {
        val outBuf = codec.getOutputBuffer(outIndex)
        if (outBuf != null && info.size > 0) {
            appendMonoPcm(outBuf, info, channels, out)
        }
        codec.releaseOutputBuffer(outIndex, false)
        return (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
    }

    private fun selectAudioTrack(extractor: MediaExtractor): Int? =
        (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }

    private fun feedInput(codec: MediaCodec, extractor: MediaExtractor): Boolean {
        val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
        if (inIndex < 0) return false
        val inBuf = codec.getInputBuffer(inIndex) ?: return false
        val size = extractor.readSampleData(inBuf, 0)
        return if (size < 0) {
            codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            true
        } else {
            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
            extractor.advance()
            false
        }
    }

    private fun appendMonoPcm(buf: ByteBuffer, info: MediaCodec.BufferInfo, channels: Int, out: ShortSampleBuffer) {
        val slice = buf.duplicate().apply {
            position(info.offset)
            limit(info.offset + info.size)
            order(ByteOrder.LITTLE_ENDIAN)
        }
        val shorts = ShortArray(info.size / 2)
        slice.asShortBuffer().get(shorts)
        if (channels == 1) {
            out.addAll(shorts)
        } else {
            var i = 0
            while (i + channels <= shorts.size) {
                var sum = 0
                for (c in 0 until channels) sum += shorts[i + c]
                out.add((sum / channels).toShort())
                i += channels
            }
        }
    }

    private fun resampleTo16k(input: ShortArray, srcRate: Int): ShortArray {
        if (input.isEmpty() || srcRate <= 0) return ShortArray(0)
        if (srcRate == WaveformMath.SAMPLE_RATE) return input
        val ratio = srcRate.toDouble() / WaveformMath.SAMPLE_RATE
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        return ShortArray(outLen) { i ->
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, input.lastIndex)
            val frac = srcPos - idx0
            (input[idx0] * (1.0 - frac) + input[idx1] * frac).toInt().toShort()
        }
    }

    private class ShortSampleBuffer(initialCapacity: Int) {
        private var data = ShortArray(initialCapacity.coerceAtLeast(MIN_BUFFER_CAPACITY))
        private var size = 0

        fun add(sample: Short) {
            ensureCapacity(size + 1)
            data[size++] = sample
        }

        fun addAll(samples: ShortArray) {
            if (samples.isEmpty()) return
            ensureCapacity(size + samples.size)
            System.arraycopy(samples, 0, data, size, samples.size)
            size += samples.size
        }

        fun toShortArray(): ShortArray = data.copyOf(size)

        private fun ensureCapacity(required: Int) {
            require(required <= MAX_MONO_SAMPLES) { "Decoded audio exceeds maximum supported length." }
            if (required <= data.size) return
            var next = data.size * 2
            while (next < required) {
                next = if (next >= MAX_MONO_SAMPLES / 2) MAX_MONO_SAMPLES else next * 2
            }
            data = data.copyOf(next)
        }
    }

    private companion object {
        const val TIMEOUT_US = 10_000L
        const val MIN_BUFFER_CAPACITY = 1024
        const val COPY_BUFFER_BYTES = 16 * 1024
        const val MAX_IMPORT_BYTES = 96L * 1024L * 1024L
        const val MAX_MONO_SAMPLES = 48_000_000
        const val MAX_IDLE_ITERATIONS = 5_000
    }
}
