package io.appfactory.tapebrief.platform.stt

import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.SilenceSpan
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import io.appfactory.tapebrief.domain.nlp.TextNlp
import io.appfactory.tapebrief.domain.stt.EngineFamily
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.coroutineContext

/** Input to a transcription run. All audio is local; engines never open a network connection. */
data class TranscriptionJob(
    val wav: File,
    val durationMs: Long,
    val silences: List<SilenceSpan>,
    val demoKey: String? = null,
)

/** Modular on-device speech-to-text bridge. */
interface SpeechToTextEngine {
    val family: EngineFamily
    val label: String

    suspend fun transcribe(job: TranscriptionJob, onProgress: (Float) -> Unit = {}): List<TranscriptSegment>
}

/**
 * Vosk (Kaldi) offline recognizer — Apache-2.0, bundled native runtime, works on every ABI with zero network.
 * Streams the WAV in 200 ms blocks; Vosk's endpointer yields natural utterance segments with word timings.
 */
class VoskEngine(private val modelDir: File, private val modelName: String) : SpeechToTextEngine {
    override val family: EngineFamily = EngineFamily.VOSK
    override val label: String = "Vosk offline · $modelName"

    override suspend fun transcribe(job: TranscriptionJob, onProgress: (Float) -> Unit): List<TranscriptSegment> {
        val segments = mutableListOf<TranscriptSegment>()
        org.vosk.LibVosk.setLogLevel(org.vosk.LogLevel.WARNINGS)
        org.vosk.Model(modelDir.absolutePath).use { model ->
            org.vosk.Recognizer(model, WaveformMath.SAMPLE_RATE.toFloat()).use { recognizer ->
                recognizer.setWords(true)
                decodeLoop(recognizer, job, onProgress, segments)
            }
        }
        return segments
    }

    private suspend fun decodeLoop(
        recognizer: org.vosk.Recognizer,
        job: TranscriptionJob,
        onProgress: (Float) -> Unit,
        segments: MutableList<TranscriptSegment>,
    ) {
        var position = 0L
        while (position < job.durationMs) {
            coroutineContext.ensureActive()
            val samples = WavCodec.readWindow(job.wav, position, position + BLOCK_MS)
            if (samples.isEmpty()) break
            if (recognizer.acceptWaveForm(samples, samples.size)) {
                parseVosk(recognizer.result)?.let(segments::add)
            }
            position += BLOCK_MS
            onProgress((position.toFloat() / job.durationMs).coerceIn(0f, 1f))
        }
        parseVosk(recognizer.finalResult)?.let(segments::add)
    }

    private companion object {
        const val BLOCK_MS = 200L
        const val MS = 1_000.0

        fun parseVosk(json: String): TranscriptSegment? {
            val obj = runCatching { JSONObject(json) }.getOrNull() ?: return null
            val text = obj.optString("text").trim()
            val words = obj.optJSONArray("result")
            if (text.isEmpty() || words == null || words.length() == 0) return null
            val start = (words.getJSONObject(0).optDouble("start") * MS).toLong()
            val end = (words.getJSONObject(words.length() - 1).optDouble("end") * MS).toLong()
            return TranscriptSegment(tapeId = 0, startMs = start, endMs = end, text = punctuate(text))
        }
    }
}

/** Adds sentence casing and a terminal period to raw lowercase ASR output. */
fun punctuate(raw: String): String {
    val text = raw.trim().replace(Regex("\\s+"), " ").replace(Regex("\\bi\\b"), "I")
    if (text.isEmpty()) return text
    val capped = TextNlp.capitalize(text)
    return if (capped.last() in ".?!") capped else "$capped."
}

/**
 * whisper.cpp JNI bridge. The native module (`libwhisper_jni.so`) is optional and shipped separately; when it
 * is absent [isNativeAvailable] is false and the registry falls back to Vosk.
 */
class WhisperCppEngine(private val modelFile: File) : SpeechToTextEngine {
    override val family: EngineFamily = EngineFamily.WHISPER
    override val label: String = "Whisper.cpp · ${modelFile.nameWithoutExtension}"

    override suspend fun transcribe(job: TranscriptionJob, onProgress: (Float) -> Unit): List<TranscriptSegment> {
        check(isNativeAvailable) { "whisper.cpp native module is not installed" }
        val windows = WaveformMath.audibleWindows(job.silences, job.durationMs)
        return windows.mapIndexedNotNull { index, window ->
            coroutineContext.ensureActive()
            val pcm = WavCodec.readWindow(job.wav, window.startMs, window.endMs)
            val floats = FloatArray(pcm.size) { pcm[it] / PCM_SCALE }
            val text = nativeTranscribe(modelFile.absolutePath, floats, THREADS).trim()
            onProgress((index + 1f) / windows.size)
            if (text.isBlank()) {
                null
            } else {
                TranscriptSegment(
                    tapeId = 0,
                    startMs = window.startMs,
                    endMs = window.endMs,
                    text = text,
                )
            }
        }
    }

    private external fun nativeTranscribe(modelPath: String, samples: FloatArray, threads: Int): String

    companion object {
        private const val PCM_SCALE = 32_768f
        private const val THREADS = 4

        val isNativeAvailable: Boolean by lazy {
            runCatching { System.loadLibrary("whisper_jni") }.isSuccess
        }
    }
}

/**
 * Deterministic engine for the Demo Lecture / Meeting bench: replays the scripted transcript (looping it for
 * live bench recordings) so the full record → transcribe → brief flow is testable on emulators and in CI.
 */
class DemoBenchEngine : SpeechToTextEngine {
    override val family: EngineFamily = EngineFamily.DEMO
    override val label: String = "Demo bench transcript"

    override suspend fun transcribe(job: TranscriptionJob, onProgress: (Float) -> Unit): List<TranscriptSegment> {
        val script = job.demoKey?.removePrefix(BENCH_PREFIX)?.let(DemoScripts::byKey) ?: return emptyList()
        val out = mutableListOf<TranscriptSegment>()
        var loopStart = 0L
        while (loopStart < job.durationMs) {
            script.lines.forEach { line ->
                val start = loopStart + line.offsetMs
                val end = start + line.durationMs
                if (end <= job.durationMs) {
                    out += TranscriptSegment(tapeId = 0, startMs = start, endMs = end, text = line.text)
                }
            }
            loopStart += script.durationMs
        }
        onProgress(1f)
        return out
    }

    companion object {
        const val BENCH_PREFIX = "bench:"
    }
}
