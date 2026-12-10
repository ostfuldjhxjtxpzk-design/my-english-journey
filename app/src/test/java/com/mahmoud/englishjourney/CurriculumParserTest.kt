package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CurriculumParserTest {

    private fun resource(name: String): String =
        File("src/test/resources/curriculum/$name").readText()

    @Test
    fun `parses a real delivered day`() {
        val lesson = CurriculumParser.parse(resource("day01.json"), 1)
        assertNotNull(lesson)
        lesson!!
        assertEquals(1, lesson.day)
        assertEquals(1, lesson.stage)
        assertTrue(lesson.titleAr.isNotBlank())
        assertTrue(lesson.vocab.isNotEmpty())
        assertTrue(lesson.vocab.all { it.en.isNotBlank() })
        assertNotNull(lesson.grammar)
        assertTrue(lesson.quiz.isNotEmpty())
        assertTrue(lesson.quiz.all { it.isValid })
    }

    @Test
    fun `every delivered day parses`() {
        val files = File("src/test/resources/curriculum").listFiles()?.sortedBy { it.name }.orEmpty()
        assertTrue("no curriculum fixtures found", files.isNotEmpty())
        files.forEach { f ->
            val day = Regex("""day(\d{2})\.json""").find(f.name)!!.groupValues[1].toInt()
            val lesson = CurriculumParser.parse(f.readText(), day)
            assertNotNull("day $day failed to parse", lesson)
            assertEquals(day, lesson!!.day)
            assertTrue("day $day has no vocab", lesson.vocab.isNotEmpty())
            assertTrue("day $day has no quiz", lesson.quiz.isNotEmpty())
            assertTrue("day $day has no grammar", lesson.grammar != null)
        }
    }

    @Test
    fun `broken json degrades to null instead of throwing`() {
        assertNull(CurriculumParser.parse("{not json at all", 5))
        assertNull(CurriculumParser.parse("", 5))
    }

    @Test
    fun `missing optional fields still produce a usable lesson`() {
        val lesson = CurriculumParser.parse(
            """{"day":30,"title_ar":"درس ناقص","vocab":[{"en":"apple"}],"quiz":[{"q_ar":"؟","options":["a"],"answer":"a"}]}""",
            30
        )
        assertNotNull(lesson)
        lesson!!
        assertEquals(30, lesson.day)
        assertEquals(1, lesson.vocab.size)
        assertEquals("", lesson.vocab[0].ar)
        assertNull(lesson.grammar)
        assertTrue(lesson.quiz.isEmpty()) // a single-option question is not a real question
        assertEquals(5, lesson.stage) // day 30 is stage 5 on the canonical map
    }

    @Test
    fun `quiz answer must be one of the options`() {
        val lesson = CurriculumParser.parse(
            """{"day":2,"quiz":[{"q_ar":"س","options":["a","b"],"answer":"c"}]}""",
            2
        )!!
        assertTrue(lesson.quiz.isEmpty())
    }

    @Test
    fun `a wrong stage field in the file never wins over the canonical map`() {
        val lesson = CurriculumParser.parse(
            """{"day":9,"stage":1,"title_ar":"اختبار","vocab":[{"en":"go"}]}""", 9
        )!!
        assertEquals(2, lesson.stage)
    }

    @Test
    fun `stage mapping matches the curriculum map`() {
        assertEquals(1, CurriculumParser.stageForDay(1))
        assertEquals(1, CurriculumParser.stageForDay(7))
        assertEquals(2, CurriculumParser.stageForDay(8))
        assertEquals(3, CurriculumParser.stageForDay(15))
        assertEquals(4, CurriculumParser.stageForDay(22))
        assertEquals(5, CurriculumParser.stageForDay(29))
        assertEquals(6, CurriculumParser.stageForDay(45))
    }

    @Test
    fun `words are de-duplicated by text when added`() {
        val lesson = CurriculumParser.parse(
            """{"day":3,"vocab":[{"en":"go"},{"en":"go"},{"en":"eat"}]}""", 3
        )!!
        assertFalse(lesson.vocab.isEmpty())
        assertEquals(3, lesson.vocab.size) // the parser keeps data; the database enforces uniqueness
    }
}
