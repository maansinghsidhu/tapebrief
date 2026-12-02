package io.appfactory.tapebrief.domain.brief

import io.appfactory.tapebrief.domain.model.ActionItem
import io.appfactory.tapebrief.domain.model.Chapter
import io.appfactory.tapebrief.domain.model.Flashcard
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.SummaryPoint
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.nlp.TextNlp
import java.time.Instant
import java.time.ZoneId
import kotlin.math.ln
import kotlin.math.sqrt

/** Pluggable brief generator — the extractive engine below, or a future on-device LLM bridge. */
interface BriefGenerator {
    val label: String

    fun generate(transcript: TapeTranscript, nowMillis: Long): LectureBrief
}

/** A sentence with its estimated audio position. */
data class TimedSentence(val text: String, val startMs: Long, val segmentIndex: Int)

/**
 * Fully on-device, deterministic brief engine: extractive executive summary, action items with resolved due
 * dates and owners, cue/cohesion-based chapter segmentation and definition flashcards. Runs in milliseconds
 * on any phone with zero model download and zero network.
 */
class OnDeviceBriefEngine(private val zone: ZoneId = ZoneId.systemDefault()) : BriefGenerator {
    override val label: String = "On-device brief engine · extractive v1"

    override fun generate(transcript: TapeTranscript, nowMillis: Long): LectureBrief {
        val sentences = timedSentences(transcript)
        val recordedDate = Instant.ofEpochMilli(transcript.tape.createdAtMillis).atZone(zone).toLocalDate()
        return LectureBrief(
            tapeId = transcript.tape.id,
            executiveSummary = summarize(sentences, transcript.tape.kind),
            actionItems = ActionItemExtractor.extract(sentences, recordedDate),
            chapters = ChapterSegmenter.segment(transcript, sentences),
            flashcards = FlashcardExtractor.extract(sentences),
            generatedAtMillis = nowMillis,
            engineLabel = label,
        )
    }

    fun summarize(sentences: List<TimedSentence>, kind: TapeKind): List<SummaryPoint> {
        if (sentences.isEmpty()) return emptyList()
        val target =
            when {
                kind == TapeKind.MEMO -> 2
                sentences.size > 60 -> 5
                else -> 3
            }
        val tf = termFrequencies(sentences)
        val scored =
            sentences
                .filter { TextNlp.contentWords(it.text).size >= 4 }
                .map { it to score(it.text, tf) }
                .sortedByDescending { it.second }
        val picked = mutableListOf<TimedSentence>()
        for ((sentence, _) in scored) {
            val bag = TextNlp.contentWords(sentence.text).map(TextNlp::stem).toSet()
            val redundant =
                picked.any { p -> TextNlp.jaccard(bag, TextNlp.contentWords(p.text).map(TextNlp::stem).toSet()) > 0.5f }
            if (!redundant) picked += sentence
            if (picked.size == target) break
        }
        return picked
            .sortedBy { it.startMs }
            .map { SummaryPoint(TextNlp.capitalize(TextNlp.stripFiller(it.text)), it.startMs) }
    }

    private fun termFrequencies(sentences: List<TimedSentence>): Map<String, Int> = sentences
        .flatMap { TextNlp.contentWords(it.text) }
        .map(TextNlp::stem)
        .groupingBy { it }
        .eachCount()

    private fun score(text: String, tf: Map<String, Int>): Double {
        val words = TextNlp.contentWords(text).map(TextNlp::stem)
        if (words.isEmpty()) return 0.0
        val base = words.distinct().sumOf { ln(1.0 + (tf[it] ?: 0)) } / sqrt(words.size.toDouble())
        val lower = text.lowercase()
        val cue = summaryCues.count { lower.contains(it) } * CUE_BONUS
        return base + cue
    }

    companion object {
        private const val CUE_BONUS = 0.9
        private val summaryCues =
            listOf(
                "important", "key ", "remember", "in summary", "decided", "agreed", "conclusion",
                "main point", "the goal", "we will", "takeaway", "will be on", "counts for", "percent",
            )

        fun timedSentences(transcript: TapeTranscript): List<TimedSentence> = transcript.segments
            .sortedBy { it.startMs }
            .flatMapIndexed { index, seg ->
                val parts = TextNlp.sentences(seg.text)
                val span = (seg.endMs - seg.startMs).coerceAtLeast(0)
                val totalChars = parts.sumOf { it.length }.coerceAtLeast(1)
                var consumed = 0
                parts.map { part ->
                    val start = seg.startMs + span * consumed / totalChars
                    consumed += part.length
                    TimedSentence(part, start, index)
                }
            }
    }
}

/** Finds commitments, requests and deadlines in spoken sentences. */
object ActionItemExtractor {
    private val modalCommitment =
        Regex(
            "\\b(?:i|we|you|they|[A-Z][a-z]+)\\s+(?:will|'ll|need(?:s)? to|ha(?:ve|s) to|must|should|" +
                "(?:is|are|am) going to)\\s+(\\w+)",
            RegexOption.IGNORE_CASE,
        )
    private val explicitCue =
        Regex(
            "\\b(action item|to-?do|follow[ -]up|remember to|make sure|don't forget|please|homework|assignment|" +
                "is due|are due|deadline|submit|hand in|can you|could you)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val ownerBeforeModal =
        Regex("\\b([A-Z][a-z]+)\\s+(?:will|'ll|needs to|has to|must|should|is going to)\\b")
    private val ownerVocative = Regex("^(?:[A-Za-z]+,\\s+)?([A-Z][a-z]+),\\s+(?:can|could|would|please)\\b")

    /** Lecture narration verbs that look like commitments but are not ("I will explain…"). */
    private val narrationVerbs =
        setOf(
            "explain", "show", "talk", "discuss", "go", "start", "cover", "look", "see", "be", "get",
            "find", "notice", "focus", "spend", "move", "continue", "begin", "review", "come", "try", "probably",
        )
    private val nonOwners =
        setOf(
            "I", "We", "You", "They", "He", "She", "It", "This",
            "That", "There", "So", "And", "Then", "Okay", "Now", "Everyone",
        )

    fun extract(sentences: List<TimedSentence>, recorded: java.time.LocalDate): List<ActionItem> = sentences
        .filter(::isActionable)
        .map { s ->
            ActionItem(
                text = clean(s.text),
                owner = owner(s.text),
                dueEpochDay = DueDateParser.parse(s.text, recorded)?.toEpochDay(),
                sourceMs = s.startMs,
            )
        }.distinctBy { it.text.lowercase() }
        .take(MAX_ITEMS)

    fun isActionable(sentence: TimedSentence): Boolean {
        val text = sentence.text
        if (text.endsWith("?") && !text.contains("can you", true) && !text.contains("could you", true)) return false
        if (explicitCue.containsMatchIn(text)) return true
        val match = modalCommitment.find(text) ?: return false
        return match.groupValues[1].lowercase() !in narrationVerbs
    }

    private fun owner(text: String): String? {
        val candidate =
            ownerVocative.find(text.trim())?.groupValues?.get(1)
                ?: ownerBeforeModal.find(text)?.groupValues?.get(1)
        return candidate?.takeIf { it !in nonOwners }
    }

    private fun clean(text: String): String {
        val stripped = TextNlp.capitalize(TextNlp.stripFiller(text)).trimEnd('.', ' ')
        return if (stripped.length > MAX_TEXT) stripped.take(MAX_TEXT - 1).trimEnd() + "…" else stripped
    }

    private const val MAX_ITEMS = 12
    private const val MAX_TEXT = 160
}

/** Splits a transcript into chapters using spoken topic cues, falling back to lexical-cohesion dips. */
object ChapterSegmenter {
    private val cue =
        Regex(
            "\\b(?:let's (?:talk|move on|turn|look|switch|get) (?:about|to|at|into)|moving on to|" +
                "next (?:up|topic|item)?\\s*(?:is|,)|the next (?:topic|thing|item) is|turning to|" +
                "agenda item(?: \\w+)?|item (?:one|two|three|four|\\d)|first(?:ly)?,|second(?:ly)?,|third(?:ly)?,|" +
                "finally,|to wrap up|to sum up|in summary)",
            RegexOption.IGNORE_CASE,
        )
    private val topicAfterCue =
        Regex(
            "(?:talk about|move on to|turn to|look at|switch to|get into|moving on to|turning to|next topic is|" +
                "next up is|next item is|the next topic is|the next thing is|the next item is)\\s+([^.,;!?]{3,60})",
            RegexOption.IGNORE_CASE,
        )

    fun segment(transcript: TapeTranscript, sentences: List<TimedSentence>): List<Chapter> {
        val segments = transcript.segments.sortedBy { it.startMs }
        if (segments.isEmpty()) return emptyList()
        val duration = maxOf(transcript.tape.durationMs, segments.last().endMs)
        val minGap = maxOf(MIN_CHAPTER_MS, duration / MAX_CHAPTERS)
        val boundaries = mutableListOf(0)
        segments.forEachIndexed { index, seg ->
            if (index > 0 &&
                cue.containsMatchIn(seg.text.take(CUE_WINDOW)) &&
                seg.startMs - segments[boundaries.last()].startMs >= minGap
            ) {
                boundaries += index
            }
        }
        if (boundaries.size < 2 && duration > COHESION_FALLBACK_MS) {
            boundaries.clear()
            boundaries += cohesionBoundaries(segments.map { it.text }, maxOf(2, (duration / 90_000L).toInt()))
        }
        return boundaries.mapIndexed { i, start ->
            val end = boundaries.getOrNull(i + 1) ?: segments.size
            val chunk = segments.subList(start, end)
            val text = chunk.joinToString(" ") { it.text }
            Chapter(
                title = title(chunk.first().text, text, i),
                startMs = chunk.first().startMs,
                endMs = if (end < segments.size) segments[end].startMs else duration,
                gist = gist(sentences.filter { it.segmentIndex in start until end }),
            )
        }
    }

    private fun cohesionBoundaries(texts: List<String>, wanted: Int): List<Int> {
        val window = 3
        if (texts.size < window * 2) return listOf(0)
        val bags = texts.map { t -> TextNlp.contentWords(t).map(TextNlp::stem).toSet() }
        val dips =
            (window until texts.size - window + 1).map { i ->
                val left = bags.subList(i - window, i).flatten().toSet()
                val right = bags.subList(i, minOf(texts.size, i + window)).flatten().toSet()
                i to TextNlp.jaccard(left, right)
            }
        val chosen = mutableListOf<Int>()
        for ((index, _) in dips.sortedBy { it.second }) {
            if (chosen.none { kotlin.math.abs(it - index) < window }) chosen += index
            if (chosen.size == wanted - 1) break
        }
        return (listOf(0) + chosen).sorted()
    }

    private fun title(firstSegment: String, chapterText: String, index: Int): String {
        topicAfterCue.find(firstSegment)?.let { m ->
            val words =
                m.groupValues[1]
                    .trim()
                    .split(" ")
                    .take(TITLE_WORDS)
            return TextNlp.titleCase(words.joinToString(" ").trimEnd())
        }
        val keywords =
            TextNlp
                .contentWords(chapterText)
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .take(2)
                .map { it.key }
        return if (keywords.isEmpty()) "Part ${index + 1}" else TextNlp.titleCase(keywords.joinToString(" & "))
    }

    private fun gist(sentences: List<TimedSentence>): String {
        val best =
            sentences.maxByOrNull { TextNlp.contentWords(it.text).size.coerceAtMost(GIST_WORD_CAP) }?.text
                ?: return ""
        val clean = TextNlp.capitalize(TextNlp.stripFiller(best))
        return if (clean.length > GIST_MAX) clean.take(GIST_MAX - 1).trimEnd() + "…" else clean
    }

    private const val MIN_CHAPTER_MS = 20_000L
    private const val MAX_CHAPTERS = 12
    private const val CUE_WINDOW = 120
    private const val COHESION_FALLBACK_MS = 120_000L
    private const val TITLE_WORDS = 5
    private const val GIST_MAX = 140
    private const val GIST_WORD_CAP = 18
}

/** Extracts spoken definitions ("Elasticity refers to…", "…is called a monopoly") as flashcards. */
object FlashcardExtractor {
    private val definedAs =
        Regex("^(.{2,60}?)\\s+(?:is|are)\\s+(?:defined as|known as)\\s+(.{8,220})$", RegexOption.IGNORE_CASE)
    private val refersTo = Regex("^(.{2,60}?)\\s+(?:refers to|means|describes)\\s+(.{8,220})$", RegexOption.IGNORE_CASE)
    private val isCalled =
        Regex(
            "^(.{8,200}?)\\s+(?:is|are)\\s+called\\s+(?:an?\\s+|the\\s+)?([A-Za-z][A-Za-z\\- ]{2,40})$",
            RegexOption.IGNORE_CASE,
        )
    private val leadingArticles = Regex("^(?:the|a|an|so|okay|and|now|remember|recall)\\s+", RegexOption.IGNORE_CASE)
    private val badTerms = setOf("that", "this", "it", "which", "what", "he", "she", "they", "there", "which means")

    fun extract(sentences: List<TimedSentence>): List<Flashcard> = sentences
        .mapNotNull { s -> parse(TextNlp.stripFiller(s.text).trimEnd('.', '!', ' '), s.startMs) }
        .distinctBy { it.term.lowercase() }
        .take(MAX_CARDS)

    fun parse(sentence: String, sourceMs: Long): Flashcard? {
        val direct = definedAs.find(sentence) ?: refersTo.find(sentence)
        val (term, definition) =
            if (direct != null) {
                direct.groupValues[1] to direct.groupValues[2]
            } else {
                val called = isCalled.find(sentence) ?: return null
                called.groupValues[2] to called.groupValues[1]
            }
        val cleanTerm = cleanTerm(term) ?: return null
        val cleanDefinition = TextNlp.capitalize(definition.trim().removePrefix("that ").removePrefix("which "))
        if (cleanDefinition.split(" ").size < MIN_DEFINITION_WORDS) return null
        return Flashcard(TextNlp.titleCase(cleanTerm), cleanDefinition, sourceMs)
    }

    private fun cleanTerm(raw: String): String? {
        var term = raw.trim().trimEnd(',')
        repeat(3) { term = term.replace(leadingArticles, "") }
        val words = term.split(" ").filter { it.isNotBlank() }
        val ok =
            words.size in 1..MAX_TERM_WORDS &&
                term.lowercase() !in badTerms &&
                words.none { it.lowercase() in badTerms }
        return term.takeIf { ok }
    }

    private const val MAX_CARDS = 10
    private const val MAX_TERM_WORDS = 4
    private const val MIN_DEFINITION_WORDS = 3
}
