package com.mahmoud.englishjourney.data

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException

/**
 * Domain model of one curriculum day. Built from JSON assets, never hardcoded in code.
 * Every field has a safe fallback so a partially written day renders instead of crashing.
 */
data class DayLesson(
    val day: Int,
    val stage: Int,
    val titleAr: String,
    val goalsAr: List<String>,
    val vocab: List<VocabItem>,
    val grammar: GrammarPoint?,
    val dialogue: List<DialogueLine>,
    val tasksAr: List<String>,
    val quiz: List<QuizItem>,
    /** Authored lesson from the curriculum packs, or a lesson generated from the word bank. */
    val source: LessonSource = LessonSource.AUTHORED
)

enum class LessonSource { AUTHORED, VOCABULARY }

data class VocabItem(
    val en: String,
    val ar: String,
    val exampleEn: String,
    val exampleAr: String
)

data class GrammarPoint(
    val ruleAr: String,
    val whyAr: String,
    val structure: String,
    val positive: String,
    val negative: String,
    val question: String,
    val commonMistakeAr: String
)

data class DialogueLine(val speaker: String, val en: String, val ar: String)

data class QuizItem(val qAr: String, val options: List<String>, val answer: String) {
    val isValid: Boolean get() = options.isNotEmpty() && options.contains(answer)
}

/** Raw JSON shape, all nullable: a missing key must not blow up the loader. */
internal data class DayLessonDto(
    val day: Int?,
    val stage: Int?,
    val title_ar: String?,
    val goals_ar: List<String>?,
    val vocab: List<VocabDto>?,
    val grammar: GrammarDto?,
    val dialogue: List<DialogueDto>?,
    val tasks_ar: List<String>?,
    val quiz: List<QuizDto>?
)

internal data class VocabDto(
    val en: String?, val ar: String?, val example_en: String?, val example_ar: String?
)

internal data class GrammarDto(
    val rule_ar: String?, val why_ar: String?, val structure: String?,
    val positive: String?, val negative: String?, val question: String?, val common_mistake_ar: String?
)

internal data class DialogueDto(val speaker: String?, val en: String?, val ar: String?)

internal data class QuizDto(val q_ar: String?, val options: List<String>?, val answer: String?)

object CurriculumParser {
    private val gson = Gson()

    /** Returns null when the payload is not usable JSON for a day. Never throws on bad shape. */
    fun parse(json: String, expectedDay: Int): DayLesson? {
        val dto = try {
            gson.fromJson(json, DayLessonDto::class.java)
        } catch (e: JsonSyntaxException) {
            return null
        } ?: return null

        val day = dto.day ?: expectedDay
        if (day <= 0) return null

        val vocab = dto.vocab.orEmpty().mapNotNull { v ->
            val en = v.en?.trim().orEmpty()
            if (en.isEmpty()) null else VocabItem(
                en = en,
                ar = v.ar?.trim().orEmpty(),
                exampleEn = v.example_en?.trim().orEmpty(),
                exampleAr = v.example_ar?.trim().orEmpty()
            )
        }

        val dialogue = dto.dialogue.orEmpty().mapNotNull { line ->
            val en = line.en?.trim().orEmpty()
            if (en.isEmpty()) null else DialogueLine(
                speaker = line.speaker?.trim().orEmpty(),
                en = en,
                ar = line.ar?.trim().orEmpty()
            )
        }

        val quiz = dto.quiz.orEmpty().mapNotNull { q ->
            val question = q.q_ar?.trim().orEmpty()
            val options = q.options.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
            if (question.isEmpty() || options.size < 2) null
            else QuizItem(question, options, q.answer?.trim().orEmpty())
        }.filter { it.isValid }

        val g = dto.grammar
        val grammar = if (g == null || (g.rule_ar.isNullOrBlank() && g.structure.isNullOrBlank())) {
            null
        } else {
            GrammarPoint(
                ruleAr = g.rule_ar.orEmpty(),
                whyAr = g.why_ar.orEmpty(),
                structure = g.structure.orEmpty(),
                positive = g.positive.orEmpty(),
                negative = g.negative.orEmpty(),
                question = g.question.orEmpty(),
                commonMistakeAr = g.common_mistake_ar.orEmpty()
            )
        }

        return DayLesson(
            day = day,
            stage = stageForDay(day), // canonical map wins over the file field
            titleAr = dto.title_ar?.trim().orEmpty().ifEmpty { "اليوم $day" },
            goalsAr = dto.goals_ar.orEmpty().map { it.trim() }.filter { it.isNotEmpty() },
            vocab = vocab,
            grammar = grammar,
            dialogue = dialogue,
            tasksAr = dto.tasks_ar.orEmpty().map { it.trim() }.filter { it.isNotEmpty() },
            quiz = quiz
        )
    }

    /**
     * Stages follow the curriculum map for the first packs: 1-7, 8-14, 15-21, 22-28, 29-35, 36-45.
     * Lessons after that keep advancing through stages instead of being capped, so later packs
     * stay ordered without any code change.
     */
    fun stageForDay(day: Int): Int = when {
        day <= 7 -> 1
        day <= 14 -> 2
        day <= 21 -> 3
        day <= 28 -> 4
        day <= 35 -> 5
        day <= 45 -> 6
        else -> 6 + ((day - 46) / 15 + 1)
    }
}

/**
 * Which lesson comes next. Pure logic so it can be tested without Android: nothing here knows
 * about a fixed number of lessons, and finishing the bundled ones is never "the end".
 */
object LessonPlan {

    /** First bundled lesson that is not finished, or one past the last bundled lesson. */
    fun nextLesson(available: List<Int>, completed: Set<Int>): Int {
        val sorted = available.sorted()
        sorted.firstOrNull { it !in completed }?.let { return it }
        return (sorted.maxOrNull() ?: 0) + 1
    }

    /** True when the learner has finished everything this build carries. More may still come. */
    fun allBundledDone(available: List<Int>, completed: Set<Int>): Boolean =
        available.isNotEmpty() && available.all { it in completed }

    /** True when the lesson number is past the bundled content. */
    fun isBeyondBundled(available: List<Int>, day: Int): Boolean =
        day > (available.maxOrNull() ?: 0)
}

object StageNames {
    fun ar(stage: Int): String = when (stage) {
        1 -> "المرحلة الأولى: التأسيس"
        2 -> "المرحلة الثانية: تكوين الجمل"
        3 -> "المرحلة الثالثة: التواصل اليومي"
        4 -> "المرحلة الرابعة: توسيع المحادثة"
        5 -> "المرحلة الخامسة: المحادثات العملية"
        6 -> "المرحلة السادسة: تحدي المحادثة"
        else -> "مرحلة متقدمة ($stage)"
    }
}
