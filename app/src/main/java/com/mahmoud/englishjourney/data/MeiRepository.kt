package com.mahmoud.englishjourney.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class LearnerProfile(
    val name: String,
    val createdAt: Long,
    val dailyMinutes: Int,
    val translationLevel: Int
)

data class VocabCard(
    val id: Long,
    val en: String,
    val ar: String,
    val exampleEn: String,
    val exampleAr: String,
    val day: Int,
    val ease: Double,
    val intervalDays: Int,
    val reps: Int,
    val lapses: Int,
    val dueAt: Long
)

data class ErrorEntry(
    val id: Long,
    val kind: String,
    val learnerText: String,
    val corrected: String,
    val explanationAr: String,
    val createdAt: Long
)

data class ChatEntry(val id: Long, val role: String, val text: String, val createdAt: Long)

data class ProgressStats(
    val daysCompleted: Int,
    val wordsTracked: Int,
    val wordsStrong: Int,
    val chatsCount: Int,
    val errorsLogged: Int,
    val speakingAttempts: Int,
    val streakDays: Int,
    val quizCorrect: Int,
    val quizTotal: Int
)

/** All reads/writes of learner data. Every call runs off the main thread. */
class MeiRepository(private val db: MeiDatabase) {

    private fun todayKey(): String = LocalDate.now().toString()

    suspend fun profile(): LearnerProfile = withContext(Dispatchers.IO) {
        db.readableDatabase.rawQuery(
            "SELECT name, created_at, daily_minutes, translation_level FROM profile WHERE id = 1", null
        ).use { c ->
            if (c.moveToFirst()) LearnerProfile(
                name = c.getString(0).orEmpty(),
                createdAt = c.getLong(1),
                dailyMinutes = c.getInt(2),
                translationLevel = c.getInt(3)
            ) else LearnerProfile("", System.currentTimeMillis(), 15, 1)
        }
    }

    suspend fun setName(name: String) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply { put("name", name) }
        db.writableDatabase.update("profile", cv, "id = 1", null)
        Unit
    }

    suspend fun completedDays(): Set<Int> = withContext(Dispatchers.IO) {
        val out = mutableSetOf<Int>()
        db.readableDatabase.rawQuery("SELECT day FROM day_progress WHERE status = 'done'", null).use { c ->
            while (c.moveToNext()) out.add(c.getInt(0))
        }
        out
    }

    suspend fun markDayDone(day: Int, quizCorrect: Int, quizTotal: Int) = withContext(Dispatchers.IO) {
        db.upsert(day, "done", quizCorrect, quizTotal)
        val cv = ContentValues().apply {
            put("date_key", todayKey())
            put("minutes", 15)
            put("lessons_done", 1)
        }
        db.writableDatabase.insertWithOnConflict("study_day", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        Unit
    }

    /** Vocabulary from a lesson is added once per word; repeats keep their review state. */
    suspend fun addVocab(lesson: DayLesson) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val d = db.writableDatabase
        d.beginTransaction()
        try {
            lesson.vocab.forEach { v ->
                val cv = ContentValues().apply {
                    put("en", v.en)
                    put("ar", v.ar)
                    put("example_en", v.exampleEn)
                    put("example_ar", v.exampleAr)
                    put("day", lesson.day)
                    put("due_at", now)
                }
                d.insertWithOnConflict("vocab_card", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
        Unit
    }

    suspend fun dueCards(limit: Int = 20): List<VocabCard> = withContext(Dispatchers.IO) {
        val out = mutableListOf<VocabCard>()
        db.readableDatabase.rawQuery(
            "SELECT id, en, ar, example_en, example_ar, day, ease, interval_days, reps, lapses, due_at " +
                "FROM vocab_card WHERE due_at <= ? ORDER BY due_at ASC LIMIT ?",
            arrayOf(System.currentTimeMillis().toString(), limit.toString())
        ).use { c ->
            while (c.moveToNext()) out.add(
                VocabCard(
                    id = c.getLong(0), en = c.getString(1), ar = c.getString(2),
                    exampleEn = c.getString(3), exampleAr = c.getString(4), day = c.getInt(5),
                    ease = c.getDouble(6), intervalDays = c.getInt(7), reps = c.getInt(8),
                    lapses = c.getInt(9), dueAt = c.getLong(10)
                )
            )
        }
        out
    }

    suspend fun reviewCard(card: VocabCard, correct: Boolean) = withContext(Dispatchers.IO) {
        val (state, dueAt) = Srs.review(
            Srs.State(card.ease, card.intervalDays, card.reps, card.lapses), correct, System.currentTimeMillis()
        )
        val cv = ContentValues().apply {
            put("ease", state.ease)
            put("interval_days", state.intervalDays)
            put("reps", state.reps)
            put("lapses", state.lapses)
            put("due_at", dueAt)
        }
        db.writableDatabase.update("vocab_card", cv, "id = ?", arrayOf(card.id.toString()))
        Unit
    }

    suspend fun logError(kind: String, learnerText: String, corrected: String, explanationAr: String) =
        withContext(Dispatchers.IO) {
            val cv = ContentValues().apply {
                put("kind", kind)
                put("learner_text", learnerText)
                put("corrected", corrected)
                put("explanation_ar", explanationAr)
                put("created_at", System.currentTimeMillis())
            }
            db.writableDatabase.insert("error_log", null, cv)
            Unit
        }

    suspend fun recentErrors(limit: Int = 20): List<ErrorEntry> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ErrorEntry>()
        db.readableDatabase.rawQuery(
            "SELECT id, kind, learner_text, corrected, explanation_ar, created_at FROM error_log " +
                "ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) out.add(
                ErrorEntry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getLong(5))
            )
        }
        out
    }

    suspend fun saveChat(role: String, text: String) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply {
            put("role", role)
            put("text", text)
            put("created_at", System.currentTimeMillis())
        }
        db.writableDatabase.insert("chat_message", null, cv)
        Unit
    }

    suspend fun chatHistory(limit: Int = 40): List<ChatEntry> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ChatEntry>()
        db.readableDatabase.rawQuery(
            "SELECT id, role, text, created_at FROM chat_message ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) out.add(ChatEntry(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)))
        }
        out.reverse()
        out
    }

    suspend fun clearChat() = withContext(Dispatchers.IO) {
        db.writableDatabase.delete("chat_message", null, null)
        Unit
    }

    /** Lessons where every question was answered right: real evidence for the badge. */
    suspend fun perfectLessons(): Int = withContext(Dispatchers.IO) {
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM day_progress WHERE status = 'done' AND quiz_total > 0 AND quiz_correct = quiz_total",
            null
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    suspend fun stats(): ProgressStats = withContext(Dispatchers.IO) {
        val d = db.readableDatabase
        fun one(sql: String): Int = d.rawQuery(sql, null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

        ProgressStats(
            daysCompleted = one("SELECT COUNT(*) FROM day_progress WHERE status = 'done'"),
            wordsTracked = one("SELECT COUNT(*) FROM vocab_card"),
            wordsStrong = one("SELECT COUNT(*) FROM vocab_card WHERE reps >= 3"),
            chatsCount = one("SELECT COUNT(*) FROM chat_message WHERE role = 'user'"),
            errorsLogged = one("SELECT COUNT(*) FROM error_log"),
            speakingAttempts = one("SELECT COUNT(*) FROM speaking_attempt"),
            quizCorrect = one("SELECT COALESCE(SUM(quiz_correct), 0) FROM day_progress"),
            quizTotal = one("SELECT COALESCE(SUM(quiz_total), 0) FROM day_progress"),
            streakDays = streak(d)
        )
    }

    private fun streak(d: SQLiteDatabase): Int {
        val keys = mutableListOf<String>()
        d.rawQuery("SELECT date_key FROM study_day ORDER BY date_key DESC LIMIT 400", null).use { c ->
            while (c.moveToNext()) keys.add(c.getString(0))
        }
        if (keys.isEmpty()) return 0
        val set = keys.toHashSet()
        var cursor = LocalDate.now()
        if (!set.contains(cursor.toString())) {
            cursor = cursor.minusDays(1)
            if (!set.contains(cursor.toString())) return 0
        }
        var n = 0
        while (set.contains(cursor.toString())) {
            n++
            cursor = cursor.minusDays(1)
        }
        return n
    }
}
