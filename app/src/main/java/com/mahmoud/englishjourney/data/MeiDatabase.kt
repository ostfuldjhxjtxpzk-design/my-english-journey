package com.mahmoud.englishjourney.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local-only storage. Nothing here ever leaves the phone.
 * Hand-written SQLite instead of Room: no annotation processing step in the build,
 * which matters because this project is compiled in CI and cannot be built locally.
 */
class MeiDatabase(context: Context) :
    SQLiteOpenHelper(context, "mei.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE profile (
              id INTEGER PRIMARY KEY CHECK (id = 1),
              name TEXT NOT NULL DEFAULT '',
              created_at INTEGER NOT NULL,
              daily_minutes INTEGER NOT NULL DEFAULT 15,
              translation_level INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE day_progress (
              day INTEGER PRIMARY KEY,
              status TEXT NOT NULL DEFAULT 'locked',
              completed_at INTEGER,
              quiz_correct INTEGER NOT NULL DEFAULT 0,
              quiz_total INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE vocab_card (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              en TEXT NOT NULL UNIQUE,
              ar TEXT NOT NULL DEFAULT '',
              example_en TEXT NOT NULL DEFAULT '',
              example_ar TEXT NOT NULL DEFAULT '',
              day INTEGER NOT NULL,
              ease REAL NOT NULL DEFAULT 2.5,
              interval_days INTEGER NOT NULL DEFAULT 0,
              reps INTEGER NOT NULL DEFAULT 0,
              lapses INTEGER NOT NULL DEFAULT 0,
              due_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE error_log (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              kind TEXT NOT NULL,
              learner_text TEXT NOT NULL,
              corrected TEXT NOT NULL DEFAULT '',
              explanation_ar TEXT NOT NULL DEFAULT '',
              created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE chat_message (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              role TEXT NOT NULL,
              text TEXT NOT NULL,
              created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE speaking_attempt (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              day INTEGER NOT NULL,
              target_text TEXT NOT NULL,
              recognized_text TEXT NOT NULL DEFAULT '',
              match_ratio REAL NOT NULL DEFAULT 0,
              created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE study_day (
              date_key TEXT PRIMARY KEY,
              minutes INTEGER NOT NULL DEFAULT 0,
              lessons_done INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE achievement (
              code TEXT PRIMARY KEY,
              unlocked_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("INSERT INTO profile (id, name, created_at) VALUES (1, '', ${System.currentTimeMillis()})")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 only. Future versions add migrations here; data is never dropped silently.
    }

    fun upsert(day: Int, status: String, quizCorrect: Int, quizTotal: Int) {
        val cv = ContentValues().apply {
            put("day", day)
            put("status", status)
            put("quiz_correct", quizCorrect)
            put("quiz_total", quizTotal)
            if (status == "done") put("completed_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("day_progress", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }
}
