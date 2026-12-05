package io.appfactory.tapebrief.data.files

import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger

/** On-disk layout for a tape: `files/tapes/<folder>/{chunks/, levels.bin, audio.wav}`. */
class TapeFiles(private val root: File) {
    private val dirSeq = AtomicInteger(0)

    fun newTapeDir(stamp: Long): File =
        File(root, "tape_${stamp}_${dirSeq.incrementAndGet()}").apply { mkdirs() }

    fun chunkDir(tapeDir: File): File = File(tapeDir, "chunks")

    fun levelsFile(tapeDir: File): File = File(tapeDir, "levels.bin")

    fun audioFile(tapeDir: File): File = File(tapeDir, "audio.wav")

    fun exportDir(cacheDir: File): File = File(cacheDir, "exports").apply { mkdirs() }

    fun deleteTapeDir(tapeDir: File?) {
        if (tapeDir != null && tapeDir.canonicalPath.startsWith(root.canonicalPath)) tapeDir.deleteRecursively()
    }
}

/** Per-100ms level stream stored as one unsigned byte per frame, appended live and fsync'd with chunks. */
object LevelTrack {
    private const val SCALE = 255f

    fun encode(level: Float): Int = (level.coerceIn(0f, 1f) * SCALE).toInt()

    fun append(file: File, levels: List<Float>) {
        if (levels.isEmpty()) return
        file.parentFile?.mkdirs()
        FileOutputStream(file, true).use { out ->
            out.write(ByteArray(levels.size) { encode(levels[it]).toByte() })
            out.fd.sync()
        }
    }

    fun write(file: File, levels: List<Float>) {
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(levels.size) { encode(levels[it]).toByte() })
    }

    fun read(file: File): List<Float> {
        if (!file.exists()) return emptyList()
        return file.readBytes().map { (it.toInt() and 0xFF) / SCALE }
    }

    fun toCsv(levels: List<Float>): String = levels.joinToString(",") { encode(it).toString() }

    fun fromCsv(csv: String): List<Float> =
        if (csv.isBlank()) emptyList() else csv.split(",").mapNotNull { it.trim().toIntOrNull()?.div(SCALE) }
}
