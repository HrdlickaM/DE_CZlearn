package com.example.de_czlearn.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import com.example.de_czlearn.course.ExerciseProgress
import com.example.de_czlearn.course.TextbookTestResult
import com.example.de_czlearn.model.DailyStat
import com.example.de_czlearn.model.GrammarTopicStat
import com.example.de_czlearn.model.WordProgress

class VocabDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_WORD_PROGRESS (
                word_id TEXT PRIMARY KEY,
                stage INTEGER NOT NULL,
                stage_correct_streak INTEGER NOT NULL,
                difficulty REAL NOT NULL,
                stability_hours REAL NOT NULL,
                correct_count INTEGER NOT NULL,
                wrong_count INTEGER NOT NULL,
                article_wrong_count INTEGER NOT NULL,
                lapse_count INTEGER NOT NULL,
                current_streak INTEGER NOT NULL,
                last_reviewed_at INTEGER NOT NULL,
                next_review_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_DAILY_STATS (
                epoch_day INTEGER PRIMARY KEY,
                reviewed_count INTEGER NOT NULL,
                correct_count INTEGER NOT NULL,
                new_learned_count INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_GRAMMAR_STATS (
                topic_id TEXT PRIMARY KEY,
                attempts INTEGER NOT NULL,
                correct INTEGER NOT NULL,
                last_practiced_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createV2Tables(db)
    }

    private fun createV2Tables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_EXERCISE_PROGRESS (
                exercise_id TEXT PRIMARY KEY,
                completed INTEGER NOT NULL,
                best_score INTEGER NOT NULL,
                max_score INTEGER NOT NULL,
                attempts INTEGER NOT NULL,
                last_practiced_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TEST_RESULTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                test_id TEXT NOT NULL,
                title TEXT NOT NULL,
                score INTEGER NOT NULL,
                max_score INTEGER NOT NULL,
                grade INTEGER NOT NULL,
                completed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createV2Tables(db)
        }
    }

    fun loadAllWordProgress(): Map<String, WordProgress> {
        val map = LinkedHashMap<String, WordProgress>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_WORD_PROGRESS", null).use { cursor ->
            val cWordId = cursor.getColumnIndexOrThrow("word_id")
            val cStage = cursor.getColumnIndexOrThrow("stage")
            val cStageStreak = cursor.getColumnIndexOrThrow("stage_correct_streak")
            val cDiff = cursor.getColumnIndexOrThrow("difficulty")
            val cStab = cursor.getColumnIndexOrThrow("stability_hours")
            val cCorrect = cursor.getColumnIndexOrThrow("correct_count")
            val cWrong = cursor.getColumnIndexOrThrow("wrong_count")
            val cArticleWrong = cursor.getColumnIndexOrThrow("article_wrong_count")
            val cLapse = cursor.getColumnIndexOrThrow("lapse_count")
            val cStreak = cursor.getColumnIndexOrThrow("current_streak")
            val cLast = cursor.getColumnIndexOrThrow("last_reviewed_at")
            val cNext = cursor.getColumnIndexOrThrow("next_review_at")

            while (cursor.moveToNext()) {
                val p = WordProgress(
                    wordId = cursor.getString(cWordId),
                    stage = cursor.getInt(cStage),
                    stageCorrectStreak = cursor.getInt(cStageStreak),
                    difficulty = cursor.getDouble(cDiff),
                    stabilityHours = cursor.getDouble(cStab),
                    correctCount = cursor.getInt(cCorrect),
                    wrongCount = cursor.getInt(cWrong),
                    articleWrongCount = cursor.getInt(cArticleWrong),
                    lapseCount = cursor.getInt(cLapse),
                    currentStreak = cursor.getInt(cStreak),
                    lastReviewedAt = cursor.getLong(cLast),
                    nextReviewAt = cursor.getLong(cNext)
                )
                map[p.wordId] = p
            }
        }
        return map
    }

    fun upsertWordProgress(p: WordProgress) {
        val cv = ContentValues().apply {
            put("word_id", p.wordId)
            put("stage", p.stage)
            put("stage_correct_streak", p.stageCorrectStreak)
            put("difficulty", p.difficulty)
            put("stability_hours", p.stabilityHours)
            put("correct_count", p.correctCount)
            put("wrong_count", p.wrongCount)
            put("article_wrong_count", p.articleWrongCount)
            put("lapse_count", p.lapseCount)
            put("current_streak", p.currentStreak)
            put("last_reviewed_at", p.lastReviewedAt)
            put("next_review_at", p.nextReviewAt)
        }
        writableDatabase.insertWithOnConflict(TABLE_WORD_PROGRESS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllDailyStats(): List<DailyStat> {
        val list = mutableListOf<DailyStat>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_DAILY_STATS ORDER BY epoch_day ASC",
            null
        ).use { cursor ->
            val cDay = cursor.getColumnIndexOrThrow("epoch_day")
            val cRev = cursor.getColumnIndexOrThrow("reviewed_count")
            val cCor = cursor.getColumnIndexOrThrow("correct_count")
            val cNew = cursor.getColumnIndexOrThrow("new_learned_count")
            while (cursor.moveToNext()) {
                list += DailyStat(
                    epochDay = cursor.getLong(cDay),
                    reviewedCount = cursor.getInt(cRev),
                    correctCount = cursor.getInt(cCor),
                    newLearnedCount = cursor.getInt(cNew)
                )
            }
        }
        return list
    }

    fun upsertDailyStat(stat: DailyStat) {
        val cv = ContentValues().apply {
            put("epoch_day", stat.epochDay)
            put("reviewed_count", stat.reviewedCount)
            put("correct_count", stat.correctCount)
            put("new_learned_count", stat.newLearnedCount)
        }
        writableDatabase.insertWithOnConflict(TABLE_DAILY_STATS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllGrammarStats(): Map<String, GrammarTopicStat> {
        val map = LinkedHashMap<String, GrammarTopicStat>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_GRAMMAR_STATS", null).use { cursor ->
            val cTopic = cursor.getColumnIndexOrThrow("topic_id")
            val cAttempts = cursor.getColumnIndexOrThrow("attempts")
            val cCorrect = cursor.getColumnIndexOrThrow("correct")
            val cLast = cursor.getColumnIndexOrThrow("last_practiced_at")
            while (cursor.moveToNext()) {
                val stat = GrammarTopicStat(
                    topicId = cursor.getString(cTopic),
                    attempts = cursor.getInt(cAttempts),
                    correct = cursor.getInt(cCorrect),
                    lastPracticedAt = cursor.getLong(cLast)
                )
                map[stat.topicId] = stat
            }
        }
        return map
    }

    fun upsertGrammarStat(stat: GrammarTopicStat) {
        val cv = ContentValues().apply {
            put("topic_id", stat.topicId)
            put("attempts", stat.attempts)
            put("correct", stat.correct)
            put("last_practiced_at", stat.lastPracticedAt)
        }
        writableDatabase.insertWithOnConflict(TABLE_GRAMMAR_STATS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllExerciseProgress(): Map<String, ExerciseProgress> {
        val map = LinkedHashMap<String, ExerciseProgress>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_EXERCISE_PROGRESS", null).use { cursor ->
            val cId = cursor.getColumnIndexOrThrow("exercise_id")
            val cComp = cursor.getColumnIndexOrThrow("completed")
            val cBest = cursor.getColumnIndexOrThrow("best_score")
            val cMax = cursor.getColumnIndexOrThrow("max_score")
            val cAtt = cursor.getColumnIndexOrThrow("attempts")
            val cLast = cursor.getColumnIndexOrThrow("last_practiced_at")
            while (cursor.moveToNext()) {
                val p = ExerciseProgress(
                    exerciseId = cursor.getString(cId),
                    completed = cursor.getInt(cComp) != 0,
                    bestScore = cursor.getInt(cBest),
                    maxScore = cursor.getInt(cMax),
                    attempts = cursor.getInt(cAtt),
                    lastPracticedAt = cursor.getLong(cLast)
                )
                map[p.exerciseId] = p
            }
        }
        return map
    }

    fun upsertExerciseProgress(p: ExerciseProgress) {
        val cv = ContentValues().apply {
            put("exercise_id", p.exerciseId)
            put("completed", if (p.completed) 1 else 0)
            put("best_score", p.bestScore)
            put("max_score", p.maxScore)
            put("attempts", p.attempts)
            put("last_practiced_at", p.lastPracticedAt)
        }
        writableDatabase.insertWithOnConflict(TABLE_EXERCISE_PROGRESS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllTestResults(): List<TextbookTestResult> {
        val list = mutableListOf<TextbookTestResult>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_TEST_RESULTS ORDER BY completed_at DESC", null).use { cursor ->
            val cId = cursor.getColumnIndexOrThrow("id")
            val cTestId = cursor.getColumnIndexOrThrow("test_id")
            val cTitle = cursor.getColumnIndexOrThrow("title")
            val cScore = cursor.getColumnIndexOrThrow("score")
            val cMax = cursor.getColumnIndexOrThrow("max_score")
            val cGrade = cursor.getColumnIndexOrThrow("grade")
            val cAt = cursor.getColumnIndexOrThrow("completed_at")
            while (cursor.moveToNext()) {
                list += TextbookTestResult(
                    id = cursor.getLong(cId),
                    testId = cursor.getString(cTestId),
                    title = cursor.getString(cTitle),
                    score = cursor.getInt(cScore),
                    maxScore = cursor.getInt(cMax),
                    grade = cursor.getInt(cGrade),
                    completedAt = cursor.getLong(cAt)
                )
            }
        }
        return list
    }

    fun insertTestResult(res: TextbookTestResult): Long {
        val cv = ContentValues().apply {
            put("test_id", res.testId)
            put("title", res.title)
            put("score", res.score)
            put("max_score", res.maxScore)
            put("grade", res.grade)
            put("completed_at", res.completedAt)
        }
        return writableDatabase.insert(TABLE_TEST_RESULTS, null, cv)
    }

    fun clearAllProgress() {
        writableDatabase.transaction {
            delete(TABLE_WORD_PROGRESS, null, null)
            delete(TABLE_DAILY_STATS, null, null)
            delete(TABLE_GRAMMAR_STATS, null, null)
            delete(TABLE_EXERCISE_PROGRESS, null, null)
            delete(TABLE_TEST_RESULTS, null, null)
        }
    }

    companion object {
        private const val DATABASE_NAME = "de_cz_learn.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_WORD_PROGRESS = "word_progress"
        private const val TABLE_DAILY_STATS = "daily_stats"
        private const val TABLE_GRAMMAR_STATS = "grammar_stats"
        private const val TABLE_EXERCISE_PROGRESS = "exercise_progress"
        private const val TABLE_TEST_RESULTS = "test_results"
    }
}
