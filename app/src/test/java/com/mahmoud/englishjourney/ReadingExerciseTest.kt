package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.ExerciseFactory
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import com.mahmoud.englishjourney.data.ReadingPack
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reading exercises come only from the content side's passage file, merged by lesson number. */
class ReadingExerciseTest {

    private fun readings() = ReadingPack.parse(
        javaClass.getResourceAsStream("/reading_passages.json")!!.bufferedReader().use { it.readText() }
    )

    private fun loadAll(): List<DayLesson> {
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
    fun passagesParseAndAreKeyedByLesson() {
        val r = readings()
        assertTrue("expected passages for the early lessons", r.size >= 40)
        assertTrue(r.containsKey(1))
        assertTrue(r[1]!!.text.isNotBlank())
        assertTrue(r[1]!!.questions.isNotEmpty())
    }

    @Test
    fun readingExercisesCarryTheirPassageAndGrade() {
        val all = loadAll()
        val r = readings()
        var produced = 0
        for (lesson in all) {
            val exercises = ExerciseFactory.build(lesson, all, emptyMap(), r)
            for (e in exercises.filter { it.type == ExerciseType.READING }) {
                produced++
                assertTrue("reading item without a passage", e.passage.isNotBlank())
                assertTrue("reading item without a question", e.promptEn.isNotBlank())
                assertTrue("answer missing from options", e.options.contains(e.answer))
                assertTrue("options repeat", e.options.distinct().size == e.options.size)
                assertTrue(Grader.isCorrect(e, e.answer))
                assertFalse(Grader.isCorrect(e, "zzzqqq"))
            }
        }
        assertTrue("no reading exercises were produced", produced > 0)
    }

    @Test
    fun lessonsWithoutAPassageGetNoReadingExercise() {
        val all = loadAll()
        val r = readings()
        val without = all.firstOrNull { !r.containsKey(it.day) }
        assertTrue("expected at least one bundled lesson with no passage yet", without != null)
        val exercises = ExerciseFactory.build(without!!, all, emptyMap(), r)
        assertTrue(exercises.none { it.type == ExerciseType.READING })
    }

    @Test
    fun aNewPassageLightsUpWithoutCodeChange() {
        val all = loadAll()
        val day = all.last().day
        val injected = mapOf(day to com.mahmoud.englishjourney.data.ReadingPassage(
            "This is a test passage.", listOf(
                com.mahmoud.englishjourney.data.ReadingQuestion("What is this?", listOf("a test passage", "a car"), "a test passage")
            )
        ))
        val exercises = ExerciseFactory.build(all.last(), all, emptyMap(), injected)
        assertTrue(exercises.any { it.type == ExerciseType.READING && it.passage == "This is a test passage." })
    }
}
