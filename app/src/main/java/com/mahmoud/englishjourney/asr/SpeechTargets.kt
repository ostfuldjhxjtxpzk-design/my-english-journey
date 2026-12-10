package com.mahmoud.englishjourney.asr

import com.mahmoud.englishjourney.data.DayLesson

/** One sentence the learner is asked to say out loud, taken from that day's own content. */
data class SpeechTarget(val id: String, val sentence: String, val hintAr: String)

/**
 * Speaking targets come from the curriculum JSON, never invented here: quiz answers that are a
 * full English sentence, then the vocabulary example sentences. The Arabic line is the lesson's
 * own translation so the learner knows what the sentence means before saying it.
 */
object SpeechTargets {

    fun forLesson(lesson: DayLesson): List<SpeechTarget> {
        val out = LinkedHashMap<String, SpeechTarget>()
        lesson.quiz.forEachIndexed { i, q ->
            val answer = q.answer.trim()
            if (isSpeakable(answer)) {
                out.putIfAbsent("d${lesson.day}.q$i", SpeechTarget("d${lesson.day}.q$i", answer, q.qAr))
            }
        }
        lesson.vocab.forEachIndexed { i, v ->
            val example = v.exampleEn.trim()
            if (isSpeakable(example)) {
                val hint = v.exampleAr.ifBlank { v.ar }
                out.putIfAbsent("d${lesson.day}.v$i", SpeechTarget("d${lesson.day}.v$i", example, hint))
            }
        }
        return out.values.take(6)
    }

    /** A whole English sentence: at least two words, Latin letters, no Arabic. */
    private fun isSpeakable(text: String): Boolean {
        if (text.isBlank()) return false
        if (text.any { it.code in 0x0600..0x06FF }) return false
        if (!text.any { it.isLetter() }) return false
        return text.trim().split(Regex("\\s+")).size >= 2
    }
}
