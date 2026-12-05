package io.appfactory.tapebrief.domain.audio

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Minimal PCM16 mono WAV reader / writer and crash-safe chunk stitcher. */
object WavCodec {
    const val HEADER_BYTES = 44

    fun header(
        dataBytes: Long,
        sampleRate: Int = WaveformMath.SAMPLE_RATE,
        channels: Int = 1,
        bitsPerSample: Int = 16,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        return ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt((dataBytes + HEADER_BYTES - 8).toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes.toInt())
        }.array()
    }

    /** Sorted `chunk_00001.pcm` files inside a recording's chunk directory. */
    fun chunkFiles(chunkDir: File): List<File> = chunkDir
        .listFiles { f -> f.isFile && f.name.startsWith("chunk_") && f.name.endsWith(".pcm") }
        ?.sortedBy { it.name }
        .orEmpty()

    /**
     * Concatenates every flushed PCM chunk into a single WAV. Used both on a clean stop and by crash
     * recovery, so a recording killed mid-lecture loses at most the last unflushed 5-second chunk.
     * Returns total audio duration in milliseconds.
     */
    fun stitch(chunkDir: File, outWav: File): Long {
        val chunks = chunkFiles(chunkDir)
        val dataBytes = chunks.sumOf { it.length() - it.length() % WaveformMath.BYTES_PER_SAMPLE }
        outWav.parentFile?.mkdirs()
        FileOutputStream(outWav).use { out ->
            out.write(header(dataBytes))
            val buffer = ByteArray(64 * 1024)
            chunks.forEach { chunk -> copyChunk(chunk, out, buffer) }
            out.fd.sync()
        }
        return WaveformMath.bytesToMs(dataBytes)
    }

    private fun copyChunk(chunk: File, out: FileOutputStream, buffer: ByteArray) {
        var remaining = chunk.length() - chunk.length() % WaveformMath.BYTES_PER_SAMPLE
        chunk.inputStream().use { input ->
            while (remaining > 0) {
                val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (read <= 0) break
                out.write(buffer, 0, read)
                remaining -= read
            }
        }
    }

    /** Writes raw PCM16 samples as a WAV file. */
    fun writeWav(samples: ShortArray, outWav: File) {
        outWav.parentFile?.mkdirs()
        val bytes = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { bytes.putShort(it) }
        FileOutputStream(outWav).use { out ->
            out.write(header(samples.size * 2L))
            out.write(bytes.array())
        }
    }

    private const val MAX_WINDOW_BYTES = 16 * 1024 * 1024L

    /** Reads PCM16 samples from a WAV between [fromMs] and [toMs]. */
    fun readWindow(wav: File, fromMs: Long, toMs: Long): ShortArray {
        if (!wav.isFile || wav.length() < HEADER_BYTES) return ShortArray(0)
        RandomAccessFile(wav, "r").use { raf ->
            val fileLen = raf.length()
            if (fileLen < HEADER_BYTES) return ShortArray(0)
            val dataLen = (fileLen - HEADER_BYTES).coerceAtLeast(0)
            val start = WaveformMath.msToByteOffset(fromMs).coerceIn(0, dataLen)
            val rawEnd = WaveformMath.msToByteOffset(toMs).coerceIn(start, dataLen)
            val end = minOf(rawEnd, start + MAX_WINDOW_BYTES)
            val byteCount = (end - start).toInt()
            if (byteCount <= 0) return ShortArray(0)
            val bytes = ByteArray(byteCount)
            raf.seek(HEADER_BYTES + start)
            raf.readFully(bytes)
            val shorts = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            return shorts
        }
    }

    /** Computes per-100ms levels for an entire WAV (used for imported/recovered tapes). */
    fun levels(wav: File, frameMs: Long = WaveformMath.LEVEL_FRAME_MS): List<Float> {
        val frameSamples = (WaveformMath.SAMPLE_RATE * frameMs / 1_000L).toInt()
        val out = mutableListOf<Float>()
        wav.inputStream().buffered().use { input ->
            input.readNBytesCompat(ByteArray(HEADER_BYTES))
            val bytes = ByteArray(frameSamples * 2)
            val shorts = ShortArray(frameSamples)
            var read = input.readNBytesCompat(bytes)
            while (read > 0) {
                val count = read / 2
                ByteBuffer
                    .wrap(bytes, 0, count * 2)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .asShortBuffer()
                    .get(shorts, 0, count)
                out += WaveformMath.level(shorts, count)
                read = if (read < bytes.size) 0 else input.readNBytesCompat(bytes)
            }
        }
        return out
    }

    private fun java.io.InputStream.readNBytesCompat(target: ByteArray): Int {
        var total = 0
        while (total < target.size) {
            val r = read(target, total, target.size - total)
            if (r < 0) break
            total += r
        }
        return total
    }
}

/**
 * Crash-safe PCM writer: samples are appended to the current chunk and the chunk is fsync'd and rotated
 * every [chunkMs] (5 s by default). Pure java.io so it is fully JVM-testable.
 */
class ChunkedPcmWriter(
    private val chunkDir: File,
    private val chunkMs: Long = 5_000L,
    private val sampleRate: Int = WaveformMath.SAMPLE_RATE,
) {
    private val samplesPerChunk = sampleRate * chunkMs / 1_000L
    private var stream: FileOutputStream? = null
    private var samplesInChunk = 0L
    private var chunkIndex = WavCodec.chunkFiles(chunkDir).size
    var totalSamples: Long = WavCodec.chunkFiles(chunkDir).sumOf { it.length() / 2 }
        private set

    val flushedChunks: Int get() = WavCodec.chunkFiles(chunkDir).size

    val elapsedMs: Long get() = totalSamples * 1_000L / sampleRate

    fun write(samples: ShortArray, count: Int = samples.size) {
        var offset = 0
        while (offset < count) {
            val out = stream ?: openNext()
            val room = (samplesPerChunk - samplesInChunk).toInt()
            val n = minOf(room, count - offset)
            val bytes = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (i in offset until offset + n) bytes.putShort(samples[i])
            out.write(bytes.array())
            samplesInChunk += n
            totalSamples += n
            offset += n
            if (samplesInChunk >= samplesPerChunk) rotate()
        }
    }

    /** Flushes and fsyncs the current chunk so it survives process death. */
    fun flush() {
        stream?.let {
            it.flush()
            it.fd.sync()
        }
    }

    fun close() {
        flush()
        stream?.close()
        stream = null
    }

    private fun rotate() {
        close()
        samplesInChunk = 0
    }

    private fun openNext(): FileOutputStream {
        chunkDir.mkdirs()
        chunkIndex += 1
        val file = File(chunkDir, String.format(java.util.Locale.US, "chunk_%05d.pcm", chunkIndex))
        return FileOutputStream(file, true).also { stream = it }
    }
}
