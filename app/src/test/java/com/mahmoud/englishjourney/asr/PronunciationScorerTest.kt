package com.mahmoud.englishjourney.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationScorerTest {

    private fun heard(vararg words: String): List<HeardWord> =
        words.map { HeardWord(it, 0.9f) }

    private val target = "I want a bottle of water"

    @Test
    fun exactSentenceIsClear() {
        val expected = PronunciationScorer.expected(target)
        val r = PronunciationScorer.score(
            expected, heard("i", "want", "a", "bottle", "of", "water"), voicedMs = 1500
        )
        assertEquals(Verdict.CLEAR, r.verdict)
        assertEquals(1.0f, r.score, 0.001f)
        assertEquals(expected.tokens.size, r.matched)
        assertTrue(r.missingCore.isEmpty())
    }

    @Test
    fun missingMeaningfulWordAsksForRetryAndNamesIt() {
        val expected = PronunciationScorer.expected(target)
        val r = PronunciationScorer.score(
            expected, heard("i", "want", "a", "bottle", "of"), voicedMs = 1200
        )
        assertEquals(Verdict.RETRY, r.verdict)
        assertTrue(r.missingCore.contains("water"))
    }

    @Test
    fun missingArticleOnlyIsClose() {
        val expected = PronunciationScorer.expected(target)
        val r = PronunciationScorer.score(
            expected, heard("i", "want", "bottle", "water"), voicedMs = 1200
        )
        assertEquals(Verdict.CLOSE, r.verdict)
        assertTrue(r.missingCore.isEmpty())
    }

    @Test
    fun silenceIsNotScoredAsAWrongAnswer() {
        val expected = PronunciationScorer.expected(target)
        val r = PronunciationScorer.score(expected, emptyList(), voicedMs = 120)
        assertEquals(Verdict.NO_SPEECH, r.verdict)
    }

    @Test
    fun contractionsAndDigitsMatchTheSpokenForm() {
        val contracted = PronunciationScorer.expected("I'm 2 years old")
        val r1 = PronunciationScorer.score(contracted, heard("i", "am", "two", "years", "old"), voicedMs = 900)
        assertEquals(Verdict.CLEAR, r1.verdict)

        val plain = PronunciationScorer.expected("I am two years old")
        val r2 = PronunciationScorer.score(plain, heard("i'm", "2", "years", "old"), voicedMs = 900)
        assertEquals(Verdict.CLEAR, r2.verdict)
    }

    @Test
    fun wordsOutOfOrderDoNotCountAsMatched() {
        val expected = PronunciationScorer.expected("My name is Ali")
        val r = PronunciationScorer.score(expected, heard("ali", "name", "my"), voicedMs = 900)
        assertEquals(Verdict.RETRY, r.verdict)
    }

    @Test
    fun grammarCarriesOnlyTheExpectedWordsPlusEscapeHatch() {
        val expected = PronunciationScorer.expected(target)
        val grammar = PronunciationScorer.grammarWords(expected)
        assertTrue(grammar.contains("bottle"))
        assertTrue(grammar.contains("[unk]"))
        assertEquals(grammar.size, grammar.distinct().size)
    }
}
