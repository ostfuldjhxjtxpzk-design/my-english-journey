package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.BankLessons
import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.ExerciseFactory
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import com.mahmoud.englishjourney.data.LessonSource
import com.mahmoud.englishjourney.data.PathBuilder
import com.mahmoud.englishjourney.data.VocabBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The word bank is the vocabulary source for the path. These tests run against the real batch
 * the content side shipped, so a change in the file shape fails here instead of in the app.
 */
class VocabBankTest {

    private fun batch() = VocabBank.parseBatch(
        javaClass.getResourceAsStream("/vocab/bank_batch_001.json")!!.bufferedReader().use { it.readText() }
    )

    private fun authored(): List<DayLesson> {
        val out = mutableListOf<DayLesson>()
        var day = 1
        while (true) {
            val stream = javaClass.getResourceAsStream("/curriculum/day%02d.json".format(day)) ?: break
            out += CurriculumParser.parse(stream.bufferedReader().use { it.readText() }, day)!!
            day++
        }
        return out
    }

    @Test
    fun batchOneParsesCompletely() {
        val b = batch()
        assertEquals(1, b.batch)
        assertEquals("batch 1 should carry 200 usable words", 200, b.words.size)
        assertTrue(b.words.all { it.en.isNotBlank() && it.ar.isNotBlank() })
        assertTrue("examples are what the exercises are built from", b.words.all { it.exampleEn.isNotBlank() })
        assertTrue(b.words.any { it.category.isNotBlank() })
    }

    @Test
    fun generatedLessonsFollowTheAuthoredOnes() {
        val authoredLessons = authored()
        val firstDay = authoredLessons.maxOf { it.day } + 1
        val generated = BankLessons.generate(batch().words, firstDay)

        assertEquals("200 words at 10 per lesson", 20, generated.size)
        assertEquals(firstDay, generated.first().day)
        assertTrue("generated lessons must be contiguous", generated.mapIndexed { i, l -> l.day == firstDay + i }.all { it })
        assertTrue(generated.all { it.vocab.size == BankLessons.WORDS_PER_LESSON })
        assertTrue(generated.all { it.source == LessonSource.VOCABULARY })
        assertTrue("a generated lesson must not claim grammar", generated.all { it.grammar == null })
        assertTrue("a generated lesson has no dialogue", generated.all { it.dialogue.isEmpty() })
        assertTrue("the title must say it is vocabulary", generated.all { it.titleAr.contains("كلمات جديدة") })
        assertTrue("every word comes from the bank", generated.all { l -> l.vocab.all { v -> v.ar.isNotBlank() } })
    }

    @Test
    fun generatedLessonsProduceRealExercises() {
        val authoredLessons = authored()
        val firstDay = authoredLessons.maxOf { it.day } + 1
        val generated = BankLessons.generate(batch().words, firstDay)
        val pool = authoredLessons + generated

        for (lesson in generated) {
            val exercises = ExerciseFactory.build(lesson, pool)
            assertTrue("lesson ${lesson.day} produced nothing", exercises.isNotEmpty())
            val types = exercises.map { it.type }.distinct()
            assertTrue("lesson ${lesson.day} only produced $types", types.size >= 4)
            assertTrue("lesson ${lesson.day} has no end-of-lesson test", exercises.any { it.type == ExerciseType.LESSON_TEST })
            for (e in exercises) {
                assertTrue("${e.type} answer is blank", e.answer.isNotBlank())
                if (e.options.isNotEmpty()) {
                    assertTrue("answer missing from options", e.options.contains(e.answer))
                    assertTrue("options repeat", e.options.distinct().size == e.options.size)
                }
                assertTrue(Grader.isCorrect(e, e.answer))
                assertFalse(Grader.isCorrect(e, "zzzqqq"))
            }
        }
    }

    @Test
    fun thePathSwallowsGeneratedLessonsWithoutSpecialCases() {
        val authoredLessons = authored()
        val firstDay = authoredLessons.maxOf { it.day } + 1
        val generated = BankLessons.generate(batch().words, firstDay)
        val all = authoredLessons + generated

        val stages = PathBuilder.build(all, emptySet())
        assertEquals(all.size, PathBuilder.totalNodes(stages))
        assertEquals("the next node is still day 1", 1, PathBuilder.nextNode(stages)!!.day)

        val done = (1..authoredLessons.size).toSet()
        val after = PathBuilder.build(all, done)
        assertEquals("the bank lessons continue right after the authored ones",
            firstDay, PathBuilder.nextNode(after)!!.day)
    }

    @Test
    fun mergingIsOrderedAndDoesNotDoubleAWord() {
        val b = batch()
        val merged = VocabBank.merge(listOf(b, b))
        assertEquals("a re-sent batch must not double the words", b.words.size, merged.size)
        assertEquals(b.words.first().en, merged.first().en)
    }

    @Test
    fun fiveThousandWordsStayUsable() {
        // Simulates the finished bank with entries shaped like the real ones.
        val base = batch().words
        val big = (1..25).flatMap { round ->
            base.map { it.copy(en = it.en + (if (round == 1) "" else " $round")) }
        }
        val lessons = BankLessons.generate(big, 53)
        assertEquals(500, lessons.size)
        assertTrue(lessons.all { it.vocab.size == 10 })
        assertTrue("days must be unique", lessons.map { it.day }.distinct().size == lessons.size)
    }
}
