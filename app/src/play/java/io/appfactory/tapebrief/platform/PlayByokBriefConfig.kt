package io.appfactory.tapebrief.platform

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.tapebrief.domain.brief.BriefGenerator
import io.appfactory.tapebrief.domain.brief.OnDeviceBriefEngine
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.SummaryPoint
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.time.TimeCodes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Context.playAiStore by preferencesDataStore(name = "play_byok_ai")

class PlayByokBriefConfigRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : ByokBriefConfigRepository {
    private val enabledKey = booleanPreferencesKey("byok_enabled")
    private val apiKeyPref = stringPreferencesKey("byok_gemini_key")

    private val _isEnabled = MutableStateFlow(false)
    private val _hasApiKey = MutableStateFlow(false)

    @Volatile
    internal var cachedApiKey: String = ""
        private set

    override val isSupported: Boolean = true
    override val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()
    override val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    init {
        scope.launch {
            val prefs = context.playAiStore.data.first()
            _isEnabled.value = prefs[enabledKey] ?: false
            val key = prefs[apiKeyPref].orEmpty().trim()
            cachedApiKey = key
            _hasApiKey.value = key.isNotEmpty()
        }
    }

    override suspend fun setEnabled(enabled: Boolean) {
        context.playAiStore.edit { it[enabledKey] = enabled }
        _isEnabled.value = enabled
    }

    override suspend fun setApiKey(apiKey: String) {
        val clean = apiKey.trim()
        context.playAiStore.edit {
            if (clean.isEmpty()) it.remove(apiKeyPref) else it[apiKeyPref] = clean
        }
        cachedApiKey = clean
        _hasApiKey.value = clean.isNotEmpty()
    }
}

/**
 * Play-flavor BriefGenerator: always starts with deterministic on-device extraction, and when the user
 * explicitly enables BYOK Gemini with their own API key, refines executive summary points via Gemini Flash.
 */
class PlayBriefGenerator(
    private val byokConfig: PlayByokBriefConfigRepository,
    private val localEngine: OnDeviceBriefEngine = OnDeviceBriefEngine(),
) : BriefGenerator {
    override val label: String
        get() =
            if (byokConfig.isEnabled.value && byokConfig.hasApiKey.value) {
                "On-device + BYOK Gemini synthesis"
            } else {
                localEngine.label
            }

    override fun generate(transcript: TapeTranscript, nowMillis: Long): LectureBrief {
        val local = localEngine.generate(transcript, nowMillis)
        val key = byokConfig.cachedApiKey
        if (!byokConfig.isEnabled.value || key.isBlank()) return local

        val refinedSummary = runCatching { synthesizeSummaryWithGemini(transcript, key) }.getOrNull()
        return if (refinedSummary.isNullOrEmpty()) {
            local
        } else {
            local.copy(
                executiveSummary = refinedSummary,
                engineLabel = "BYOK Gemini synthesis · grounded",
            )
        }
    }

    private fun synthesizeSummaryWithGemini(transcript: TapeTranscript, apiKey: String): List<SummaryPoint> {
        val excerpt =
            transcript.segments
                .sortedBy { it.startMs }
                .joinToString("\n") { "${TimeCodes.citation(it.startMs)} ${it.text}" }
                .take(MAX_PROMPT_CHARS)
        val prompt =
            "Summarize this transcript into 3 concise factual bullet points. " +
                "Return JSON array of objects with fields `text` and `ms` (integer start timestamp). " +
                "Transcript:\n$excerpt"
        val body =
            JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt)),
                        ),
                    ),
                ).put(
                    "generationConfig",
                    JSONObject().put("responseMimeType", "application/json"),
                ).toString()

        val conn =
            (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                doOutput = true
            }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return emptyList()
            val resp = conn.inputStream.bufferedReader().readText()
            val text =
                JSONObject(resp)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            val arr = JSONArray(text)
            return (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val pointText = obj.optString("text").trim()
                val ms = obj.optLong("ms", 0L).coerceAtLeast(0L)
                if (pointText.isBlank()) null else SummaryPoint(pointText, ms)
            }
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"
        const val TIMEOUT_MS = 12_000
        const val MAX_PROMPT_CHARS = 12_000
    }
}
