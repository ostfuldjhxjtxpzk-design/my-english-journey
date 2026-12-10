package com.mahmoud.englishjourney.data

import android.content.Context

/**
 * One place that answers "what does this build contain": the authored packs, the word-bank
 * lessons generated after them, the reading passages and the picture key. Every screen reads
 * from here so nothing in the UI needs to know whether a lesson was authored or generated.
 */
class Catalog(context: Context) {

    private val appContext = context.applicationContext
    val curriculum = CurriculumRepository(appContext)
    val bank = VocabBankRepository(appContext)

    private var lessonsCache: List<DayLesson>? = null
    private var readingsCache: Map<Int, ReadingPassage>? = null
    private var pictureCache: Map<String, String>? = null

    fun lessons(): List<DayLesson> {
        lessonsCache?.let { return it }
        val authored = curriculum.availableDays().mapNotNull { curriculum.lesson(it) }.sortedBy { it.day }
        val words = bank.all()
        val firstDay = (authored.maxOfOrNull { it.day } ?: 0) + 1
        val generated = if (words.isEmpty()) emptyList() else BankLessons.generate(words, firstDay)
        val all = authored + generated
        lessonsCache = all
        return all
    }

    fun lesson(day: Int): DayLesson? = lessons().firstOrNull { it.day == day }

    fun stages(completedDays: Set<Int>): List<PathStage> = PathBuilder.build(lessons(), completedDays)

    fun nextNode(completedDays: Set<Int>): PathNode? = PathBuilder.nextNode(stages(completedDays))

    /** The lesson's exercises, built from its own content plus the content-side files. */
    fun exercises(lesson: DayLesson): List<Exercise> =
        ExerciseFactory.build(lesson, lessons(), pictureKey(), readings())

    /**
     * Reading passages, merged from every asset named reading_passages*.json so new batches are a
     * data drop and never a code change. Later files fill gaps only; they cannot overwrite a passage.
     */
    fun readings(): Map<Int, ReadingPassage> {
        readingsCache?.let { return it }
        val merged = LinkedHashMap<Int, ReadingPassage>()
        val names = try {
            appContext.assets.list("").orEmpty()
                .filter { it.startsWith("reading_passages") && it.endsWith(".json", ignoreCase = true) }
                .sorted()
        } catch (e: Exception) {
            listOf("reading_passages.json")
        }
        for (name in names) {
            val parsed = readAsset(name)?.let { ReadingPack.parse(it) } ?: continue
            for ((day, passage) in parsed) merged.putIfAbsent(day, passage)
        }
        readingsCache = merged
        return merged
    }

    fun pictureKey(): Map<String, String> {
        pictureCache?.let { return it }
        val parsed = readAsset("emoji_map.json")?.let { PictureKey.parse(it) } ?: emptyMap()
        pictureCache = parsed
        return parsed
    }

    private fun readAsset(name: String): String? = try {
        appContext.assets.open(name).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        null
    }
}

/**
 * XP and levels. Both are derived from what the learner actually did (lessons finished and
 * answers they got right), never from time passing, so the number on screen is earned.
 */
object Xp {
    const val PER_LESSON = 10
    const val PER_CORRECT_ANSWER = 2
    const val PER_LEVEL = 100

    fun total(lessonsDone: Int, correctAnswers: Int): Int =
        lessonsDone * PER_LESSON + correctAnswers * PER_CORRECT_ANSWER

    fun level(total: Int): Int = if (total <= 0) 1 else total / PER_LEVEL + 1

    /** Progress inside the current level, 0..1. */
    fun levelFraction(total: Int): Float = (total % PER_LEVEL) / PER_LEVEL.toFloat()
}
