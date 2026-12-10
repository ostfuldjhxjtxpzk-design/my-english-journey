package com.mahmoud.englishjourney.asr

/**
 * Compares what the recognizer heard with the sentence the learner was asked to say.
 *
 * This is deliberately not a free-transcription grader. The recognizer is biased toward the
 * expected words and the scoring asks one question: were the meaningful words of the expected
 * sentence actually produced, in order? Function words ("a", "of", "the") cost a little score
 * but never fail a learner who said the content words.
 *
 * Pure Kotlin on purpose: no Android types, so it is unit tested on the JVM.
 */
enum class Verdict { CLEAR, CLOSE, RETRY, NO_SPEECH }

data class HeardWord(val word: String, val confidence: Float)

data class WordFeedback(val word: String, val heard: Boolean, val confidence: Float)

data class ScoreResult(
    val verdict: Verdict,
    val score: Float,
    val matched: Int,
    val total: Int,
    val missingCore: List<String>,
    val words: List<WordFeedback>,
    val heardText: String
)

data class ExpectedAnswer(
    val text: String,
    val tokens: List<String>,
    val variants: List<List<String>>,
    val core: List<String>
)

object PronunciationScorer {

    private val ARTICLES = setOf("a", "an", "the")

    /** Words that carry no meaning on their own. Missing one is not "you said it wrong". */
    private val FUNCTION_WORDS = setOf(
        "a", "an", "the", "of", "to", "is", "am", "are", "was", "were", "be", "been", "being",
        "in", "on", "at", "and", "or", "but", "my", "your", "his", "her", "its", "this", "that",
        "these", "those", "i", "you", "he", "she", "it", "we", "they", "do", "does", "did",
        "not", "no", "so", "with", "for", "from", "can", "will", "would", "should", "have",
        "has", "had", "there", "here", "what", "who", "how", "why", "when", "where", "please",
        "thank", "thanks", "ok", "okay", "very", "too", "also", "just", "some", "any", "up",
        "down", "out", "off", "by", "as", "if", "then", "than", "about", "into", "over"
    )

    private val CONTRACTIONS = mapOf(
        "i'm" to "i am", "it's" to "it is", "that's" to "that is", "he's" to "he is",
        "she's" to "she is", "we're" to "we are", "they're" to "they are", "you're" to "you are",
        "i've" to "i have", "we've" to "we have", "they've" to "they have", "i'll" to "i will",
        "you'll" to "you will", "he'll" to "he will", "she'll" to "she will", "we'll" to "we will",
        "don't" to "do not", "doesn't" to "does not", "didn't" to "did not", "can't" to "can not",
        "cannot" to "can not", "won't" to "will not", "isn't" to "is not", "aren't" to "are not",
        "wasn't" to "was not", "weren't" to "were not", "haven't" to "have not",
        "hasn't" to "has not", "let's" to "let us", "there's" to "there is", "what's" to "what is"
    )

    private val DIGITS = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen",
        "eighteen", "nineteen", "twenty"
    )

    fun normalizeTokens(text: String): List<String> {
        val cleaned = StringBuilder()
        for (ch in text.lowercase()) {
            cleaned.append(
                when {
                    ch.isLetterOrDigit() || ch == '\'' -> ch
                    else -> ' '
                }
            )
        }
        val out = ArrayList<String>()
        for (raw in cleaned.toString().split(' ')) {
            if (raw.isBlank()) continue
            val expanded = CONTRACTIONS[raw] ?: raw.replace("'", "")
            for (piece in expanded.split(' ')) {
                if (piece.isBlank()) continue
                val asNumber = piece.toIntOrNull()
                if (asNumber != null && asNumber in 0..20) out.add(DIGITS[asNumber]) else out.add(piece)
            }
        }
        return out
    }

    fun expected(text: String): ExpectedAnswer {
        val tokens = normalizeTokens(text)
        val withoutArticles = tokens.filterNot { it in ARTICLES }
        val variants = listOf(tokens, withoutArticles).distinct()
        val core = tokens.filterNot { it in FUNCTION_WORDS }
        return ExpectedAnswer(
            text = text,
            tokens = tokens,
            variants = variants,
            core = if (core.isEmpty()) tokens.filterNot { it in ARTICLES } else core
        )
    }

    /** Grammar for the constrained recognizer: the expected words plus an escape hatch. */
    fun grammarWords(expected: ExpectedAnswer): List<String> =
        (expected.variants.flatten() + "[unk]").distinct()

    fun score(expected: ExpectedAnswer, heard: List<HeardWord>, voicedMs: Int): ScoreResult {
        if (voicedMs < 300) {
            return ScoreResult(Verdict.NO_SPEECH, 0f, 0, expected.tokens.size, emptyList(), emptyList(), "")
        }
        val heardWords = expandHeard(heard)
        if (heardWords.isEmpty()) {
            return ScoreResult(
                Verdict.RETRY, 0f, 0, expected.tokens.size, expected.core, emptyList(), ""
            )
        }
        val heardTokens = heardWords.map { it.word }

        val articleFree = expected.tokens.indices.filter { expected.tokens[it] !in ARTICLES }
        val candidates = listOf(expected.tokens.indices.toList(), articleFree).distinct()

        var bestMatched = BooleanArray(expected.tokens.size)
        var bestScore = -1f
        for (candidate in candidates) {
            if (candidate.isEmpty()) continue
            val variantTokens = candidate.map { expected.tokens[it] }
            val matchedPositions = lcsMatch(variantTokens, heardTokens)
            val matchedCount = matchedPositions.count { it }
            val score = matchedCount / variantTokens.size.toFloat()
            if (score > bestScore) {
                bestScore = score
                val mapped = BooleanArray(expected.tokens.size)
                candidate.forEachIndexed { i, original -> if (matchedPositions[i]) mapped[original] = true }
                bestMatched = mapped
            }
        }
        if (bestScore < 0f) bestScore = 0f

        val matchedValues = HashMap<String, Int>()
        val words = ArrayList<WordFeedback>(expected.tokens.size)
        for (i in expected.tokens.indices) {
            val token = expected.tokens[i]
            val isMatched = bestMatched[i]
            var conf = 0f
            if (isMatched) {
                matchedValues[token] = (matchedValues[token] ?: 0) + 1
                val occurrence = matchedValues[token]!!
                var seen = 0
                for (h in heardWords) {
                    if (h.word == token) {
                        seen++
                        if (seen == occurrence) { conf = h.confidence; break }
                    }
                }
            }
            words.add(WordFeedback(token, isMatched, conf))
        }

        val missingCore = expected.core.filter { token ->
            expected.tokens.indices.none { bestMatched[it] && expected.tokens[it] == token }
        }.distinct()

        val matched = bestMatched.count { it }
        val verdict = when {
            missingCore.isNotEmpty() -> Verdict.RETRY
            bestScore >= 0.85f -> Verdict.CLEAR
            else -> Verdict.CLOSE
        }
        return ScoreResult(
            verdict = verdict,
            score = bestScore,
            matched = matched,
            total = expected.tokens.size,
            missingCore = missingCore,
            words = words,
            heardText = heardTokens.joinToString(" ")
        )
    }

    /** Recognizers return raw tokens; normalise them so "I'm" and "2" match the expected form. */
    private fun expandHeard(heard: List<HeardWord>): List<HeardWord> {
        val out = ArrayList<HeardWord>(heard.size)
        for (h in heard) {
            val pieces = normalizeTokens(h.word)
            if (pieces.isEmpty()) {
                val fallback = h.word.trim().lowercase()
                if (fallback.isNotEmpty()) out.add(HeardWord(fallback, h.confidence))
            } else {
                pieces.forEach { out.add(HeardWord(it, h.confidence)) }
            }
        }
        return out
    }

    /** Indices of the expected tokens that appear, in order, in what was heard. */
    private fun lcsMatch(expected: List<String>, heard: List<String>): BooleanArray {
        val n = expected.size
        val m = heard.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (expected[i] == heard[j]) dp[i + 1][j + 1] + 1
                else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val matched = BooleanArray(n)
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                expected[i] == heard[j] -> { matched[i] = true; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }
        return matched
    }
}
