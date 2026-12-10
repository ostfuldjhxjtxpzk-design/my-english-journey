package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.Exercise
import com.mahmoud.englishjourney.data.ExerciseFactory
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The exercise engine is the core of the app, so it is tested against the real curriculum
 * assets, not against hand-made fixtures. If a lesson file changes shape in a way that
 * breaks generation, this fails.
 */
class ExerciseFactoryTest {

    private fun loadAll(): List<DayLesson> {
        val out = mutableListOf<DayLesson>()
        var day = 1
        while (true) {
            val name = "/curriculum/day%02d.json".format(day)
            val stream = javaClass.getResourceAsStream(name) ?: break
            val json = stream.bufferedReader().use { it.readText() }
            val lesson = CurriculumParser.parse(json, day)
                ?: error("day $day failed to parse")
            out += lesson
            day++
        }
        return out
    }

    @Test
    fun everyBundledLessonProducesAnswerableExercises() {
        val all = loadAll()
        assertTrue("no lessons found on the test classpath", all.size >= 45)

        for (lesson in all) {
            val exercises = ExerciseFactory.build(lesson, all)
            assertTrue("day ${lesson.day} produced no exercises", exercises.isNotEmpty())

            for (e in exercises) {
                val label = "day ${lesson.day} ${e.type} ${e.id}"
                assertTrue("$label has a blank answer", e.answer.isNotBlank())
                assertTrue("$label has a blank prompt", e.promptAr.isNotBlank() || e.promptEn.isNotBlank())

                if (e.type in setOf(
                        ExerciseType.CHOOSE_ANSWER, ExerciseType.WORD_MEANING, ExerciseType.FILL_BLANK,
                        ExerciseType.LISTEN_CHOOSE, ExerciseType.FIND_ERROR, ExerciseType.DIALOGUE_REPLY
                    )
                ) {
                    assertTrue("$label has fewer than 2 options", e.options.size >= 2)
                    assertTrue("$label options repeat", e.options.distinct().size == e.options.size)
                    assertTrue("$label answer missing from its options", e.options.contains(e.answer))
                    assertTrue("$label options are blank", e.options.none { it.isBlank() })
                }

                if (e.type == ExerciseType.MATCH_WORDS) {
                    assertTrue("$label needs 3+ pairs", e.pairs.size >= 3)
                }

                if (e.type == ExerciseType.ORDER_WORDS || e.type == ExerciseType.BUILD_FROM_PROMPT) {
                    assertEquals(
                        "$label word bank does not match the answer",
                        e.answer.split(' ').sorted(),
                        e.words.sorted()
                    )
                    assertTrue("$label bank is already in the right order", e.words.joinToString(" ") != e.answer)
                }

                // The canonical answer must grade as correct, and a wrong one must not.
                assertTrue("$label does not accept its own answer", Grader.isCorrect(e, e.answer))
                assertFalse("$label accepts nonsense", Grader.isCorrect(e, "zzzqqq"))

                if (e.type == ExerciseType.ORDER_WORDS || e.type == ExerciseType.BUILD_FROM_PROMPT) {
                    assertTrue(
                        "$label word order rejected",
                        Grader.wordOrderCorrect(e, e.answer.split(' '))
                    )
                    assertFalse(
                        "$label accepted reversed word order",
                        Grader.wordOrderCorrect(e, e.answer.split(' ').reversed())
                    )
                }
            }
        }
    }

    @Test
    fun lessonMixIsVariedAndStable() {
        val all = loadAll()
        val day1 = all.first { it.day == 1 }

        val first = ExerciseFactory.build(day1, all)
        val second = ExerciseFactory.build(day1, all)
        assertEquals("the same lesson must build the same set", first.map { it.id }, second.map { it.id })
        assertEquals(first.map { it.answer }, second.map { it.answer })

        val types = first.map { it.type }.distinct()
        assertTrue("day 1 only produced $types", types.size >= 5)
        assertTrue("day 1 has no end-of-lesson test", first.any { it.type == ExerciseType.LESSON_TEST })
        assertEquals("the test must come last", ExerciseType.LESSON_TEST, first.last().type)
    }

    @Test
    fun differentDaysDifferInOrder() {
        val all = loadAll()
        val a = ExerciseFactory.build(all.first { it.day == 1 }, all)
        val b = ExerciseFactory.build(all.first { it.day == 2 }, all)
        assertTrue("day 1 and day 2 produced identical ordering", a.map { it.type } != b.map { it.type })
    }

    @Test
    fun gradingIsLenientAboutFormattingAndStrictAboutWords() {
        val e = Exercise(
            id = "t", type = ExerciseType.TRANSLATE_AR_EN, promptAr = "ترجم",
            answer = "I am fine."
        )
        assertTrue(Grader.isCorrect(e, "i am fine"))
        assertTrue(Grader.isCorrect(e, "  I   am fine!  "))
        assertFalse(Grader.isCorrect(e, "I fine"))
        assertFalse(Grader.isCorrect(e, "am I fine"))

        val ar = Exercise(id = "t2", type = ExerciseType.TRANSLATE_EN_AR, promptAr = "ترجم", answer = "أنا بخير")
        assertTrue("Arabic alef variants should match", Grader.isCorrect(ar, "انا بخير"))
        assertFalse(Grader.isCorrect(ar, "انا تعبان"))
    }
}
