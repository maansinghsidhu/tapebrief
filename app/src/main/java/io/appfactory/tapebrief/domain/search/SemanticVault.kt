package io.appfactory.tapebrief.domain.search

import io.appfactory.tapebrief.domain.model.Citation
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.model.VaultAnswer
import io.appfactory.tapebrief.domain.nlp.TextNlp
import io.appfactory.tapebrief.domain.time.TimeCodes
import kotlin.math.ln
import kotlin.math.sqrt

/** One retrievable passage of a tape (a short window of consecutive segments). */
data class VaultPassage(val tapeId: Long, val tapeTitle: String, val startMs: Long, val text: String)

/**
 * Local vector "Voice Vault": dense hashed embeddings (concept-normalised unigrams + bigrams + character
 * trigrams, TF-IDF weighted, L2-normalised) with cosine retrieval. No model download, no network, works on
 * every phone; [HashedConceptEmbedder] is pluggable so a MediaPipe text-embedder can slot in later.
 */
class SemanticVault(private val embedder: HashedConceptEmbedder = HashedConceptEmbedder()) {
    private var passages: List<VaultPassage> = emptyList()
    private var vectors: List<FloatArray> = emptyList()

    val size: Int get() = passages.size

    fun index(tapes: List<TapeTranscript>) {
        passages =
            tapes.flatMap { t ->
                val segs = t.segments.sortedBy { it.startMs }
                segs.indices.map { i ->
                    val window = segs.subList(i, minOf(segs.size, i + WINDOW))
                    VaultPassage(t.tape.id, t.tape.title, segs[i].startMs, window.joinToString(" ") { it.text.trim() })
                }
            }
        embedder.fit(passages.map { it.text })
        vectors = passages.map { embedder.embed(it.text) }
    }

    fun search(query: String, topK: Int = 3): List<Citation> {
        if (passages.isEmpty() || query.isBlank()) return emptyList()
        val q = embedder.embed(query)
        val ranked =
            passages.indices
                .map { it to cosine(q, vectors[it]) }
                .filter { it.second >= MIN_SCORE }
                .sortedByDescending { it.second }
        val picked = mutableListOf<Citation>()
        for ((index, score) in ranked) {
            val p = passages[index]
            val overlaps = picked.any { it.tapeId == p.tapeId && kotlin.math.abs(it.startMs - p.startMs) < OVERLAP_MS }
            if (!overlaps) picked += Citation(p.tapeId, p.tapeTitle, p.startMs, snippet(p.text, query), score)
            if (picked.size == topK) break
        }
        return picked
    }

    fun answer(question: String, topK: Int = 3): VaultAnswer {
        val citations = search(question, topK)
        val answer =
            if (citations.isEmpty()) {
                "Nothing in your tapes matches that yet. Try different words, or record and transcribe more briefs."
            } else {
                val lead = citations.first()
                buildString {
                    append("Most relevant, from “${lead.tapeTitle}” ${TimeCodes.citation(lead.startMs)}: ")
                    append(lead.snippet)
                    citations.drop(1).forEach { c ->
                        append("\n\nAlso in “${c.tapeTitle}” ${TimeCodes.citation(c.startMs)}: ${c.snippet}")
                    }
                }
            }
        return VaultAnswer(question, answer, citations)
    }

    /** Picks the sentence of the passage that best overlaps the query. */
    private fun snippet(text: String, query: String): String {
        val q = TextNlp.contentWords(query).map { embedder.concept(it) }.toSet()
        val best =
            TextNlp
                .sentences(text)
                .maxByOrNull { s -> TextNlp.contentWords(s).count { embedder.concept(it) in q } }
                ?: text
        val clean = best.trim()
        return if (clean.length > SNIPPET_MAX) clean.take(SNIPPET_MAX - 1).trimEnd() + "…" else clean
    }

    companion object {
        private const val WINDOW = 2
        private const val MIN_SCORE = 0.08f
        private const val OVERLAP_MS = 12_000L
        private const val SNIPPET_MAX = 220

        fun cosine(a: FloatArray, b: FloatArray): Float {
            var dot = 0f
            for (i in a.indices) dot += a[i] * b[i]
            return dot
        }
    }
}

/** Feature-hashed embedding with a small concept lexicon so "grading" ≈ "marks" ≈ "score". */
class HashedConceptEmbedder(private val dims: Int = 512) {
    private var idf: Map<String, Double> = emptyMap()
    private var docCount = 0

    private val concepts: Map<String, String> =
        buildMap {
            fun group(root: String, vararg words: String) = words.forEach { put(it, root) }
            group(
                "grade",
                "grade", "grades", "grading", "graded", "mark", "marks", "marking",
                "score", "scores", "scoring", "weight", "weighted", "percent", "curve",
            )
            group("exam", "exam", "exams", "midterm", "midterms", "test", "tests", "quiz", "quizzes", "final", "finals")
            group("deadline", "deadline", "deadlines", "due", "submit", "submission", "hand", "handin")
            group("assignment", "assignment", "assignments", "homework", "pset", "essay", "project", "paper")
            group(
                "budget",
                "budget", "budgets", "cost", "costs", "price", "pricing",
                "spend", "spending", "money", "dollars",
            )
            group("launch", "launch", "launches", "release", "ship", "shipping", "rollout", "beta")
            group("professor", "professor", "lecturer", "teacher", "instructor", "prof")
            group("meeting", "meeting", "sync", "standup", "call", "agenda")
            group("bug", "bug", "bugs", "crash", "crashes", "issue", "issues", "defect")
            group("customer", "customer", "customers", "user", "users", "client", "clients")
            group("office", "office", "hours")
            group("demand", "demand", "demanded", "buyers")
            group("supply", "supply", "supplied", "sellers", "producers")
        }

    fun concept(word: String): String = concepts[word.lowercase()] ?: TextNlp.stem(word)

    private fun features(text: String): Map<String, Double> {
        val words = TextNlp.contentWords(text).map(::concept)
        val feats = HashMap<String, Double>()
        words.forEach { feats.merge("u:$it", 1.0, Double::plus) }
        words.zipWithNext().forEach { (a, b) -> feats.merge("b:$a|$b", BIGRAM_WEIGHT, Double::plus) }
        words.forEach { w ->
            if (w.length >= 4) w.windowed(3).forEach { tri -> feats.merge("c:$tri", TRIGRAM_WEIGHT, Double::plus) }
        }
        return feats
    }

    fun fit(documents: List<String>) {
        docCount = documents.size
        val df = HashMap<String, Int>()
        documents.forEach { doc -> features(doc).keys.forEach { df.merge(it, 1, Int::plus) } }
        idf = df.mapValues { (_, n) -> ln((docCount + 1.0) / (n + 0.5)) + 1.0 }
    }

    fun embed(text: String): FloatArray {
        val vector = FloatArray(dims)
        features(text).forEach { (feature, tf) ->
            val tfWeight = if (tf >= 1.0) 1.0 + ln(tf) else tf
            val weight = tfWeight * (idf[feature] ?: (ln(docCount + 1.0) + 1.0))
            val h = feature.hashCode()
            val slot = Math.floorMod(h, dims)
            val sign = if ((h ushr SIGN_BIT) and 1 == 0) 1f else -1f
            vector[slot] += sign * weight.toFloat()
        }
        var norm = 0f
        vector.forEach { norm += it * it }
        norm = sqrt(norm)
        if (norm > 0f) for (i in vector.indices) vector[i] /= norm
        return vector
    }

    private companion object {
        const val BIGRAM_WEIGHT = 0.6
        const val TRIGRAM_WEIGHT = 0.12
        const val SIGN_BIT = 31
    }
}
