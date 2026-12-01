package io.appfactory.tapebrief.domain.nlp

/** Tiny dependency-free NLP toolkit used by the on-device brief engine and semantic vault. */
object TextNlp {
    private val wordRegex = Regex("[A-Za-z][A-Za-z'\\-]*|\\d+")
    private val sentenceSplit = Regex("(?<=[.!?])\\s+(?=[A-Z0-9\"'])")

    val stopwords: Set<String> =
        (
            "a an the and or but if then so of to in on at by for with from as is are was were be been being " +
                "it its this that these those there here i you he she we they me him her us them my your our their " +
                "do does did doing have has had having will would shall should can could may might must not no yes " +
                "okay ok um uh like just really very also about into over than too what which who whom whose when " +
                "where why how all any both each few more most other some such only own same up down out off again " +
                "further once let's lets going get got gonna want know think right well now see go say said thing " +
                "things kind sort actually basically yeah mean one two three first second next"
            ).split(" ").toSet()

    fun words(text: String): List<String> = wordRegex.findAll(text).map { it.value.lowercase() }.toList()

    fun contentWords(text: String): List<String> = words(text).filter { it.length > 2 && it !in stopwords }

    /** Very small suffix-stripping stemmer (Porter-lite) — good enough for keyword overlap. */
    fun stem(word: String): String {
        var w = word.lowercase().removeSuffix("'s")
        val rules =
            listOf(
                "ational" to "ate",
                "ization" to "ize",
                "iveness" to "ive",
                "fulness" to "ful",
                "ousness" to "ous",
                "ities" to "ity",
                "ments" to "ment",
                "ings" to "",
                "ing" to "",
                "edly" to "",
                "ies" to "y",
                "ied" to "y",
                "ed" to "",
                "ly" to "",
                "es" to "",
                "s" to "",
            )
        for ((suffix, replacement) in rules) {
            if (w.length > suffix.length + 3 && w.endsWith(suffix)) {
                w = w.dropLast(suffix.length) + replacement
                break
            }
        }
        return w
    }

    fun sentences(text: String): List<String> = text
        .trim()
        .split(sentenceSplit)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    fun titleCase(phrase: String): String = phrase
        .split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { w ->
            if (w.length <= 3 && w in minorWords) w else w.replaceFirstChar { it.uppercase() }
        }.replaceFirstChar { it.uppercase() }

    private val minorWords = setOf("and", "or", "of", "the", "a", "an", "to", "in", "on", "for", "vs")

    fun capitalize(text: String): String = text.trim().replaceFirstChar { it.uppercase() }

    private val leadingFiller =
        Regex("^(?:(?:so|okay|ok|and|also|um|uh|right|now|alright|well|then|yeah)[,\\s]+)+", RegexOption.IGNORE_CASE)

    fun stripFiller(text: String): String = text.trim().replace(leadingFiller, "").trim()

    fun jaccard(a: Set<String>, b: Set<String>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val inter = a.intersect(b).size.toFloat()
        return inter / (a.size + b.size - inter)
    }
}
