package com.mahmoud.englishjourney

import com.google.gson.JsonParser
import com.mahmoud.englishjourney.data.CurriculumParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Hard gate on the delivered curriculum. Every lesson file present must be well formed, and the
 * first 45 must all be there. The set is open ended: a new pack is one more file, and a bad file
 * fails the build instead of being skipped at runtime.
 */
class CurriculumIntegrityTest {

    private val dir = File("src/test/resources/curriculum")

    private fun files(): List<File> =
        dir.listFiles { f -> f.name.endsWith(".json") }?.sortedBy { it.name }.orEmpty()

    @Test
    fun `the first 45 lessons are present and the set keeps growing`() {
        val days = files().map { Regex("""day(\d{2})\.json""").find(it.name)!!.groupValues[1].toInt() }
        assertTrue("missing from the first 45: " + ((1..45).toList() - days.toSet()), days.containsAll((1..45).toList()))
        assertEquals("duplicate lesson numbers", days.distinct(), days)
        assertEquals("lesson numbers must run 1..max without gaps", (1..days.max()).toList(), days.sorted())
    }

    @Test
    fun `every file has the agreed schema, right day number and right word count`() {
        val problems = mutableListOf<String>()
        files().forEach { f ->
            val expectedDay = Regex("""day(\d{2})\.json""").find(f.name)!!.groupValues[1].toInt()
            val raw = f.readText()
            val obj = try {
                JsonParser.parseString(raw).asJsonObject
            } catch (e: Exception) {
                problems.add("${f.name}: not valid JSON")
                return@forEach
            }

            listOf("day", "stage", "title_ar", "goals_ar", "vocab", "grammar", "dialogue", "tasks_ar", "quiz")
                .forEach { key -> if (!obj.has(key)) problems.add("${f.name}: missing key '$key'") }

            val day = obj.get("day")?.asInt ?: -1
            if (day != expectedDay) problems.add("${f.name}: says day $day")

            val vocab = obj.getAsJsonArray("vocab")
            val expectedWords = if (expectedDay <= 7) 6 else 10
            if (vocab.size() != expectedWords) problems.add("${f.name}: ${vocab.size()} words, expected $expectedWords")
            vocab.forEachIndexed { i, v ->
                val o = v.asJsonObject
                listOf("en", "ar", "example_en", "example_ar").forEach { k ->
                    if (!o.has(k) || o.get(k).asString.isBlank()) problems.add("${f.name}: vocab[$i].$k is empty")
                }
            }

            val quiz = obj.getAsJsonArray("quiz")
            if (quiz.size() < 2) problems.add("${f.name}: only ${quiz.size()} quiz questions")
            quiz.forEachIndexed { i, q ->
                val o = q.asJsonObject
                val options = o.getAsJsonArray("options").map { it.asString }
                val answer = o.get("answer").asString
                if (!options.contains(answer)) problems.add("${f.name}: quiz[$i] answer '$answer' not in options")
            }

            val g = obj.getAsJsonObject("grammar")
            listOf("rule_ar", "why_ar", "structure", "positive", "negative", "question", "common_mistake_ar")
                .forEach { k ->
                    if (!g.has(k) || g.get(k).asString.isBlank()) problems.add("${f.name}: grammar.$k is empty")
                }

            if (obj.getAsJsonArray("dialogue").size() < 2) problems.add("${f.name}: dialogue too short")
            if (obj.getAsJsonArray("goals_ar").size() < 1) problems.add("${f.name}: no goals")

            val lesson = CurriculumParser.parse(raw, expectedDay)
            if (lesson == null) {
                problems.add("${f.name}: parser returned null")
            } else {
                if (lesson.stage != CurriculumParser.stageForDay(expectedDay)) {
                    problems.add("${f.name}: stage ${lesson.stage} != map ${CurriculumParser.stageForDay(expectedDay)}")
                }
                if (lesson.vocab.size != vocab.size()) problems.add("${f.name}: parser dropped words")
                if (lesson.quiz.size != quiz.size()) problems.add("${f.name}: parser dropped quiz items")
            }
        }

        if (problems.isNotEmpty()) fail("curriculum problems:\n" + problems.joinToString("\n"))
    }

    @Test
    fun `no duplicate vocabulary inside a day`() {
        val problems = mutableListOf<String>()
        files().forEach { f ->
            val obj = JsonParser.parseString(f.readText()).asJsonObject
            val words = obj.getAsJsonArray("vocab").map { it.asJsonObject.get("en").asString.lowercase() }
            if (words.size != words.distinct().size) problems.add("${f.name}: repeated word")
        }
        assertTrue(problems.joinToString(), problems.isEmpty())
    }
}
