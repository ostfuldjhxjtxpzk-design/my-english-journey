package com.mahmoud.englishjourney.data

import kotlin.random.Random

/**
 * The exercise engine. Every exercise is generated from the day's own curriculum content:
 * its vocabulary, its example sentences, its grammar point and its dialogue. Nothing here
 * invents English, and nothing is a canned reply: the answer, the distractors and the
 * explanation all come from the lesson JSON.
 */
enum class ExerciseType(val labelAr: String) {
    CHOOSE_ANSWER("اختار الإجابة الصحيحة"),
    WORD_MEANING("اختار معنى الكلمة"),
    MATCH_WORDS("وصّل الكلمة بمعناها"),
    PICTURE_CHOICE("اختار الكلمة اللي تناسب الصورة"),
    ORDER_WORDS("رتّب الكلمات"),
    FILL_BLANK("كمّل الجملة"),
    LISTEN_CHOOSE("اسمع واختار"),
    TRANSLATE_AR_EN("ترجم للإنجليزي"),
    TRANSLATE_EN_AR("ترجم للعربي"),
    FIND_ERROR("اكتشف الغلط"),
    BUILD_FROM_PROMPT("كوّن الجملة"),
    DIALOGUE_REPLY("اختار الرد المناسب"),
    READING("اقرا و جاوب"),
    LESSON_TEST("اختبار الدرس")
}

data class Exercise(
    val id: String,
    val type: ExerciseType,
    val promptAr: String,
    val promptEn: String = "",
    /** Text the device speaks for a listening item. Empty when the item is not audio. */
    val audioEn: String = "",
    val options: List<String> = emptyList(),
    val answer: String,
    /** Other wordings that are also correct for typed answers. */
    val accepted: List<String> = emptyList(),
    /** Word bank for ORDER_WORDS / BUILD_FROM_PROMPT, already shuffled. */
    val words: List<String> = emptyList(),
    /** Left-to-right pairs for MATCH_WORDS. */
    val pairs: List<Pair<String, String>> = emptyList(),
    val explanationAr: String = "",
    val exampleEn: String = "",
    val exampleAr: String = "",
    /** Emoji shown for a picture item, when the word is in the picture key. */
    val picture: String = "",
    /** Reading passage shown above a comprehension question. */
    val passage: String = ""
) {
    val isTyped: Boolean
        get() = type == ExerciseType.TRANSLATE_AR_EN ||
            type == ExerciseType.TRANSLATE_EN_AR ||
            type == ExerciseType.ORDER_WORDS ||
            type == ExerciseType.BUILD_FROM_PROMPT

    val needsAudio: Boolean get() = type == ExerciseType.LISTEN_CHOOSE
}

/** Grading. Lenient about case, spacing, punctuation and Arabic letter variants; strict about words. */
object Grader {

    fun normalize(text: String): String {
        var s = text.trim().lowercase()
        // Arabic letter variants people type interchangeably.
        s = s.replace('\u0623', '\u0627').replace('\u0625', '\u0627').replace('\u0622', '\u0627')
        s = s.replace('\u0649', '\u064a').replace('\u0629', '\u0647')
        s = s.replace('\u0640', ' ')
        // Drop punctuation, keep letters, digits and single spaces.
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when {
                ch.isLetterOrDigit() -> sb.append(ch)
                ch == '\'' || ch == '\u2019' || ch == '\u2018' -> Unit
                else -> sb.append(' ')
            }
        }
        return sb.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }

    fun isCorrect(exercise: Exercise, given: String): Boolean {
        val g = normalize(given)
        if (g.isEmpty()) return false
        if (g == normalize(exercise.answer)) return true
        return exercise.accepted.any { normalize(it) == g }
    }

    /** For a word-order answer: right words in the right order. */
    fun wordOrderCorrect(exercise: Exercise, givenWords: List<String>): Boolean =
        normalize(givenWords.joinToString(" ")) == normalize(exercise.answer)
}

/**
 * Builds one lesson's worth of exercises. The same lesson always produces the same set
 * (seeded by the day) so a learner can come back to it, while different days differ in
 * order and mix.
 */
object ExerciseFactory {

    private const val MAX_CORE = 12
    private const val MAX_TEST = 4

    /**
     * @param pictureKey word to emoji, supplied by the content side. A picture exercise is
     * only offered for words that are in it: no picture is ever drawn for a word by guesswork.
     */
    fun build(
        lesson: DayLesson,
        pool: List<DayLesson>,
        pictureKey: Map<String, String> = emptyMap(),
        readings: Map<Int, ReadingPassage> = emptyMap()
    ): List<Exercise> {
        val rnd = Random(lesson.day * 7919L)
        val core = mutableListOf<Exercise>()
        val others = pool.filter { it.day != lesson.day }

        core += wordMeaning(lesson, others, rnd)
        core += chooseAnswer(lesson, pool, rnd)
        core += orderWords(lesson, rnd)
        core += fillBlank(lesson, others, rnd)
        core += listenChoose(lesson, others, rnd)
        core += translateArEn(lesson, rnd)
        core += translateEnAr(lesson, rnd)
        core += findError(lesson)
        core += buildFromPrompt(lesson, rnd)
        core += matchWords(lesson, rnd)
        core += pictureChoice(lesson, pictureKey, rnd)
        core += reading(lesson, readings, rnd)
        core += dialogueReply(lesson, others, rnd)

        // Shuffle so the mix differs per day, but never drop a reading passage or the
        // matching item: those come from the content side and are the point of the lesson.
        val reserved = core.filter { it.type == ExerciseType.READING || it.type == ExerciseType.MATCH_WORDS }
        val free = core - reserved.toSet()
        val budget = (MAX_CORE - reserved.size).coerceAtLeast(1)
        val ordered = (free.shuffled(rnd).take(budget) + reserved).shuffled(rnd)

        val test = chooseAnswer(lesson, pool, rnd)
            .shuffled(rnd)
            .take(MAX_TEST)
            .map { it.copy(id = "d${lesson.day}-test-${it.id}", type = ExerciseType.LESSON_TEST, promptAr = "اختبار الدرس: ${it.promptAr}") }

        val all = ordered + test
        return all.mapIndexed { i, e -> if (e.id.startsWith("d${lesson.day}-")) e.copy(id = "d${lesson.day}-$i-${e.type.name}") else e }
    }

    // ---- generators ----

    private fun wordMeaning(lesson: DayLesson, others: List<DayLesson>, rnd: Random): List<Exercise> {
        val distractors = (lesson.vocab.map { it.ar } + others.flatMap { d -> d.vocab.map { it.ar } })
            .filter { it.isNotBlank() }
            .distinct()
        return lesson.vocab.filter { it.ar.isNotBlank() }.mapIndexed { i, v ->
            val opts = (listOf(v.ar) + pickN(distractors.filter { it != v.ar }, 2, rnd)).shuffled(rnd)
            Exercise(
                id = "wm$i",
                type = ExerciseType.WORD_MEANING,
                promptAr = "يعني إيه \"${v.en}\"؟",
                promptEn = v.en,
                options = opts,
                answer = v.ar,
                explanationAr = if (v.exampleEn.isNotBlank()) "مثال: ${v.exampleEn}" else "",
                exampleEn = v.exampleEn,
                exampleAr = v.exampleAr
            )
        }
    }

    private fun chooseAnswer(lesson: DayLesson, pool: List<DayLesson>, rnd: Random): List<Exercise> {
        if (lesson.quiz.isEmpty()) return derivedTest(lesson, pool, rnd)
        return lesson.quiz.mapIndexed { i, q ->
            Exercise(
                id = "ca$i",
                type = ExerciseType.CHOOSE_ANSWER,
                promptAr = q.qAr,
                options = q.options.shuffled(rnd),
                answer = q.answer,
                explanationAr = lesson.grammar?.ruleAr.orEmpty(),
                exampleEn = lesson.grammar?.positive.orEmpty(),
                exampleAr = ""
            )
        }
    }

    /**
     * End-of-lesson test for a lesson that has no authored quiz (a bank lesson). Every item is
     * built from that lesson's own words: the meaning of one of them, with the other meanings
     * from the same lesson as the wrong options.
     */
    private fun derivedTest(lesson: DayLesson, pool: List<DayLesson>, rnd: Random): List<Exercise> {
        val words = lesson.vocab.filter { it.ar.isNotBlank() }
        if (words.size < 3) return emptyList()
        return words.take(4).mapIndexed { i, v ->
            val wrong = words.filter { it.ar != v.ar }.map { it.ar }.shuffled(rnd).take(2)
            Exercise(
                id = "dt$i",
                type = ExerciseType.CHOOSE_ANSWER,
                promptAr = "يعني إيه \"${v.en}\"؟",
                promptEn = v.en,
                options = (listOf(v.ar) + wrong).shuffled(rnd),
                answer = v.ar,
                explanationAr = if (v.exampleEn.isNotBlank()) "مثال: ${v.exampleEn} — ${v.exampleAr}" else ""
            )
        }
    }

    private fun orderWords(lesson: DayLesson, rnd: Random): List<Exercise> =
        lesson.vocab.filter { it.exampleEn.isNotBlank() && it.exampleEn.split(' ').size >= 3 }
            .mapIndexed { i, v ->
                val tokens = v.exampleEn.split(' ').filter { it.isNotBlank() }
                Exercise(
                    id = "ow$i",
                    type = ExerciseType.ORDER_WORDS,
                    promptAr = "رتّب الكلمات عشان تعمل جملة",
                    promptEn = v.exampleAr,
                    words = shuffledNotSame(tokens, rnd),
                    answer = tokens.joinToString(" "),
                    explanationAr = "المعنى: ${v.exampleAr}",
                    exampleEn = v.exampleEn,
                    exampleAr = v.exampleAr
                )
            }

    private fun fillBlank(lesson: DayLesson, others: List<DayLesson>, rnd: Random): List<Exercise> {
        val bank = (lesson.vocab.flatMap { it.exampleEn.split(' ') } +
            others.flatMap { d -> d.vocab.flatMap { it.exampleEn.split(' ') } })
            .filter { it.length > 2 && it.all { c -> c.isLetter() } }
            .distinct()
        return lesson.vocab.filter { it.exampleEn.isNotBlank() }.mapNotNull { v ->
            val tokens = v.exampleEn.split(' ').filter { it.isNotBlank() }
            val idx = tokens.indexOfFirst { it.length > 2 && it.all { c -> c.isLetter() } }
            if (idx < 0) return@mapNotNull null
            val missing = tokens[idx]
            val blanked = tokens.toMutableList().also { it[idx] = "____" }.joinToString(" ")
            val opts = (listOf(missing) + pickN(bank.filter { it != missing }, 2, rnd)).shuffled(rnd)
            Exercise(
                id = "fb${v.en.hashCode()}",
                type = ExerciseType.FILL_BLANK,
                promptAr = "كمّل الجملة بالكلمة الناقصة",
                promptEn = blanked,
                options = opts,
                answer = missing,
                explanationAr = v.exampleAr,
                exampleEn = v.exampleEn,
                exampleAr = v.exampleAr
            )
        }
    }

    private fun listenChoose(lesson: DayLesson, others: List<DayLesson>, rnd: Random): List<Exercise> {
        val bank = (lesson.vocab.map { it.exampleEn } + others.flatMap { d -> d.vocab.map { it.exampleEn } })
            .filter { it.isNotBlank() }.distinct()
        return lesson.vocab.filter { it.exampleEn.isNotBlank() }.map { v ->
            val opts = (listOf(v.exampleEn) + pickN(bank.filter { it != v.exampleEn }, 2, rnd)).shuffled(rnd)
            Exercise(
                id = "lc${v.en.hashCode()}",
                type = ExerciseType.LISTEN_CHOOSE,
                promptAr = "اسمع الجملة واختار اللي سمعته",
                audioEn = v.exampleEn,
                options = opts,
                answer = v.exampleEn,
                explanationAr = v.exampleAr,
                exampleEn = v.exampleEn,
                exampleAr = v.exampleAr
            )
        }
    }

    private fun translateArEn(lesson: DayLesson, rnd: Random): List<Exercise> =
        lesson.vocab.filter { it.exampleAr.isNotBlank() && it.exampleEn.isNotBlank() }
            .mapIndexed { i, v ->
                Exercise(
                    id = "ta$i",
                    type = ExerciseType.TRANSLATE_AR_EN,
                    promptAr = "ترجم الجملة للإنجليزي",
                    promptEn = v.exampleAr,
                    answer = v.exampleEn,
                    explanationAr = "استخدم نفس ترتيب الكلمات اللي في الدرس",
                    exampleEn = v.exampleEn,
                    exampleAr = v.exampleAr
                )
            }

    private fun translateEnAr(lesson: DayLesson, rnd: Random): List<Exercise> =
        lesson.vocab.filter { it.exampleAr.isNotBlank() && it.exampleEn.isNotBlank() }
            .mapIndexed { i, v ->
                Exercise(
                    id = "te$i",
                    type = ExerciseType.TRANSLATE_EN_AR,
                    promptAr = "ترجم الجملة للعربي",
                    promptEn = v.exampleEn,
                    answer = v.exampleAr,
                    accepted = v.exampleAr.split('،', ',').map { it.trim() }.filter { it.isNotBlank() },
                    exampleEn = v.exampleEn,
                    exampleAr = v.exampleAr
                )
            }

    /**
     * "Which sentence is correct?" built from the day's own common-mistake note: the wrong
     * form is quoted in Latin script inside the Arabic explanation, so we take it from there
     * and pair it with the correct form from the same grammar point.
     */
    private fun findError(lesson: DayLesson): List<Exercise> {
        val g = lesson.grammar ?: return emptyList()
        if (g.commonMistakeAr.isBlank() || g.positive.isBlank()) return emptyList()
        val wrong = LATIN_SPAN.find(g.commonMistakeAr)?.value?.trim()?.trimEnd('.', '،') ?: return emptyList()
        if (wrong.isBlank() || Grader.normalize(wrong) == Grader.normalize(g.positive)) return emptyList()
        return listOf(
            Exercise(
                id = "fe0",
                type = ExerciseType.FIND_ERROR,
                promptAr = "واحدة من الجملتين فيها غلط. اختار الصح",
                options = listOf(g.positive, wrong),
                answer = g.positive,
                explanationAr = g.commonMistakeAr,
                exampleEn = g.positive,
                exampleAr = ""
            )
        )
    }

    private fun buildFromPrompt(lesson: DayLesson, rnd: Random): List<Exercise> =
        lesson.vocab.filter { it.exampleEn.isNotBlank() && it.exampleEn.split(' ').size >= 3 }
            .mapIndexed { i, v ->
                val tokens = v.exampleEn.split(' ').filter { it.isNotBlank() }
                Exercise(
                    id = "bp$i",
                    type = ExerciseType.BUILD_FROM_PROMPT,
                    promptAr = "كوّن الجملة الإنجليزي من الكلمات",
                    promptEn = v.exampleAr,
                    words = shuffledNotSame(tokens, rnd),
                    answer = tokens.joinToString(" "),
                    explanationAr = v.exampleAr,
                    exampleEn = v.exampleEn,
                    exampleAr = v.exampleAr
                )
            }

    private fun matchWords(lesson: DayLesson, rnd: Random): List<Exercise> {
        val usable = lesson.vocab.filter { it.ar.isNotBlank() }
        if (usable.size < 3) return emptyList()
        val picked = usable.shuffled(rnd).take(4)
        return listOf(
            Exercise(
                id = "mw0",
                type = ExerciseType.MATCH_WORDS,
                promptAr = "وصّل كل كلمة بمعناها",
                pairs = picked.map { it.en to it.ar },
                answer = picked.joinToString(" | ") { "${it.en}=${it.ar}" },
                explanationAr = ""
            )
        )
    }

    private fun pictureChoice(
        lesson: DayLesson,
        pictureKey: Map<String, String>,
        rnd: Random
    ): List<Exercise> {
        if (pictureKey.isEmpty()) return emptyList()
        val words = pictureKey.keys.toList()
        return lesson.vocab.mapNotNull { v ->
            val key = words.firstOrNull { it.equals(v.en.trim(), ignoreCase = true) } ?: return@mapNotNull null
            val emoji = pictureKey[key].orEmpty()
            if (emoji.isBlank()) return@mapNotNull null
            val distractors = pickN(words.filter { !it.equals(key, ignoreCase = true) }, 2, rnd)
            if (distractors.size < 2) return@mapNotNull null
            Exercise(
                id = "pc${key.hashCode()}",
                type = ExerciseType.PICTURE_CHOICE,
                promptAr = "الكلمة اللي تناسب الصورة دي إيه؟",
                promptEn = emoji,
                options = (listOf(key) + distractors).shuffled(rnd),
                answer = key,
                picture = emoji,
                explanationAr = if (v.ar.isNotBlank()) "$key = ${v.ar}" else "",
                exampleEn = v.exampleEn,
                exampleAr = v.exampleAr
            )
        }
    }

    private fun reading(
        lesson: DayLesson,
        readings: Map<Int, ReadingPassage>,
        rnd: Random
    ): List<Exercise> {
        val passage = readings[lesson.day] ?: return emptyList()
        if (passage.text.isBlank()) return emptyList()
        return passage.questions.mapIndexedNotNull { i, q ->
            if (q.qEn.isBlank() || q.options.size < 2) return@mapIndexedNotNull null
            if (!q.options.contains(q.answer)) return@mapIndexedNotNull null
            Exercise(
                id = "rd$i",
                type = ExerciseType.READING,
                promptAr = "اقرا الفقرة وجاوب",
                promptEn = q.qEn,
                passage = passage.text,
                options = q.options.shuffled(rnd),
                answer = q.answer,
                explanationAr = "الفقرة بتقول: ${passage.text}"
            )
        }
    }

    private fun dialogueReply(lesson: DayLesson, others: List<DayLesson>, rnd: Random): List<Exercise> {
        val bank = others.flatMap { d -> d.dialogue.map { it.en } }.filter { it.isNotBlank() }.distinct()
        val out = mutableListOf<Exercise>()
        val lines = lesson.dialogue
        for (i in 0 until lines.size - 1) {
            val cue = lines[i]
            val reply = lines[i + 1]
            if (cue.en.isBlank() || reply.en.isBlank()) continue
            if (cue.speaker == reply.speaker) continue
            val distractors = pickN(bank.filter { Grader.normalize(it) != Grader.normalize(reply.en) }, 2, rnd)
            if (distractors.size < 2) continue
            out += Exercise(
                id = "dr$i",
                type = ExerciseType.DIALOGUE_REPLY,
                promptAr = "اختار الرد المناسب",
                promptEn = cue.en,
                audioEn = cue.en,
                options = (listOf(reply.en) + distractors).shuffled(rnd),
                answer = reply.en,
                explanationAr = reply.ar,
                exampleEn = reply.en,
                exampleAr = reply.ar
            )
            if (out.size >= 3) break
        }
        return out
    }

    // ---- helpers ----

    private val LATIN_SPAN = Regex("[A-Za-z][A-Za-z ']*[A-Za-z]")

    private fun pickN(from: List<String>, n: Int, rnd: Random): List<String> =
        if (from.isEmpty()) emptyList() else from.shuffled(rnd).distinct().take(n)

    /** Shuffles tokens and guarantees the result is not already the correct order. */
    private fun shuffledNotSame(tokens: List<String>, rnd: Random): List<String> {
        if (tokens.size < 2) return tokens
        repeat(8) {
            val s = tokens.shuffled(rnd)
            if (s != tokens) return s
        }
        return tokens.reversed()
    }
}

/**
 * The picture key: concrete words mapped to one emoji each, supplied by the content side.
 * Words that are not in it never get a picture exercise, and no emoji is chosen by guesswork.
 */
object PictureKey {
    private val gson = com.google.gson.Gson()
    private val type = object : com.google.gson.reflect.TypeToken<Map<String, String>>() {}.type

    fun parse(json: String): Map<String, String> = try {
        val map: Map<String, String>? = gson.fromJson(json, type)
        map.orEmpty().filterValues { it.isNotBlank() }
    } catch (e: Exception) {
        emptyMap()
    }
}

/** One short graded reading passage with its comprehension questions. */
data class ReadingPassage(val text: String, val questions: List<ReadingQuestion>)

data class ReadingQuestion(val qEn: String, val options: List<String>, val answer: String)

/**
 * Reading passages, supplied by the content side and keyed by lesson number. Merged by that
 * number, so new lessons appear without any code change and nothing assumes a fixed range.
 */
object ReadingPack {
    private val gson = com.google.gson.Gson()
    private val type = object : com.google.gson.reflect.TypeToken<Map<String, RawPassage>>() {}.type

    private data class RawQuestion(val q_en: String? = null, val options: List<String>? = null, val answer: String? = null)
    private data class RawPassage(val text: String? = null, val questions: List<RawQuestion>? = null)

    fun parse(json: String): Map<Int, ReadingPassage> {
        val parsed: Map<String, RawPassage>? = try {
            gson.fromJson(json, type)
        } catch (e: Exception) {
            null
        }
        val raw = parsed ?: return emptyMap()

        val out = mutableMapOf<Int, ReadingPassage>()
        for ((key, value) in raw) {
            val day = key.trim().toIntOrNull() ?: continue
            val text = value?.text?.trim().orEmpty()
            if (text.isEmpty()) continue
            val questions = value?.questions.orEmpty().mapNotNull { q ->
                val question = q.q_en?.trim().orEmpty()
                val options = q.options.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
                val answer = q.answer?.trim().orEmpty()
                if (question.isEmpty() || options.size < 2 || !options.contains(answer)) null
                else ReadingQuestion(question, options, answer)
            }
            if (questions.isNotEmpty()) out[day] = ReadingPassage(text, questions)
        }
        return out
    }
}
