package com.example.de_czlearn.ui

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.de_czlearn.audio.AudioPlaybackState
import com.example.de_czlearn.audio.CourseAudioPlayer
import com.example.de_czlearn.audio.GermanTtsManager
import com.example.de_czlearn.audio.SoundFeedbackManager
import com.example.de_czlearn.course.CourseCatalog
import com.example.de_czlearn.course.CourseRepositoryParser
import com.example.de_czlearn.course.ExerciseProgress
import com.example.de_czlearn.course.GradedTestReport
import com.example.de_czlearn.course.TestQuestion
import com.example.de_czlearn.course.TextbookTestEngine
import com.example.de_czlearn.course.TextbookTestPreset
import com.example.de_czlearn.course.TextbookTestResult
import com.example.de_czlearn.course.UserTestAnswer
import com.example.de_czlearn.data.GrammarCatalog
import com.example.de_czlearn.data.LearningRepository
import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.domain.AnswerEvaluator
import com.example.de_czlearn.domain.AnswerGrade
import com.example.de_czlearn.domain.EvaluationResult
import com.example.de_czlearn.domain.ExerciseType
import com.example.de_czlearn.domain.LearningEngine
import com.example.de_czlearn.domain.SessionItem
import com.example.de_czlearn.domain.SessionMode
import com.example.de_czlearn.domain.TextNormalizer
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.DailyStat
import com.example.de_czlearn.model.GrammarQuestion
import com.example.de_czlearn.model.GrammarTopicStat
import com.example.de_czlearn.model.MasteryBucket
import com.example.de_czlearn.model.ThemeMode
import com.example.de_czlearn.model.VocabCategory
import com.example.de_czlearn.model.VocabWord
import com.example.de_czlearn.model.WordProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class MainTab(val titleCz: String) {
    LEARN("Slovíčka"),
    TEXTBOOK("Učebnice"),
    DICTIONARY("Slovníček"),
    GRAMMAR("Gramatika"),
    STATS("Statistiky")
}

enum class CourseBookFilter(val labelCz: String) {
    ALL("Vše"),
    KURSBUCH("Učebnice (KB)"),
    UEBUNGSBUCH("Pracovní sešit (ÜB)")
}

enum class CourseQuickFilter(val labelCz: String) {
    ALL("Vše"),
    UNFINISHED("Nedokončené"),
    AUDIO("S poslechem"),
    CHECKABLE("S kontrolou")
}

enum class DictionaryFilter(val labelCz: String) {
    ALL("Vše"),
    LESSON_1("Lekce 1"),
    LESSON_2("Lekce 2"),
    WEAK("Chybová"),
    NEW("Nová"),
    MASTERED("Zvládnuto")
}

@Immutable
data class CategoryOverview(
    val category: VocabCategory,
    val totalWords: Int,
    val masteredCount: Int,
    val dueCount: Int,
    val weakCount: Int,
    val avgMasteryPercent: Int
)

@Immutable
data class DashboardStats(
    val totalWords: Int = VocabularyCatalog.words.size,
    val newCount: Int = VocabularyCatalog.words.size,
    val weakCount: Int = 0,
    val learningCount: Int = 0,
    val practicingCount: Int = 0,
    val masteredCount: Int = 0,
    val dueNowCount: Int = 0,
    val overallReadinessPercent: Int = 0,
    val lesson1ReadinessPercent: Int = 0,
    val lesson2ReadinessPercent: Int = 0,
    val todayReviewed: Int = 0,
    val todayAccuracyPercent: Int = 0,
    val overallAccuracyPercent: Int = 0,
    val totalReviewsAllTime: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val daysUntilExam: Int? = null,
    val categories: List<CategoryOverview> = emptyList(),
    val topWeakWords: List<Pair<VocabWord, WordProgress>> = emptyList(),
    val last14Days: List<DailyStat> = emptyList()
)

@Immutable
data class VocabSessionState(
    val mode: SessionMode,
    val subtitle: String,
    val items: List<SessionItem>,
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val typedInput: TextFieldValue = TextFieldValue(""),
    val selectedArticlePill: String? = null,
    val chosenPhraseIndices: List<Int> = emptyList(),
    val feedback: EvaluationResult? = null,
    val correctAttempts: Int = 0,
    val totalAttempts: Int = 0,
    val missedWordIds: Set<String> = emptySet(),
    val retryCountByWordId: Map<String, Int> = emptyMap(),
    val isCompleted: Boolean = false
) {
    val currentItem: SessionItem?
        get() = items.getOrNull(currentIndex)
}

@Immutable
data class GrammarDrillState(
    val title: String,
    val questions: List<GrammarQuestion>,
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val isCompleted: Boolean = false
) {
    val currentQuestion: GrammarQuestion?
        get() = questions.getOrNull(currentIndex)
}

@Immutable
data class TextbookTestState(
    val preset: TextbookTestPreset,
    val questions: List<TestQuestion>,
    val currentIndex: Int = 0,
    val answers: Map<String, UserTestAnswer> = emptyMap(),
    val report: GradedTestReport? = null
) {
    val currentQuestion: TestQuestion?
        get() = questions.getOrNull(currentIndex)
}

class MainViewModel(
    private val repository: LearningRepository,
    val ttsManager: GermanTtsManager,
    private val soundManager: SoundFeedbackManager,
    private val courseAudioPlayer: CourseAudioPlayer,
    private val loadCourseCatalog: () -> CourseCatalog
) : ViewModel() {

    val wordProgress: StateFlow<Map<String, WordProgress>> = repository.wordProgress
    val settings: StateFlow<AppSettings> = repository.settings
    val grammarStats: StateFlow<Map<String, GrammarTopicStat>> = repository.grammarStats
    val exerciseProgress: StateFlow<Map<String, ExerciseProgress>> = repository.exerciseProgress
    val testResults: StateFlow<List<TextbookTestResult>> = repository.testResults
    val ttsReady: StateFlow<Boolean> = ttsManager.isReady
    val audioPlaybackState: StateFlow<AudioPlaybackState> = courseAudioPlayer.state

    private val _courseCatalog = MutableStateFlow<CourseCatalog?>(null)
    val courseCatalog: StateFlow<CourseCatalog?> = _courseCatalog.asStateFlow()

    private val _courseCatalogError = MutableStateFlow<String?>(null)
    val courseCatalogError: StateFlow<String?> = _courseCatalogError.asStateFlow()

    private val _selectedCourseLesson = MutableStateFlow(11)
    val selectedCourseLesson: StateFlow<Int> = _selectedCourseLesson.asStateFlow()

    private val _courseBookFilter = MutableStateFlow(CourseBookFilter.ALL)
    val courseBookFilter: StateFlow<CourseBookFilter> = _courseBookFilter.asStateFlow()

    private val _courseQuickFilter = MutableStateFlow(CourseQuickFilter.ALL)
    val courseQuickFilter: StateFlow<CourseQuickFilter> = _courseQuickFilter.asStateFlow()

    private val _activeExerciseId = MutableStateFlow<String?>(null)
    val activeExerciseId: StateFlow<String?> = _activeExerciseId.asStateFlow()

    private val _activeTextbookTest = MutableStateFlow<TextbookTestState?>(null)
    val activeTextbookTest: StateFlow<TextbookTestState?> = _activeTextbookTest.asStateFlow()

    init {
        retryLoadCourseCatalog()
    }

    fun retryLoadCourseCatalog() {
        _courseCatalogError.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { loadCourseCatalog() }
                .onSuccess {
                    _courseCatalog.value = it
                    _courseCatalogError.value = null
                }
                .onFailure { err ->
                    _courseCatalogError.value = err.message ?: "Nepodařilo se načíst cvičení z učebnice."
                }
        }
    }

    private val _selectedTab = MutableStateFlow(MainTab.LEARN)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _dictionaryQuery = MutableStateFlow("")
    val dictionaryQuery: StateFlow<String> = _dictionaryQuery.asStateFlow()

    private val _dictionaryFilter = MutableStateFlow(DictionaryFilter.ALL)
    val dictionaryFilter: StateFlow<DictionaryFilter> = _dictionaryFilter.asStateFlow()

    private val _selectedWordDetail = MutableStateFlow<VocabWord?>(null)
    val selectedWordDetail: StateFlow<VocabWord?> = _selectedWordDetail.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _vocabSession = MutableStateFlow<VocabSessionState?>(null)
    val vocabSession: StateFlow<VocabSessionState?> = _vocabSession.asStateFlow()

    private val _activeCheatSheetTopicId = MutableStateFlow<String?>(null)
    val activeCheatSheetTopicId: StateFlow<String?> = _activeCheatSheetTopicId.asStateFlow()

    private val _grammarDrill = MutableStateFlow<GrammarDrillState?>(null)
    val grammarDrill: StateFlow<GrammarDrillState?> = _grammarDrill.asStateFlow()

    val dictionaryResults: StateFlow<List<VocabWord>> = combine(
        _dictionaryQuery,
        _dictionaryFilter,
        repository.wordProgress
    ) { query, filter, progressMap ->
        val filtered = when (filter) {
            DictionaryFilter.ALL -> VocabularyCatalog.words
            DictionaryFilter.LESSON_1 -> VocabularyCatalog.wordsByLesson[1].orEmpty()
            DictionaryFilter.LESSON_2 -> VocabularyCatalog.wordsByLesson[2].orEmpty()
            DictionaryFilter.WEAK -> VocabularyCatalog.words.filter { progressMap[it.id]?.isWeak == true || (progressMap[it.id]?.wrongCount ?: 0) > 0 }
            DictionaryFilter.NEW -> VocabularyCatalog.words.filter {
                val p = progressMap[it.id]
                p == null || (p.stage == 0 && p.totalReviews == 0)
            }
            DictionaryFilter.MASTERED -> VocabularyCatalog.words.filter {
                progressMap[it.id]?.masteryBucket == MasteryBucket.MASTERED
            }
        }
        TextNormalizer.searchWords(filtered, query)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VocabularyCatalog.words)

    val dashboardStats: StateFlow<DashboardStats> = combine(
        repository.wordProgress,
        repository.dailyStats,
        repository.settings
    ) { progressMap, dailyList, appSettings ->
        computeDashboardStats(progressMap, dailyList, appSettings)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardStats())

    private fun computeDashboardStats(
        progressMap: Map<String, WordProgress>,
        dailyList: List<DailyStat>,
        appSettings: AppSettings
    ): DashboardStats {
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()

        var newCnt = 0
        var weakCnt = 0
        var learningCnt = 0
        var practicingCnt = 0
        var masteredCnt = 0
        var dueCnt = 0
        var totalMastery = 0
        var l1Mastery = 0
        var l1Count = 0
        var l2Mastery = 0
        var l2Count = 0
        var totalCorrect = 0
        var totalWrong = 0

        val weakCandidates = mutableListOf<Pair<VocabWord, WordProgress>>()

        VocabularyCatalog.words.forEach { word ->
            val p = progressMap[word.id]
            val mPct = p?.masteryPercent(nowMs) ?: 0
            totalMastery += mPct
            if (word.lessonId == 1) {
                l1Mastery += mPct
                l1Count++
            } else {
                l2Mastery += mPct
                l2Count++
            }

            if (p == null) {
                newCnt++
            } else {
                totalCorrect += p.correctCount
                totalWrong += p.wrongCount
                if (p.isDue(nowMs)) dueCnt++
                if (p.wrongCount > 0) weakCandidates += word to p
                when (p.masteryBucket) {
                    MasteryBucket.NEW -> newCnt++
                    MasteryBucket.WEAK -> weakCnt++
                    MasteryBucket.LEARNING -> learningCnt++
                    MasteryBucket.PRACTICING -> practicingCnt++
                    MasteryBucket.MASTERED -> masteredCnt++
                }
            }
        }

        val catOverviews = VocabularyCatalog.categories.map { cat ->
            val catWords = VocabularyCatalog.wordsByCategory[cat.id].orEmpty()
            var catMasterySum = 0
            var catMastered = 0
            var catDue = 0
            var catWeak = 0
            catWords.forEach { w ->
                val p = progressMap[w.id]
                catMasterySum += p?.masteryPercent(nowMs) ?: 0
                if (p != null) {
                    if (p.masteryBucket == MasteryBucket.MASTERED) catMastered++
                    if (p.isDue(nowMs)) catDue++
                    if (p.isWeak) catWeak++
                }
            }
            CategoryOverview(
                category = cat,
                totalWords = catWords.size,
                masteredCount = catMastered,
                dueCount = catDue,
                weakCount = catWeak,
                avgMasteryPercent = if (catWords.isEmpty()) 0 else catMasterySum / catWords.size
            )
        }

        val topWeak = weakCandidates
            .sortedWith(compareByDescending<Pair<VocabWord, WordProgress>> { it.second.errorRate }
                .thenByDescending { it.second.wrongCount })
            .take(10)

        val dayMap = dailyList.associateBy { it.epochDay }
        val todayStat = dayMap[today]
        val last14 = ((today - 13)..today).map { d ->
            dayMap[d] ?: DailyStat(d, 0, 0, 0)
        }

        val (curStreak, bestStreak) = computeStreaks(dailyList, today)
        val totalAll = totalCorrect + totalWrong
        val overallAcc = if (totalAll == 0) 0 else ((totalCorrect * 100f) / totalAll).toInt()
        val daysUntilExam = appSettings.examDateEpochDay?.let { (it - today).toInt() }

        return DashboardStats(
            totalWords = VocabularyCatalog.words.size,
            newCount = newCnt,
            weakCount = weakCnt,
            learningCount = learningCnt,
            practicingCount = practicingCnt,
            masteredCount = masteredCnt,
            dueNowCount = dueCnt,
            overallReadinessPercent = if (VocabularyCatalog.words.isEmpty()) 0 else totalMastery / VocabularyCatalog.words.size,
            lesson1ReadinessPercent = if (l1Count == 0) 0 else l1Mastery / l1Count,
            lesson2ReadinessPercent = if (l2Count == 0) 0 else l2Mastery / l2Count,
            todayReviewed = todayStat?.reviewedCount ?: 0,
            todayAccuracyPercent = todayStat?.accuracyPercent ?: 0,
            overallAccuracyPercent = overallAcc,
            totalReviewsAllTime = totalAll,
            currentStreakDays = curStreak,
            bestStreakDays = bestStreak,
            daysUntilExam = daysUntilExam,
            categories = catOverviews,
            topWeakWords = topWeak,
            last14Days = last14
        )
    }

    private fun computeStreaks(stats: List<DailyStat>, today: Long): Pair<Int, Int> {
        val activeDays = stats.filter { it.reviewedCount > 0 }.map { it.epochDay }.toSortedSet()
        if (activeDays.isEmpty()) return 0 to 0

        var current = 0
        var cursor = if (today in activeDays) today else today - 1
        while (cursor in activeDays) {
            current++
            cursor--
        }

        var best = 0
        var run = 0
        var prev: Long? = null
        for (day in activeDays) {
            run = if (prev != null && day == prev + 1L) run + 1 else 1
            if (run > best) best = run
            prev = day
        }
        return current to best
    }

    // Navigation & UI state actions
    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun setDictionaryQuery(query: String) {
        _dictionaryQuery.value = query
    }

    fun setDictionaryFilter(filter: DictionaryFilter) {
        _dictionaryFilter.value = filter
    }

    fun openWordDetail(word: VocabWord?) {
        _selectedWordDetail.value = word
    }

    fun openSettings(show: Boolean) {
        _showSettingsSheet.value = show
    }

    fun setCourseLesson(lesson: Int) {
        _selectedCourseLesson.value = lesson
    }

    fun setCourseBookFilter(filter: CourseBookFilter) {
        _courseBookFilter.value = filter
    }

    fun setCourseQuickFilter(filter: CourseQuickFilter) {
        _courseQuickFilter.value = filter
    }

    fun toggleDarkLightTheme(currentlyDark: Boolean) {
        repository.updateSettings { cur ->
            cur.copy(themeMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        repository.updateSettings(transform)
    }

    fun resetProgress() {
        repository.resetAllProgress()
    }

    fun speakWord(word: VocabWord) {
        courseAudioPlayer.pause()
        ttsManager.speak(word.ttsGerman)
    }

    fun speakGermanText(text: String) {
        courseAudioPlayer.pause()
        ttsManager.speak(text)
    }

    fun onAppBackgrounded() {
        courseAudioPlayer.pause()
        ttsManager.stop()
    }

    // =========================================================================
    // Vocabulary Practice Session
    // =========================================================================
    fun startVocabSession(
        mode: SessionMode,
        categoryId: String? = null,
        lessonFilter: Int? = null,
        singleWordId: String? = null
    ) {
        val subtitle = when (mode) {
            SessionMode.CATEGORY_DRILL -> VocabularyCatalog.categoryById[categoryId]?.germanTitle ?: mode.titleCz
            SessionMode.MOCK_TEST -> VocabularyCatalog.lessonTitle(lessonFilter ?: 0)
            SessionMode.SINGLE_WORD -> VocabularyCatalog.wordById[singleWordId]?.displayGerman ?: mode.titleCz
            else -> mode.titleCz
        }
        val items = LearningEngine.buildSession(
            mode = mode,
            allWords = VocabularyCatalog.words,
            progressMap = repository.wordProgress.value,
            settings = repository.settings.value,
            categoryId = categoryId,
            lessonFilter = lessonFilter,
            singleWordId = singleWordId
        )
        if (items.isEmpty()) return
        _selectedWordDetail.value = null
        _vocabSession.value = VocabSessionState(
            mode = mode,
            subtitle = subtitle,
            items = items
        )
        maybeAutoSpeakCurrentItem(_vocabSession.value)
    }

    fun closeVocabSession() {
        ttsManager.stop()
        _vocabSession.value = null
    }

    fun selectMultipleChoiceOption(optionIndex: Int) {
        val session = _vocabSession.value ?: return
        val item = session.currentItem ?: return
        if (session.feedback != null) return

        val isCorrect = optionIndex in item.acceptedOptionIndices
        val grade = if (isCorrect) AnswerGrade.EXACT else AnswerGrade.WRONG
        val correctDisplay = if (item.exerciseType == ExerciseType.ARTICLE_CHOICE) {
            item.word.displayArticlePrefix ?: item.options.getOrNull(item.correctOptionIndex).orEmpty()
        } else {
            item.options.getOrNull(item.correctOptionIndex).orEmpty()
        }
        val feedback = EvaluationResult(
            grade = grade,
            feedbackCz = if (isCorrect) {
                "Správně! ${item.word.displayGermanWithPlural}"
            } else {
                "Správná odpověď: $correctDisplay (${item.word.displayGermanWithPlural})"
            },
            expectedDisplay = item.word.displayGermanWithPlural
        )

        recordAndApplyFeedback(session, item, feedback, selectedOption = optionIndex)
    }

    fun updateTypedInput(value: TextFieldValue) {
        _vocabSession.update { s ->
            if (s == null || s.feedback != null) s else s.copy(typedInput = value)
        }
    }

    fun appendToTypedInput(snippet: String) {
        _vocabSession.update { s ->
            if (s == null || s.feedback != null) {
                s
            } else {
                val cur = s.typedInput
                val (newText, newCursor) = TextNormalizer.insertAtSelection(
                    text = cur.text,
                    start = cur.selection.start,
                    end = cur.selection.end,
                    snippet = snippet
                )
                s.copy(
                    typedInput = TextFieldValue(
                        text = newText,
                        selection = TextRange(newCursor)
                    )
                )
            }
        }
    }

    fun selectArticlePill(article: String?) {
        _vocabSession.update { s ->
            if (s == null || s.feedback != null) s else s.copy(selectedArticlePill = article)
        }
    }

    fun submitTypedAnswer() {
        val session = _vocabSession.value ?: return
        val item = session.currentItem ?: return
        if (session.feedback != null) return

        val curSettings = repository.settings.value
        val result = AnswerEvaluator.evaluateTyping(
            word = item.word,
            typedInput = session.typedInput.text,
            selectedArticlePill = session.selectedArticlePill,
            requireArticles = curSettings.requireArticlesInTyping,
            strictDiacritics = curSettings.strictDiacritics
        )
        recordAndApplyFeedback(session, item, result)
    }

    fun togglePhraseToken(tokenIndex: Int) {
        _vocabSession.update { s ->
            if (s == null || s.feedback != null) return@update s
            val current = s.chosenPhraseIndices
            val updated = if (tokenIndex in current) current - tokenIndex else current + tokenIndex
            s.copy(chosenPhraseIndices = updated)
        }
    }

    fun clearPhraseTokens() {
        _vocabSession.update { s ->
            if (s == null || s.feedback != null) s else s.copy(chosenPhraseIndices = emptyList())
        }
    }

    fun submitPhraseAnswer() {
        val session = _vocabSession.value ?: return
        val item = session.currentItem ?: return
        if (session.feedback != null) return

        val chosenWords = session.chosenPhraseIndices.mapNotNull { item.phraseBankTokens.getOrNull(it) }
        val result = AnswerEvaluator.evaluatePhraseTokens(
            word = item.word,
            expectedTokens = item.phraseExpectedTokens,
            chosenTokens = chosenWords
        )
        recordAndApplyFeedback(session, item, result)
    }

    private fun recordAndApplyFeedback(
        session: VocabSessionState,
        item: SessionItem,
        feedback: EvaluationResult,
        selectedOption: Int? = null
    ) {
        repository.recordVocabAnswer(item.word.id, feedback.grade, item.exerciseType)
        if (repository.settings.value.soundEffectsEnabled) {
            when (feedback.grade) {
                AnswerGrade.EXACT -> soundManager.playCorrect()
                AnswerGrade.ALMOST_CORRECT -> soundManager.playAlmostCorrect()
                AnswerGrade.WRONG_ARTICLE, AnswerGrade.WRONG -> soundManager.playWrong()
            }
        }
        if (repository.settings.value.autoPlayTts) {
            ttsManager.speak(item.word.ttsGerman)
        }

        val isPositive = feedback.grade.isPositive
        var updatedItems = session.items
        val updatedMissed = session.missedWordIds.toMutableSet()
        val updatedRetries = session.retryCountByWordId.toMutableMap()

        if (!isPositive) {
            updatedMissed += item.word.id
            if (session.mode != SessionMode.MOCK_TEST) {
                val retryCount = updatedRetries[item.word.id] ?: 0
                if (retryCount < 2) {
                    updatedRetries[item.word.id] = retryCount + 1
                    val retryType = if (feedback.grade == AnswerGrade.WRONG_ARTICLE && item.word.hasSingularArticle) {
                        ExerciseType.ARTICLE_CHOICE
                    } else {
                        item.exerciseType
                    }
                    updatedItems = updatedItems + LearningEngine.createItem(
                        word = item.word,
                        type = retryType,
                        allWords = VocabularyCatalog.words,
                        isRetry = true
                    )
                }
            }
        }

        _vocabSession.value = session.copy(
            items = updatedItems,
            selectedOptionIndex = selectedOption,
            feedback = feedback,
            correctAttempts = session.correctAttempts + if (isPositive) 1 else 0,
            totalAttempts = session.totalAttempts + 1,
            missedWordIds = updatedMissed,
            retryCountByWordId = updatedRetries
        )
    }

    fun advanceVocabSession() {
        val session = _vocabSession.value ?: return
        if (session.isCompleted) return
        val item = session.currentItem ?: return

        if (item.exerciseType == ExerciseType.INTRO_CARD) {
            repository.recordVocabAnswer(item.word.id, AnswerGrade.EXACT, ExerciseType.INTRO_CARD)
        }

        val nextIdx = session.currentIndex + 1
        val nextSession = if (nextIdx >= session.items.size) {
            session.copy(
                feedback = null,
                selectedOptionIndex = null,
                typedInput = TextFieldValue(""),
                selectedArticlePill = null,
                chosenPhraseIndices = emptyList(),
                isCompleted = true
            )
        } else {
            session.copy(
                currentIndex = nextIdx,
                selectedOptionIndex = null,
                typedInput = TextFieldValue(""),
                selectedArticlePill = null,
                chosenPhraseIndices = emptyList(),
                feedback = null
            )
        }
        _vocabSession.value = nextSession
        if (nextSession.isCompleted) {
            if (repository.settings.value.soundEffectsEnabled) {
                soundManager.playComplete()
            }
        } else {
            maybeAutoSpeakCurrentItem(nextSession)
        }
    }

    fun practiceMissedFromSummary() {
        val missedIds = _vocabSession.value?.missedWordIds?.toList().orEmpty()
        if (missedIds.isEmpty()) {
            closeVocabSession()
            return
        }
        val words = missedIds.mapNotNull { VocabularyCatalog.wordById[it] }
        val items = words.map { w ->
            val stage = repository.wordProgress.value[w.id]?.stage ?: 1
            LearningEngine.createItem(
                word = w,
                type = LearningEngine.exerciseTypeForWord(w, stage, repository.settings.value),
                allWords = VocabularyCatalog.words
            )
        }
        _vocabSession.value = VocabSessionState(
            mode = SessionMode.WEAK_WORDS,
            subtitle = "Oprava chyb",
            items = items
        )
        maybeAutoSpeakCurrentItem(_vocabSession.value)
    }

    private fun maybeAutoSpeakCurrentItem(session: VocabSessionState?) {
        if (session == null || !repository.settings.value.autoPlayTts) return
        val item = session.currentItem ?: return
        if (item.exerciseType == ExerciseType.INTRO_CARD ||
            item.exerciseType == ExerciseType.MC_DE_TO_CZ ||
            item.exerciseType == ExerciseType.ARTICLE_CHOICE
        ) {
            ttsManager.speak(item.word.ttsGerman)
        }
    }

    // =========================================================================
    // Grammar Cheat Sheets & Drills
    // =========================================================================
    fun openCheatSheet(topicId: String?) {
        _activeCheatSheetTopicId.value = topicId
    }

    fun startGrammarDrill(topicId: String?) {
        val title = if (topicId == null) {
            "Smíšený gramatický dril"
        } else {
            GrammarCatalog.topicById[topicId]?.czechSubtitle ?: "Gramatický dril"
        }
        val pool = if (topicId == null) {
            GrammarCatalog.questions.shuffled().take(12)
        } else {
            GrammarCatalog.questionsByTopic[topicId].orEmpty().shuffled()
        }
        if (pool.isEmpty()) return

        // Shuffle answer options per question while keeping correctIndex accurate
        val prepared = pool.map { q ->
            val indexed = q.options.mapIndexed { idx, opt -> idx to opt }.shuffled()
            val newCorrect = indexed.indexOfFirst { it.first == q.correctIndex }
            q.copy(
                options = indexed.map { it.second },
                correctIndex = newCorrect
            )
        }
        _grammarDrill.value = GrammarDrillState(title = title, questions = prepared)
    }

    fun closeGrammarDrill() {
        _grammarDrill.value = null
    }

    fun selectGrammarOption(optionIndex: Int) {
        val drill = _grammarDrill.value ?: return
        val q = drill.currentQuestion ?: return
        if (drill.isSubmitted) return

        val isCorrect = optionIndex == q.correctIndex
        repository.recordGrammarAnswer(q.topicId, isCorrect)
        if (repository.settings.value.soundEffectsEnabled) {
            if (isCorrect) soundManager.playCorrect() else soundManager.playWrong()
        }

        _grammarDrill.value = drill.copy(
            selectedOptionIndex = optionIndex,
            isSubmitted = true,
            correctCount = drill.correctCount + if (isCorrect) 1 else 0
        )
    }

    fun advanceGrammarDrill() {
        val drill = _grammarDrill.value ?: return
        if (drill.isCompleted) return
        val next = drill.currentIndex + 1
        val completed = next >= drill.questions.size
        _grammarDrill.value = if (completed) {
            if (repository.settings.value.soundEffectsEnabled) {
                soundManager.playComplete()
            }
            drill.copy(isCompleted = true)
        } else {
            drill.copy(
                currentIndex = next,
                selectedOptionIndex = null,
                isSubmitted = false
            )
        }
    }

    // =========================================================================
    // Textbook Exercises, Audio & Graded Tests
    // =========================================================================
    fun openExercise(exerciseId: String, preserveTestReport: Boolean = false) {
        courseAudioPlayer.stop()
        ttsManager.stop()
        if (!preserveTestReport) {
            _activeTextbookTest.value = null
        }
        _activeExerciseId.value = exerciseId
    }

    fun closeExercise() {
        courseAudioPlayer.stop()
        ttsManager.stop()
        _activeExerciseId.value = null
    }

    fun navigateExerciseDelta(delta: Int) {
        val catalog = _courseCatalog.value ?: return
        val curId = _activeExerciseId.value ?: return
        val idx = catalog.exercises.indexOfFirst { it.id == curId }
        if (idx < 0) return
        val next = catalog.exercises.getOrNull(idx + delta) ?: return
        courseAudioPlayer.stop()
        ttsManager.stop()
        _activeExerciseId.value = next.id
    }

    fun recordExerciseCheck(exerciseId: String, score: Int, maxScore: Int, completed: Boolean) {
        repository.recordExerciseCompletion(exerciseId, score, maxScore, completed)
        if (repository.settings.value.soundEffectsEnabled) {
            if (maxScore == 0 || score * 2 >= maxScore) soundManager.playCorrect() else soundManager.playWrong()
        }
    }

    fun startTextbookTest(preset: TextbookTestPreset) {
        val catalog = _courseCatalog.value ?: return
        val questions = TextbookTestEngine.generateTest(preset, catalog)
        if (questions.isEmpty()) return
        courseAudioPlayer.stop()
        ttsManager.stop()
        _activeExerciseId.value = null
        _activeTextbookTest.value = TextbookTestState(preset = preset, questions = questions)
    }

    fun closeTextbookTest() {
        courseAudioPlayer.stop()
        ttsManager.stop()
        _activeTextbookTest.value = null
    }

    fun setTestQuestionIndex(index: Int) {
        val current = _activeTextbookTest.value ?: return
        if (index !in current.questions.indices || index == current.currentIndex) return
        courseAudioPlayer.stop()
        _activeTextbookTest.update { st ->
            if (st == null || index !in st.questions.indices) st else st.copy(currentIndex = index)
        }
    }

    fun setTestAnswer(questionUid: String, answer: UserTestAnswer) {
        _activeTextbookTest.update { st ->
            if (st == null || st.report != null) st
            else st.copy(answers = st.answers + (questionUid to answer))
        }
    }

    fun submitTextbookTest() {
        val st = _activeTextbookTest.value ?: return
        if (st.report != null) return
        courseAudioPlayer.stop()
        val report = TextbookTestEngine.gradeTest(
            questions = st.questions,
            answers = st.answers,
            strictDiacritics = repository.settings.value.strictDiacritics
        )
        repository.recordTextbookTestResult(
            TextbookTestResult(
                testId = st.preset.id,
                title = st.preset.titleCz,
                score = report.totalPoints,
                maxScore = report.maxPoints,
                grade = report.grade,
                completedAt = System.currentTimeMillis()
            )
        )
        if (repository.settings.value.soundEffectsEnabled) {
            if (report.percent >= 60) soundManager.playComplete() else soundManager.playWrong()
        }
        _activeTextbookTest.value = st.copy(report = report)
    }

    fun playAudioTrack(trackNumber: Int) {
        ttsManager.stop()
        courseAudioPlayer.playTrack(trackNumber)
    }

    fun toggleAudioPlayPause() = courseAudioPlayer.togglePlayPause()
    fun seekAudio(ms: Int) = courseAudioPlayer.seekTo(ms)
    fun rewindAudio5s() = courseAudioPlayer.rewind5s()
    fun toggleAudioSpeed() = courseAudioPlayer.toggleSpeed()
    fun stopAudio() = courseAudioPlayer.stop()

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        soundManager.shutdown()
        courseAudioPlayer.release()
        repository.close()
    }

    class Factory(
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val ctx = appContext.applicationContext
            return MainViewModel(
                repository = LearningRepository(ctx),
                ttsManager = GermanTtsManager(ctx),
                soundManager = SoundFeedbackManager(),
                courseAudioPlayer = CourseAudioPlayer(ctx),
                loadCourseCatalog = { CourseRepositoryParser.loadFromAndroidAssets(ctx) }
            ) as T
        }
    }
}
