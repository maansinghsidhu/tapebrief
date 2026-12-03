package io.appfactory.tapebrief.domain.stt

import androidx.annotation.StringRes
import io.appfactory.tapebrief.R

/** Speech engine families supported by the modular on-device bridge. */
enum class EngineFamily(val label: String) {
    VOSK("Vosk · Kaldi"),
    WHISPER("Whisper · whisper.cpp"),
    DEMO("Demo bench"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                VOSK -> R.string.engine_family_vosk
                WHISPER -> R.string.engine_family_whisper
                DEMO -> R.string.engine_family_demo
            }
}

enum class RamTier(val label: String, val minRamMb: Long) {
    LOW("Lean (< 3 GB RAM)", 0),
    MID("Balanced (3–6 GB RAM)", 3_000),
    HIGH("Studio (6 GB+ RAM)", 6_000),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LOW -> R.string.ram_tier_low
                MID -> R.string.ram_tier_mid
                HIGH -> R.string.ram_tier_high
            }
}

/** A downloadable offline speech model. Weights are fetched once, then used with zero network. */
data class SpeechModelSpec(
    val id: String,
    val family: EngineFamily,
    val displayName: String,
    val languageTag: String,
    val sizeMb: Int,
    val minRamMb: Long,
    val accuracyStars: Int,
    val url: String,
    val archive: Boolean,
    val notes: String,
) {
    val tier: RamTier get() = RamTier.entries.last { minRamMb >= it.minRamMb }

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (id) {
                "vosk-small-en-us-0.15" -> R.string.model_vosk_en_small_name
                "vosk-en-us-0.22-lgraph" -> R.string.model_vosk_en_large_name
                "vosk-small-de-0.15" -> R.string.model_vosk_de_small_name
                "vosk-small-es-0.42" -> R.string.model_vosk_es_small_name
                "whisper-base-en" -> R.string.model_whisper_en_base_name
                else -> R.string.model_whisper_en_small_name
            }

    @get:StringRes
    val notesRes: Int
        get() =
            when (id) {
                "vosk-small-en-us-0.15" -> R.string.model_vosk_en_small_notes
                "vosk-en-us-0.22-lgraph" -> R.string.model_vosk_en_large_notes
                "vosk-small-de-0.15" -> R.string.model_vosk_de_small_notes
                "vosk-small-es-0.42" -> R.string.model_vosk_es_small_notes
                "whisper-base-en" -> R.string.model_whisper_en_base_notes
                else -> R.string.model_whisper_en_small_notes
            }
}

/** The RAM-tiered model hub catalog. */
object ModelCatalog {
    val models: List<SpeechModelSpec> =
        listOf(
            SpeechModelSpec(
                id = "vosk-small-en-us-0.15",
                family = EngineFamily.VOSK,
                displayName = "Vosk Small English",
                languageTag = "en-US",
                sizeMb = 40,
                minRamMb = 1_500,
                accuracyStars = 3,
                url = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
                archive = true,
                notes = "Fast streaming model for any phone. Great for memos and clear lectures.",
            ),
            SpeechModelSpec(
                id = "vosk-en-us-0.22-lgraph",
                family = EngineFamily.VOSK,
                displayName = "Vosk English (large graph)",
                languageTag = "en-US",
                sizeMb = 128,
                minRamMb = 3_000,
                accuracyStars = 4,
                url = "https://alphacephei.com/vosk/models/vosk-model-en-us-0.22-lgraph.zip",
                archive = true,
                notes = "Higher accuracy on technical vocabulary. Recommended for lectures.",
            ),
            SpeechModelSpec(
                id = "vosk-small-de-0.15",
                family = EngineFamily.VOSK,
                displayName = "Vosk Small German",
                languageTag = "de-DE",
                sizeMb = 45,
                minRamMb = 1_500,
                accuracyStars = 3,
                url = "https://alphacephei.com/vosk/models/vosk-model-small-de-0.15.zip",
                archive = true,
                notes = "Kleines deutsches Modell für Notizen und Vorlesungen.",
            ),
            SpeechModelSpec(
                id = "vosk-small-es-0.42",
                family = EngineFamily.VOSK,
                displayName = "Vosk Small Spanish",
                languageTag = "es-ES",
                sizeMb = 39,
                minRamMb = 1_500,
                accuracyStars = 3,
                url = "https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip",
                archive = true,
                notes = "Modelo compacto en español para notas y clases.",
            ),
            SpeechModelSpec(
                id = "whisper-base-en",
                family = EngineFamily.WHISPER,
                displayName = "Whisper Base (English)",
                languageTag = "en",
                sizeMb = 142,
                minRamMb = 3_000,
                accuracyStars = 4,
                url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.en.bin",
                archive = false,
                notes = "Punctuated, cased output. Needs the optional whisper.cpp native module.",
            ),
            SpeechModelSpec(
                id = "whisper-small-en",
                family = EngineFamily.WHISPER,
                displayName = "Whisper Small (English)",
                languageTag = "en",
                sizeMb = 466,
                minRamMb = 6_000,
                accuracyStars = 5,
                url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small.en.bin",
                archive = false,
                notes = "Best accuracy for overnight batch runs on flagship phones.",
            ),
        )

    fun byId(id: String): SpeechModelSpec? = models.firstOrNull { it.id == id }
}

/** Recommends the best model a device can comfortably run. */
object RamTierAdvisor {
    fun tierFor(totalRamMb: Long): RamTier = RamTier.entries.last { totalRamMb >= it.minRamMb }

    fun fits(model: SpeechModelSpec, totalRamMb: Long): Boolean = totalRamMb >= model.minRamMb

    /** Highest-accuracy model in [family] that fits in RAM, preferring the user's language. */
    fun recommend(
        totalRamMb: Long,
        languageTag: String = "en-US",
        family: EngineFamily = EngineFamily.VOSK,
    ): SpeechModelSpec? {
        val language = languageTag.substringBefore('-')
        return ModelCatalog.models
            .filter { it.family == family && fits(it, totalRamMb) && it.languageTag.startsWith(language) }
            .maxWithOrNull(compareBy<SpeechModelSpec> { it.accuracyStars }.thenBy { -it.sizeMb })
    }
}
