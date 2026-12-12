package com.example.de_czlearn.data

import android.content.Context
import androidx.core.content.edit
import com.example.de_czlearn.course.ExerciseProgress
import com.example.de_czlearn.course.TextbookTestResult
import com.example.de_czlearn.domain.AnswerGrade
import com.example.de_czlearn.domain.ExerciseType
import com.example.de_czlearn.domain.LearningEngine
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.DailyStat
import com.example.de_czlearn.model.GrammarTopicStat
import com.example.de_czlearn.model.ThemeMode
import com.example.de_czlearn.model.WordProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class LearningRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbHelper = VocabDatabaseHelper(appContext)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dbDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + dbDispatcher)

    @Volatile
    private var mutatedBeforeInit = false
    @Volatile
    private var resetGeneration = 0

    private val _wordProgress = MutableStateFlow<Map<String, WordProgress>>(emptyMap())
    val wordProgress: StateFlow<Map<String, WordProgress>> = _wordProgress.asStateFlow()

    private val _dailyStats = MutableStateFlow<List<DailyStat>>(emptyList())
    val dailyStats: StateFlow<List<DailyStat>> = _dailyStats.asStateFlow()

    private val _grammarStats = MutableStateFlow<Map<String, GrammarTopicStat>>(emptyMap())
    val grammarStats: StateFlow<Map<String, GrammarTopicStat>> = _grammarStats.asStateFlow()

    private val _exerciseProgress = MutableStateFlow<Map<String, ExerciseProgress>>(emptyMap())
    val exerciseProgress: StateFlow<Map<String, ExerciseProgress>> = _exerciseProgress.asStateFlow()

    private val _testResults = MutableStateFlow<List<TextbookTestResult>>(emptyList())
    val testResults: StateFlow<List<TextbookTestResult>> = _testResults.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            val loadedSettings = loadSettings()
            val loadedWords = dbHelper.loadAllWordProgress()
            val loadedDaily = dbHelper.loadAllDailyStats()
            val loadedGrammar = dbHelper.loadAllGrammarStats()
            val loadedExercises = dbHelper.loadAllExerciseProgress()
            val loadedTests = dbHelper.loadAllTestResults()

            if (!mutatedBeforeInit) {
                _settings.value = loadedSettings
                _wordProgress.value = loadedWords
                _dailyStats.value = loadedDaily
                _grammarStats.value = loadedGrammar
                _exerciseProgress.value = loadedExercises
                _testResults.value = loadedTests
            } else {
                val gen = resetGeneration
                if (gen == 0) {
                    _wordProgress.update { current -> loadedWords + current }
                    _grammarStats.update { current -> loadedGrammar + current }
                    _exerciseProgress.update { current -> loadedExercises + current }
                    _dailyStats.update { current ->
                        val merged = LinkedHashMap<Long, DailyStat>()
                        loadedDaily.forEach { merged[it.epochDay] = it }
                        current.forEach { merged[it.epochDay] = it }
                        merged.values.sortedBy { it.epochDay }
                    }
                    _testResults.update { current ->
                        (current + loadedTests).distinctBy { it.id to it.completedAt }
                    }
                }
            }
        }
    }

    private fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        val examEpoch = if (prefs.contains(KEY_EXAM_EPOCH_DAY)) prefs.getLong(KEY_EXAM_EPOCH_DAY, -1L).takeIf { it >= 0L } else null
        return AppSettings(
            themeMode = theme,
            requireArticlesInTyping = prefs.getBoolean(KEY_REQUIRE_ARTICLES, true),
            strictDiacritics = prefs.getBoolean(KEY_STRICT_DIACRITICS, false),
            autoPlayTts = prefs.getBoolean(KEY_AUTO_TTS, false),
            soundEffectsEnabled = prefs.getBoolean(KEY_SOUND_EFFECTS, true),
            dailyGoal = prefs.getInt(KEY_DAILY_GOAL, 20),
            examDateEpochDay = examEpoch
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        mutatedBeforeInit = true
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit {
            putString(KEY_THEME_MODE, updated.themeMode.name)
            putBoolean(KEY_REQUIRE_ARTICLES, updated.requireArticlesInTyping)
            putBoolean(KEY_STRICT_DIACRITICS, updated.strictDiacritics)
            putBoolean(KEY_AUTO_TTS, updated.autoPlayTts)
            putBoolean(KEY_SOUND_EFFECTS, updated.soundEffectsEnabled)
            putInt(KEY_DAILY_GOAL, updated.dailyGoal)
            if (updated.examDateEpochDay != null) {
                putLong(KEY_EXAM_EPOCH_DAY, updated.examDateEpochDay)
            } else {
                remove(KEY_EXAM_EPOCH_DAY)
            }
        }
    }

    fun recordVocabAnswer(
        wordId: String,
        grade: AnswerGrade,
        exerciseType: ExerciseType
    ) {
        mutatedBeforeInit = true
        val gen = resetGeneration
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val existing = _wordProgress.value[wordId] ?: WordProgress(wordId = wordId)
        val wasUnseen = existing.stage == 0 && existing.totalReviews == 0

        val updatedProgress = LearningEngine.recordReview(
            current = existing,
            grade = grade,
            exerciseType = exerciseType,
            examDateEpochDay = _settings.value.examDateEpochDay,
            nowMs = nowMs
        )

        val newMap = _wordProgress.value.toMutableMap()
        newMap[wordId] = updatedProgress
        _wordProgress.value = newMap

        val isRealReview = exerciseType != ExerciseType.INTRO_CARD
        val currentStats = _dailyStats.value.toMutableList()
        val todayIdx = currentStats.indexOfFirst { it.epochDay == today }
        val existingDay = if (todayIdx >= 0) currentStats[todayIdx] else DailyStat(today, 0, 0, 0)
        val updatedDay = if (isRealReview) {
            existingDay.copy(
                reviewedCount = existingDay.reviewedCount + 1,
                correctCount = existingDay.correctCount + if (grade.isPositive) 1 else 0,
                newLearnedCount = existingDay.newLearnedCount + if (wasUnseen) 1 else 0
            )
        } else {
            existingDay.copy(
                newLearnedCount = existingDay.newLearnedCount + if (wasUnseen) 1 else 0
            )
        }
        if (todayIdx >= 0) currentStats[todayIdx] = updatedDay else currentStats += updatedDay
        _dailyStats.value = currentStats.sortedBy { it.epochDay }

        scope.launch {
            if (gen != resetGeneration) return@launch
            dbHelper.upsertWordProgress(updatedProgress)
            dbHelper.upsertDailyStat(updatedDay)
        }
    }

    fun recordGrammarAnswer(topicId: String, isCorrect: Boolean) {
        mutatedBeforeInit = true
        val gen = resetGeneration
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val existing = _grammarStats.value[topicId] ?: GrammarTopicStat(topicId)
        val updated = existing.copy(
            attempts = existing.attempts + 1,
            correct = existing.correct + if (isCorrect) 1 else 0,
            lastPracticedAt = nowMs
        )
        val map = _grammarStats.value.toMutableMap()
        map[topicId] = updated
        _grammarStats.value = map

        val currentStats = _dailyStats.value.toMutableList()
        val todayIdx = currentStats.indexOfFirst { it.epochDay == today }
        val existingDay = if (todayIdx >= 0) currentStats[todayIdx] else DailyStat(today, 0, 0, 0)
        val updatedDay = existingDay.copy(
            reviewedCount = existingDay.reviewedCount + 1,
            correctCount = existingDay.correctCount + if (isCorrect) 1 else 0
        )
        if (todayIdx >= 0) currentStats[todayIdx] = updatedDay else currentStats += updatedDay
        _dailyStats.value = currentStats.sortedBy { it.epochDay }

        scope.launch {
            if (gen != resetGeneration) return@launch
            dbHelper.upsertGrammarStat(updated)
            dbHelper.upsertDailyStat(updatedDay)
        }
    }

    fun recordExerciseCompletion(
        exerciseId: String,
        score: Int,
        maxScore: Int,
        completed: Boolean
    ) {
        mutatedBeforeInit = true
        val gen = resetGeneration
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val existing = _exerciseProgress.value[exerciseId]
        val updated = ExerciseProgress(
            exerciseId = exerciseId,
            completed = (existing?.completed == true) || completed,
            bestScore = maxOf(existing?.bestScore ?: 0, score),
            maxScore = maxOf(existing?.maxScore ?: 0, maxScore),
            attempts = (existing?.attempts ?: 0) + 1,
            lastPracticedAt = nowMs
        )
        val newMap = _exerciseProgress.value.toMutableMap()
        newMap[exerciseId] = updated
        _exerciseProgress.value = newMap

        if (maxScore > 0) {
            val currentStats = _dailyStats.value.toMutableList()
            val todayIdx = currentStats.indexOfFirst { it.epochDay == today }
            val existingDay = if (todayIdx >= 0) currentStats[todayIdx] else DailyStat(today, 0, 0, 0)
            val updatedDay = existingDay.copy(
                reviewedCount = existingDay.reviewedCount + maxScore,
                correctCount = existingDay.correctCount + score
            )
            if (todayIdx >= 0) currentStats[todayIdx] = updatedDay else currentStats += updatedDay
            _dailyStats.value = currentStats.sortedBy { it.epochDay }
            scope.launch {
                if (gen != resetGeneration) return@launch
                dbHelper.upsertExerciseProgress(updated)
                dbHelper.upsertDailyStat(updatedDay)
            }
        } else {
            scope.launch {
                if (gen != resetGeneration) return@launch
                dbHelper.upsertExerciseProgress(updated)
            }
        }
    }

    fun recordTextbookTestResult(result: TextbookTestResult) {
        mutatedBeforeInit = true
        val gen = resetGeneration
        val today = LocalDate.now().toEpochDay()
        val currentStats = _dailyStats.value.toMutableList()
        val todayIdx = currentStats.indexOfFirst { it.epochDay == today }
        val existingDay = if (todayIdx >= 0) currentStats[todayIdx] else DailyStat(today, 0, 0, 0)
        val updatedDay = existingDay.copy(
            reviewedCount = existingDay.reviewedCount + result.maxScore,
            correctCount = existingDay.correctCount + result.score
        )
        if (todayIdx >= 0) currentStats[todayIdx] = updatedDay else currentStats += updatedDay
        _dailyStats.value = currentStats.sortedBy { it.epochDay }

        scope.launch {
            if (gen != resetGeneration) return@launch
            val rowId = dbHelper.insertTestResult(result)
            if (gen != resetGeneration) return@launch
            val saved = result.copy(id = rowId)
            _testResults.update { listOf(saved) + it }
            dbHelper.upsertDailyStat(updatedDay)
        }
    }

    fun resetAllProgress() {
        mutatedBeforeInit = true
        resetGeneration++
        _wordProgress.value = emptyMap()
        _dailyStats.value = emptyList()
        _grammarStats.value = emptyMap()
        _exerciseProgress.value = emptyMap()
        _testResults.value = emptyList()
        scope.launch {
            dbHelper.clearAllProgress()
        }
    }

    fun close() {
        scope.cancel()
        dbHelper.close()
    }

    companion object {
        private const val PREFS_NAME = "de_cz_learn_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_REQUIRE_ARTICLES = "require_articles_in_typing"
        private const val KEY_STRICT_DIACRITICS = "strict_diacritics"
        private const val KEY_AUTO_TTS = "auto_play_tts"
        private const val KEY_SOUND_EFFECTS = "sound_effects_enabled"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_EXAM_EPOCH_DAY = "exam_epoch_day"
    }
}
