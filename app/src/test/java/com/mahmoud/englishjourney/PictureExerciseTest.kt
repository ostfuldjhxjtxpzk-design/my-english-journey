package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.ExerciseFactory
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import com.mahmoud.englishjourney.data.PictureKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The picture exercise runs only from the content side's own word-to-emoji key. */
class PictureExerciseTest {

    private fun key(): Map<String, String> {
        val json = javaClass.getResourceAsStream("/emoji_map.json")!!.bufferedReader().use { it.readText() }
        return PictureKey.parse(json)
    }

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
    fun keyParsesAndHasRealWords() {
        val k = key()
        assertTrue("picture key looks empty", k.size >= 30)
        assertTrue(k.containsKey("water"))
    }

    @Test
    fun pictureItemsOnlyUseWordsFromTheKey() {
        val k = key()
        val all = loadAll()
        var produced = 0
        for (lesson in all) {
            val exercises = ExerciseFactory.build(lesson, all, k)
            for (e in exercises.filter { it.type == ExerciseType.PICTURE_CHOICE }) {
                produced++
                assertTrue("picture word not in the key: ${e.answer}", k.containsKey(e.answer))
                assertTrue("missing emoji on a picture item", e.picture.isNotBlank())
                assertTrue("answer missing from options", e.options.contains(e.answer))
                assertTrue("options repeat", e.options.distinct().size == e.options.size)
                assertTrue(Grader.isCorrect(e, e.answer))
                assertFalse(Grader.isCorrect(e, "zzzqqq"))
            }
        }
        assertTrue("no picture exercises were produced from 52 packs", produced > 0)
    }

    @Test
    fun noKeyMeansNoPictureExercises() {
        val all = loadAll()
        val exercises = ExerciseFactory.build(all.first { it.day == 1 }, all, emptyMap())
        assertTrue(exercises.none { it.type == ExerciseType.PICTURE_CHOICE })
    }
}
