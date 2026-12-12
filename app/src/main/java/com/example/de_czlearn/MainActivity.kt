package com.example.de_czlearn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.de_czlearn.data.GrammarCatalog
import com.example.de_czlearn.domain.SessionMode
import com.example.de_czlearn.ui.MainTab
import com.example.de_czlearn.ui.MainViewModel
import com.example.de_czlearn.ui.screens.CourseExerciseScreen
import com.example.de_czlearn.ui.screens.DictionaryScreen
import com.example.de_czlearn.ui.screens.GrammarCheatSheetScreen
import com.example.de_czlearn.ui.screens.GrammarDrillScreen
import com.example.de_czlearn.ui.screens.GrammarScreen
import com.example.de_czlearn.ui.screens.HomeScreen
import com.example.de_czlearn.ui.screens.SettingsBottomSheet
import com.example.de_czlearn.ui.screens.StatsScreen
import com.example.de_czlearn.ui.screens.TextbookHubScreen
import com.example.de_czlearn.ui.screens.TextbookTestScreen
import com.example.de_czlearn.ui.screens.VocabSessionScreen
import com.example.de_czlearn.ui.theme.DE_CZLearnTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            DE_CZLearnTheme(themeMode = settings.themeMode) {
                DE_CZLearnApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }
}

@Composable
private fun DE_CZLearnApp(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val progressMap by viewModel.wordProgress.collectAsStateWithLifecycle()
    val grammarStats by viewModel.grammarStats.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val courseCatalog by viewModel.courseCatalog.collectAsStateWithLifecycle()
    val courseCatalogError by viewModel.courseCatalogError.collectAsStateWithLifecycle()
    val selectedCourseLesson by viewModel.selectedCourseLesson.collectAsStateWithLifecycle()
    val courseBookFilter by viewModel.courseBookFilter.collectAsStateWithLifecycle()
    val courseQuickFilter by viewModel.courseQuickFilter.collectAsStateWithLifecycle()
    val exerciseProgress by viewModel.exerciseProgress.collectAsStateWithLifecycle()
    val testResults by viewModel.testResults.collectAsStateWithLifecycle()
    val audioPlaybackState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()

    val vocabSession by viewModel.vocabSession.collectAsStateWithLifecycle()
    val activeCheatSheetId by viewModel.activeCheatSheetTopicId.collectAsStateWithLifecycle()
    val grammarDrill by viewModel.grammarDrill.collectAsStateWithLifecycle()
    val activeExerciseId by viewModel.activeExerciseId.collectAsStateWithLifecycle()
    val activeTextbookTest by viewModel.activeTextbookTest.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()

    val dictQuery by viewModel.dictionaryQuery.collectAsStateWithLifecycle()
    val dictFilter by viewModel.dictionaryFilter.collectAsStateWithLifecycle()
    val dictResults by viewModel.dictionaryResults.collectAsStateWithLifecycle()
    val selectedWord by viewModel.selectedWordDetail.collectAsStateWithLifecycle()

    // Handle system back button cleanly for full-screen overlays
    BackHandler(
        enabled = vocabSession != null ||
            grammarDrill != null ||
            activeCheatSheetId != null ||
            activeExerciseId != null ||
            activeTextbookTest != null
    ) {
        when {
            vocabSession != null -> viewModel.closeVocabSession()
            grammarDrill != null -> viewModel.closeGrammarDrill()
            activeCheatSheetId != null -> viewModel.openCheatSheet(null)
            activeExerciseId != null -> viewModel.closeExercise()
            activeTextbookTest != null -> viewModel.closeTextbookTest()
        }
    }

    val activeSession = vocabSession
    val activeDrill = grammarDrill
    val activeTopic = activeCheatSheetId?.let { GrammarCatalog.topicById[it] }
    val activeExercise = activeExerciseId?.let { courseCatalog?.exerciseById?.get(it) }
    val activeTest = activeTextbookTest

    when {
        activeSession != null -> {
            VocabSessionScreen(
                session = activeSession,
                progressMap = progressMap,
                settings = settings,
                ttsReady = ttsReady,
                onClose = viewModel::closeVocabSession,
                onSpeak = viewModel::speakWord,
                onSelectOption = viewModel::selectMultipleChoiceOption,
                onTypedInputChange = viewModel::updateTypedInput,
                onInsertUmlaut = viewModel::appendToTypedInput,
                onSelectArticlePill = viewModel::selectArticlePill,
                onSubmitTyped = viewModel::submitTypedAnswer,
                onTogglePhraseToken = viewModel::togglePhraseToken,
                onClearPhraseTokens = viewModel::clearPhraseTokens,
                onSubmitPhrase = viewModel::submitPhraseAnswer,
                onAdvance = viewModel::advanceVocabSession,
                onPracticeMissed = viewModel::practiceMissedFromSummary
            )
        }

        activeDrill != null -> {
            GrammarDrillScreen(
                drill = activeDrill,
                onClose = viewModel::closeGrammarDrill,
                onSelectOption = viewModel::selectGrammarOption,
                onAdvance = viewModel::advanceGrammarDrill
            )
        }

        activeTopic != null -> {
            GrammarCheatSheetScreen(
                topic = activeTopic,
                ttsReady = ttsReady,
                onBack = { viewModel.openCheatSheet(null) },
                onSpeak = viewModel::speakGermanText,
                onStartDrill = {
                    val topicId = activeTopic.id
                    viewModel.openCheatSheet(null)
                    viewModel.startGrammarDrill(topicId)
                }
            )
        }

        activeExercise != null -> {
            val allList = courseCatalog?.exercises.orEmpty()
            val curIdx = allList.indexOfFirst { it.id == activeExercise.id }
            CourseExerciseScreen(
                exercise = activeExercise,
                settings = settings,
                ttsReady = ttsReady,
                audioPlaybackState = audioPlaybackState,
                transcriptsByTrack = courseCatalog?.transcriptsByTrack.orEmpty(),
                hasPrev = curIdx > 0,
                hasNext = curIdx in 0 until allList.lastIndex,
                onBack = viewModel::closeExercise,
                onNavigateDelta = viewModel::navigateExerciseDelta,
                onPlayTrack = viewModel::playAudioTrack,
                onTogglePlayPause = viewModel::toggleAudioPlayPause,
                onSeekAudio = viewModel::seekAudio,
                onRewind5s = viewModel::rewindAudio5s,
                onToggleSpeed = viewModel::toggleAudioSpeed,
                onSpeakGerman = viewModel::speakGermanText,
                onRecordCheck = viewModel::recordExerciseCheck
            )
        }

        activeTest != null -> {
            TextbookTestScreen(
                testState = activeTest,
                audioPlaybackState = audioPlaybackState,
                transcriptsByTrack = courseCatalog?.transcriptsByTrack.orEmpty(),
                onClose = viewModel::closeTextbookTest,
                onSelectIndex = viewModel::setTestQuestionIndex,
                onSetAnswer = viewModel::setTestAnswer,
                onSubmitTest = viewModel::submitTextbookTest,
                onRetakeTest = viewModel::startTextbookTest,
                onOpenSourceExercise = { id -> viewModel.openExercise(id, preserveTestReport = true) },
                onPlayTrack = viewModel::playAudioTrack,
                onTogglePlayPause = viewModel::toggleAudioPlayPause,
                onSeekAudio = viewModel::seekAudio,
                onRewind5s = viewModel::rewindAudio5s,
                onToggleSpeed = viewModel::toggleAudioSpeed
            )
        }

        else -> {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                MainTab.LEARN -> Icons.Rounded.School
                                MainTab.TEXTBOOK -> Icons.AutoMirrored.Rounded.Assignment
                                MainTab.DICTIONARY -> Icons.Rounded.Book
                                MainTab.GRAMMAR -> Icons.AutoMirrored.Rounded.MenuBook
                                MainTab.STATS -> Icons.Rounded.BarChart
                            }
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.titleCz) },
                                label = {
                                    Text(
                                        text = tab.titleCz,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentModifier = Modifier.padding(innerPadding)
                when (selectedTab) {
                    MainTab.LEARN -> HomeScreen(
                        stats = stats,
                        settings = settings,
                        onToggleTheme = viewModel::toggleDarkLightTheme,
                        onOpenSettings = { viewModel.openSettings(true) },
                        onStartSmartLesson = { viewModel.startVocabSession(SessionMode.SMART_LESSON) },
                        onStartWeakWords = { viewModel.startVocabSession(SessionMode.WEAK_WORDS) },
                        onStartMockTest = { lesson ->
                            viewModel.startVocabSession(SessionMode.MOCK_TEST, lessonFilter = lesson)
                        },
                        onStartCategory = { catId ->
                            viewModel.startVocabSession(SessionMode.CATEGORY_DRILL, categoryId = catId)
                        },
                        onUpdateExamDate = { epoch ->
                            viewModel.updateSettings { it.copy(examDateEpochDay = epoch) }
                        },
                        modifier = contentModifier
                    )

                    MainTab.TEXTBOOK -> TextbookHubScreen(
                        catalog = courseCatalog,
                        catalogError = courseCatalogError,
                        selectedLesson = selectedCourseLesson,
                        bookFilter = courseBookFilter,
                        quickFilter = courseQuickFilter,
                        exerciseProgress = exerciseProgress,
                        testResults = testResults,
                        onSelectLesson = viewModel::setCourseLesson,
                        onSelectBookFilter = viewModel::setCourseBookFilter,
                        onSelectQuickFilter = viewModel::setCourseQuickFilter,
                        onRetryLoadCatalog = viewModel::retryLoadCourseCatalog,
                        onOpenExercise = viewModel::openExercise,
                        onStartTest = viewModel::startTextbookTest,
                        modifier = contentModifier
                    )

                    MainTab.DICTIONARY -> DictionaryScreen(
                        query = dictQuery,
                        filter = dictFilter,
                        results = dictResults,
                        progressMap = progressMap,
                        selectedWord = selectedWord,
                        ttsReady = ttsReady,
                        onQueryChange = viewModel::setDictionaryQuery,
                        onFilterChange = viewModel::setDictionaryFilter,
                        onSelectWord = viewModel::openWordDetail,
                        onSpeak = viewModel::speakWord,
                        onPracticeWord = { w ->
                            viewModel.startVocabSession(SessionMode.SINGLE_WORD, singleWordId = w.id)
                        },
                        modifier = contentModifier
                    )

                    MainTab.GRAMMAR -> GrammarScreen(
                        grammarStats = grammarStats,
                        onOpenCheatSheet = viewModel::openCheatSheet,
                        onStartDrill = viewModel::startGrammarDrill,
                        modifier = contentModifier
                    )

                    MainTab.STATS -> StatsScreen(
                        stats = stats,
                        grammarStats = grammarStats,
                        courseCatalog = courseCatalog,
                        exerciseProgress = exerciseProgress,
                        testResults = testResults,
                        onStartWeakWords = { viewModel.startVocabSession(SessionMode.WEAK_WORDS) },
                        onOpenWord = { w ->
                            viewModel.selectTab(MainTab.DICTIONARY)
                            viewModel.openWordDetail(w)
                        },
                        modifier = contentModifier
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            settings = settings,
            onDismiss = { viewModel.openSettings(false) },
            onUpdateSettings = viewModel::updateSettings,
            onResetProgress = viewModel::resetProgress
        )
    }
}
