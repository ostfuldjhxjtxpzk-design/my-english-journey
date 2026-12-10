package com.mahmoud.englishjourney.data

import android.content.Context
import java.io.IOException

/**
 * Reads lesson packs from APK assets. There is no fixed number of lessons: every JSON file in
 * assets/curriculum is a pack, its number is taken from the file name, and packs are merged and
 * ordered by that number. Adding lessons is dropping in a file, not a code change.
 *
 * A lesson that is missing or malformed degrades to null instead of crashing the app.
 */
class CurriculumRepository(private val context: Context) {

    companion object {
        private const val DIR = "curriculum"
    }

    private val cache = mutableMapOf<Int, DayLesson?>()
    private var index: Map<Int, String>? = null

    /** Lesson number to asset file name, merged across every pack found. */
    private fun index(): Map<Int, String> {
        index?.let { return it }
        val names = try {
            context.assets.list(DIR).orEmpty()
        } catch (e: IOException) {
            emptyArray()
        }
        val merged = LinkedHashMap<Int, String>()
        for (name in names.sorted()) {
            if (!name.endsWith(".json", ignoreCase = true)) continue
            val number = Regex("""(\d+)""").find(name)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            if (number < 1) continue
            merged.putIfAbsent(number, name)
        }
        index = merged
        return merged
    }

    /** Every bundled lesson number, ascending. Grows as packs are added. */
    fun availableDays(): List<Int> = index().keys.sorted()

    /** How many lessons this build carries right now. Not a limit on the curriculum. */
    fun bundledCount(): Int = availableDays().size

    fun hasDay(day: Int): Boolean = index().containsKey(day)

    fun lesson(day: Int): DayLesson? {
        if (cache.containsKey(day)) return cache[day]
        val fileName = index()[day]
        if (fileName == null) {
            cache[day] = null
            return null
        }
        val json = try {
            context.assets.open("$DIR/$fileName").bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            cache[day] = null
            return null
        }
        val parsed = CurriculumParser.parse(json, day)
        cache[day] = parsed
        return parsed
    }

    /**
     * The lesson the learner should do next: the first bundled lesson they have not finished.
     * When every bundled lesson is finished this returns one past the end, which the UI reads as
     * "more lessons are coming", never as "the course is over".
     */
    fun nextDay(completedDays: Set<Int>): Int =
        LessonPlan.nextLesson(availableDays(), completedDays)

    fun allBundledDone(completedDays: Set<Int>): Boolean =
        LessonPlan.allBundledDone(availableDays(), completedDays)
}
