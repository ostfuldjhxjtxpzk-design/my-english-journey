package com.mahmoud.englishjourney.data

import android.content.Context
import com.google.gson.Gson

/**
 * The vocabulary bank: the app's whole word list, arriving from the content side in batches of
 * 200, most frequent first. It is the vocabulary source for the whole path and for the
 * vocabulary section, not a side list.
 */
data class VocabEntry(
    val en: String,
    val ar: String,
    val pos: String,
    val category: String,
    val level: Int,
    val exampleEn: String,
    val exampleAr: String
)

data class BankBatch(val batch: Int, val words: List<VocabEntry>)

object VocabBank {
    private val gson = Gson()

    private data class Raw(
        val batch: Int? = null,
        val words: List<RawWord>? = null
    )

    private data class RawWord(
        val en: String? = null,
        val ar: String? = null,
        val pos: String? = null,
        val category: String? = null,
        val level: Int? = null,
        val example_en: String? = null,
        val example_ar: String? = null
    )

    /** One batch file. Unknown or blank words are dropped; nothing is invented to fill a gap. */
    fun parseBatch(json: String): BankBatch {
        val raw: Raw? = try {
            gson.fromJson(json, Raw::class.java)
        } catch (e: Exception) {
            null
        }
        val words = raw?.words.orEmpty().mapNotNull { w ->
            val en = w.en?.trim().orEmpty()
            val ar = w.ar?.trim().orEmpty()
            if (en.isEmpty() || ar.isEmpty()) null
            else VocabEntry(
                en = en,
                ar = ar,
                pos = w.pos?.trim().orEmpty(),
                category = w.category?.trim().orEmpty(),
                level = w.level ?: 1,
                exampleEn = w.example_en?.trim().orEmpty(),
                exampleAr = w.example_ar?.trim().orEmpty()
            )
        }
        return BankBatch(raw?.batch ?: 0, words)
    }

    /**
     * Merges batches into one bank. Order is by batch number then by position inside the batch,
     * which keeps the frequency order the content side sends. Duplicate words keep the first
     * entry, so a re-sent batch cannot double a word.
     */
    fun merge(batches: List<BankBatch>): List<VocabEntry> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<VocabEntry>()
        for (batch in batches.sortedBy { it.batch }) {
            for (w in batch.words) {
                val key = w.en.lowercase().trim()
                if (seen.add(key)) out += w
            }
        }
        return out
    }
}

/**
 * Turns the bank into lessons after the authored ones. Each lesson is ten consecutive words,
 * kept coherent by staying inside one category where the bank order allows it. Every exercise
 * for a generated lesson comes from the word's own entry (its meaning and its example
 * sentence), so no English is invented. A generated lesson carries no grammar point and no
 * dialogue, and its title says what it is instead of pretending to teach grammar.
 */
object BankLessons {

    const val WORDS_PER_LESSON = 10

    fun generate(entries: List<VocabEntry>, firstDay: Int): List<DayLesson> {
        if (entries.isEmpty()) return emptyList()
        // The bank arrives most-frequent-first and already grouped by the content side, so ten
        // consecutive words make a coherent lesson without me re-sorting his content.
        return entries.chunked(WORDS_PER_LESSON).mapIndexed { i, chunk ->
            lessonFor(firstDay + i, chunk, chunk.first().category)
        }
    }

    private fun lessonFor(day: Int, words: List<VocabEntry>, category: String): DayLesson {
        val stage = PathBuilder.stageForDay(day).index
        val label = if (category.isBlank()) "كلمات جديدة" else "كلمات جديدة · $category"
        return DayLesson(
            day = day,
            stage = stage,
            titleAr = label,
            goalsAr = listOf(
                "تتعلم ${words.size} كلمة جديدة وتستخدمها في جمل",
                "مراجعة الكلمات دي أكتر من مرة عشان تثبت"
            ),
            vocab = words.map { VocabItem(it.en, it.ar, it.exampleEn, it.exampleAr) },
            grammar = null,
            dialogue = emptyList(),
            tasksAr = listOf("استخدم كل كلمة في جملة من عندك"),
            quiz = emptyList(),
            source = LessonSource.VOCABULARY
        )
    }
}

/** Reads every bank batch shipped in assets/vocab and merges them. New batches need no code. */
class VocabBankRepository(private val context: Context) {

    @Volatile
    private var cached: List<VocabEntry>? = null

    fun all(): List<VocabEntry> {
        cached?.let { return it }
        val files: List<String> = try {
            val names: Array<String> = context.assets.list("vocab") ?: emptyArray<String>()
            names.filter { it.endsWith(".json") }.sorted()
        } catch (e: Exception) {
            emptyList<String>()
        }
        val batches = files.mapNotNull { name ->
            try {
                context.assets.open("vocab/$name").bufferedReader().use { VocabBank.parseBatch(it.readText()) }
            } catch (e: Exception) {
                null
            }
        }
        val merged = VocabBank.merge(batches)
        cached = merged
        return merged
    }

    fun size(): Int = all().size

    /** Search over English and Arabic, for the vocabulary section. */
    fun search(query: String, limit: Int = 200): List<VocabEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all().take(limit)
        return all().filter { it.en.lowercase().contains(q) || it.ar.contains(query.trim()) }.take(limit)
    }

    fun byCategory(): Map<String, List<VocabEntry>> =
        all().groupBy { if (it.category.isBlank()) "غير مصنّف" else it.category }
}
