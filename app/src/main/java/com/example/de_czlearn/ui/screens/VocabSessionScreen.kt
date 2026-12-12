package com.example.de_czlearn.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.domain.AnswerGrade
import com.example.de_czlearn.domain.ExerciseType
import com.example.de_czlearn.domain.LearningEngine
import com.example.de_czlearn.domain.SessionItem
import com.example.de_czlearn.domain.SessionMode
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.VocabWord
import com.example.de_czlearn.model.WordProgress
import com.example.de_czlearn.ui.VocabSessionState
import com.example.de_czlearn.ui.components.ArticleSelectorRow
import com.example.de_czlearn.ui.components.GenderArticleBadge
import com.example.de_czlearn.ui.components.MasteryDots
import com.example.de_czlearn.ui.components.SpeakButton
import com.example.de_czlearn.ui.components.UmlautKeyboardBar
import com.example.de_czlearn.ui.theme.LocalGenderPalette

@Composable
fun VocabSessionScreen(
    session: VocabSessionState,
    progressMap: Map<String, WordProgress>,
    settings: AppSettings,
    ttsReady: Boolean,
    onClose: () -> Unit,
    onSpeak: (VocabWord) -> Unit,
    onSelectOption: (Int) -> Unit,
    onTypedInputChange: (TextFieldValue) -> Unit,
    onInsertUmlaut: (String) -> Unit,
    onSelectArticlePill: (String?) -> Unit,
    onSubmitTyped: () -> Unit,
    onTogglePhraseToken: (Int) -> Unit,
    onClearPhraseTokens: () -> Unit,
    onSubmitPhrase: () -> Unit,
    onAdvance: () -> Unit,
    onPracticeMissed: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showMockExitConfirm by remember { mutableStateOf(false) }

    if (session.isCompleted) {
        SessionSummaryView(
            session = session,
            onClose = onClose,
            onPracticeMissed = onPracticeMissed
        )
        return
    }

    val item = session.currentItem ?: return
    val word = item.word
    val progress = progressMap[word.id]

    fun requestClose() {
        if (session.mode == SessionMode.MOCK_TEST && session.totalAttempts > 0) {
            showMockExitConfirm = true
        } else {
            onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        topBar = {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = ::requestClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Ukončit lekci")
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = session.subtitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "${session.currentIndex + 1} / ${session.items.size}" +
                                if (item.isRetry) " • Oprava chyby" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MasteryDots(
                        stage = progress?.stage ?: 0,
                        isWeak = progress?.isWeak == true,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (session.currentIndex + 1).toFloat() / session.items.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = session.feedback != null,
                enter = slideInVertically { it } + fadeIn()
            ) {
                session.feedback?.let { fb ->
                    FeedbackBanner(
                        grade = fb.grade,
                        feedbackText = fb.feedbackCz,
                        word = word,
                        ttsReady = ttsReady,
                        onSpeak = { onSpeak(word) },
                        onContinue = onAdvance
                    )
                }
            }
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(session.currentIndex) {
            scrollState.scrollTo(0)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Exercise type pill
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = item.exerciseType.labelCz,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            when (item.exerciseType) {
                ExerciseType.INTRO_CARD -> {
                    IntroCardContent(
                        word = word,
                        ttsReady = ttsReady,
                        onSpeak = { onSpeak(word) },
                        onContinue = onAdvance
                    )
                }

                ExerciseType.MC_DE_TO_CZ -> {
                    PromptCard(
                        primaryText = word.displayGerman,
                        secondaryText = word.plural?.let { "Pl.: $it" },
                        noteText = word.note,
                        articleBadge = if (word.article != null) word.displayArticlePrefix else null,
                        word = word,
                        showSpeak = true,
                        ttsReady = ttsReady,
                        onSpeak = { onSpeak(word) }
                    )
                    MultipleChoiceList(
                        options = item.options,
                        selectedIdx = session.selectedOptionIndex,
                        correctIdx = item.correctOptionIndex,
                        showResult = session.feedback != null,
                        onSelect = { idx ->
                            haptic.performHapticFeedback(
                                if (idx == item.correctOptionIndex) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                            )
                            onSelectOption(idx)
                        }
                    )
                }

                ExerciseType.MC_CZ_TO_DE -> {
                    PromptCard(
                        primaryText = word.czech,
                        secondaryText = word.wordType.czechLabel,
                        noteText = word.note,
                        articleBadge = null,
                        word = word,
                        showSpeak = false,
                        ttsReady = ttsReady,
                        onSpeak = {}
                    )
                    MultipleChoiceList(
                        options = item.options,
                        selectedIdx = session.selectedOptionIndex,
                        correctIdx = item.correctOptionIndex,
                        showResult = session.feedback != null,
                        onSelect = { idx ->
                            haptic.performHapticFeedback(
                                if (idx == item.correctOptionIndex) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                            )
                            onSelectOption(idx)
                        }
                    )
                }

                ExerciseType.ARTICLE_CHOICE -> {
                    PromptCard(
                        primaryText = word.german,
                        secondaryText = word.czech,
                        noteText = word.plural?.let { "Pl.: $it" },
                        articleBadge = null,
                        word = word,
                        showSpeak = true,
                        ttsReady = ttsReady,
                        onSpeak = { onSpeak(word) }
                    )
                    ArticleChoiceGrid(
                        selectedIdx = session.selectedOptionIndex,
                        acceptedIndices = item.acceptedOptionIndices,
                        showResult = session.feedback != null,
                        onSelect = { idx ->
                            haptic.performHapticFeedback(
                                if (idx in item.acceptedOptionIndices) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                            )
                            onSelectOption(idx)
                        }
                    )
                }

                ExerciseType.PHRASE_BUILD -> {
                    PromptCard(
                        primaryText = word.czech,
                        secondaryText = "Poskládej německou větu / frázi",
                        noteText = word.note,
                        articleBadge = null,
                        word = word,
                        showSpeak = false,
                        ttsReady = ttsReady,
                        onSpeak = {}
                    )
                    PhraseBuilderArea(
                        item = item,
                        chosenIndices = session.chosenPhraseIndices,
                        isSubmitted = session.feedback != null,
                        onToggleToken = onTogglePhraseToken,
                        onClear = onClearPhraseTokens,
                        onSubmit = onSubmitPhrase
                    )
                }

                ExerciseType.TYPING_SCAFFOLDED, ExerciseType.TYPING_FULL -> {
                    val hintStr = if (item.exerciseType == ExerciseType.TYPING_SCAFFOLDED) {
                        val firstChar = word.german.firstOrNull() ?: ""
                        "Nápověda: začíná na „$firstChar…“ (${word.german.length} znaků)"
                    } else {
                        word.wordType.czechLabel
                    }
                    PromptCard(
                        primaryText = word.czech,
                        secondaryText = hintStr,
                        noteText = word.note,
                        articleBadge = null,
                        word = word,
                        showSpeak = false,
                        ttsReady = ttsReady,
                        onSpeak = {}
                    )
                    TypingInputSection(
                        word = word,
                        typedInput = session.typedInput,
                        selectedArticlePill = session.selectedArticlePill,
                        requireArticles = settings.requireArticlesInTyping,
                        isSubmitted = session.feedback != null,
                        onTypedInputChange = onTypedInputChange,
                        onInsertUmlaut = onInsertUmlaut,
                        onSelectArticlePill = onSelectArticlePill,
                        onSubmit = {
                            keyboard?.hide()
                            onSubmitTyped()
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showMockExitConfirm) {
        AlertDialog(
            onDismissRequest = { showMockExitConfirm = false },
            title = { Text("Ukončit test nanečisto?") },
            text = { Text("Rozdělaný test nebude dokončen a neuvidíš závěrečnou známku.") },
            confirmButton = {
                Button(onClick = {
                    showMockExitConfirm = false
                    onClose()
                }) { Text("Ukončit") }
            },
            dismissButton = {
                TextButton(onClick = { showMockExitConfirm = false }) { Text("Pokračovat v testu") }
            }
        )
    }
}

@Composable
private fun IntroCardContent(
    word: VocabWord,
    ttsReady: Boolean,
    onSpeak: () -> Unit,
    onContinue: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    word.displayArticlePrefix?.let {
                        GenderArticleBadge(article = it, gender = word.gender)
                    }
                    Text(
                        text = word.wordType.czechLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SpeakButton(onClick = onSpeak, enabled = ttsReady)
            }

            Text(
                text = word.displayGerman,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            word.plural?.let { pl ->
                Text(
                    text = "Množné číslo: $pl",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = word.czech,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            word.note?.let { n ->
                Text(
                    text = "Poznámka: $n",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            word.antonymId?.let { antId ->
                VocabularyCatalog.wordById[antId]?.let { ant ->
                    Text(
                        text = "Opak (≠): ${ant.displayGerman} (${ant.czech})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }

    Button(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("Zapamatováno, pokračovat", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PromptCard(
    primaryText: String,
    secondaryText: String?,
    noteText: String?,
    articleBadge: String?,
    word: VocabWord,
    showSpeak: Boolean,
    ttsReady: Boolean,
    onSpeak: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (articleBadge != null) {
                    GenderArticleBadge(article = articleBadge, gender = word.gender)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (showSpeak) {
                    SpeakButton(onClick = onSpeak, enabled = ttsReady)
                }
            }

            Text(
                text = primaryText,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!secondaryText.isNullOrBlank()) {
                Text(
                    text = secondaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!noteText.isNullOrBlank()) {
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun MultipleChoiceList(
    options: List<String>,
    selectedIdx: Int?,
    correctIdx: Int,
    showResult: Boolean,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { idx, text ->
            val isSelected = selectedIdx == idx
            val isCorrect = idx == correctIdx

            val bg = when {
                !showResult -> MaterialTheme.colorScheme.surface
                isCorrect -> MaterialTheme.colorScheme.primaryContainer
                isSelected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            }
            val border = when {
                !showResult -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                isCorrect -> MaterialTheme.colorScheme.primary
                isSelected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !showResult) { onSelect(idx) },
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(if (showResult && (isCorrect || isSelected)) 2.dp else 1.dp, border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (showResult && isCorrect) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    } else if (showResult && isSelected) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleChoiceGrid(
    selectedIdx: Int?,
    acceptedIndices: Set<Int>,
    showResult: Boolean,
    onSelect: (Int) -> Unit
) {
    val palette = LocalGenderPalette.current
    val articles = listOf("der", "die", "das")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        articles.forEachIndexed { idx, art ->
            val isSelected = selectedIdx == idx
            val isCorrect = idx in acceptedIndices
            val fg = palette.colorForArticle(art)
            val bg = when {
                !showResult -> palette.bgForArticle(art)
                isCorrect -> MaterialTheme.colorScheme.primaryContainer
                isSelected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
            val border = when {
                !showResult -> fg.copy(alpha = 0.5f)
                isCorrect -> MaterialTheme.colorScheme.primary
                isSelected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !showResult) { onSelect(idx) },
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(2.dp, border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = art,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (!showResult) fg else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhraseBuilderArea(
    item: SessionItem,
    chosenIndices: List<Int>,
    isSubmitted: Boolean,
    onToggleToken: (Int) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tvoje věta:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isSubmitted && chosenIndices.isNotEmpty()) {
                    TextButton(onClick = onClear) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Vymazat")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            if (chosenIndices.isEmpty()) {
                Text(
                    text = "Klepni na slova níže ve správném pořadí…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chosenIndices.forEach { bankIdx ->
                        val token = item.phraseBankTokens.getOrNull(bankIdx).orEmpty()
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isSubmitted) { onToggleToken(bankIdx) },
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = token,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item.phraseBankTokens.forEachIndexed { idx, token ->
            val used = idx in chosenIndices
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isSubmitted && !used) { onToggleToken(idx) },
                color = if (used) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (used) MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = token,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }

    if (!isSubmitted) {
        Button(
            onClick = onSubmit,
            enabled = chosenIndices.size == item.phraseBankTokens.size,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Zkontrolovat", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TypingInputSection(
    word: VocabWord,
    typedInput: TextFieldValue,
    selectedArticlePill: String?,
    requireArticles: Boolean,
    isSubmitted: Boolean,
    onTypedInputChange: (TextFieldValue) -> Unit,
    onInsertUmlaut: (String) -> Unit,
    onSelectArticlePill: (String?) -> Unit,
    onSubmit: () -> Unit
) {
    if (requireArticles && word.hasSingularArticle) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Vyber člen tlačítkem nebo ho napiš přímo před slovo:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ArticleSelectorRow(
                selectedArticle = selectedArticlePill,
                onSelect = { if (!isSubmitted) onSelectArticlePill(it) }
            )
        }
    }

    OutlinedTextField(
        value = typedInput,
        onValueChange = onTypedInputChange,
        enabled = !isSubmitted,
        singleLine = true,
        label = {
            val lbl = if (requireArticles && word.hasSingularArticle) {
                if (selectedArticlePill != null) "Napiš německé slovo ($selectedArticlePill …)" else "Napiš německy (např. der Stuhl)"
            } else {
                "Napiš německý překlad"
            }
            Text(lbl)
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { if (!isSubmitted && typedInput.text.isNotBlank()) onSubmit() }
        )
    )

    if (!isSubmitted) {
        UmlautKeyboardBar(onInsert = onInsertUmlaut)
        Button(
            onClick = onSubmit,
            enabled = typedInput.text.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Zkontrolovat", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun FeedbackBanner(
    grade: AnswerGrade,
    feedbackText: String,
    word: VocabWord,
    ttsReady: Boolean,
    onSpeak: () -> Unit,
    onContinue: () -> Unit
) {
    val palette = LocalGenderPalette.current
    val (bg, fg, icon) = when (grade) {
        AnswerGrade.EXACT -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CheckCircle
        )
        AnswerGrade.ALMOST_CORRECT -> Triple(
            palette.warningBg,
            palette.warning,
            Icons.Rounded.WarningAmber
        )
        AnswerGrade.WRONG_ARTICLE, AnswerGrade.WRONG -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            Icons.Rounded.ErrorOutline
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = fg)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                SpeakButton(onClick = onSpeak, enabled = ttsReady, size = 38.dp)
            }

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = fg,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text("Pokračovat", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SessionSummaryView(
    session: VocabSessionState,
    onClose: () -> Unit,
    onPracticeMissed: () -> Unit
) {
    val pct = if (session.totalAttempts == 0) 100 else (session.correctAttempts * 100) / session.totalAttempts
    val missedWords = session.missedWordIds.mapNotNull { VocabularyCatalog.wordById[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(20.dp)
                    .size(48.dp)
            )
        }

        Text(
            text = if (session.mode == SessionMode.MOCK_TEST) "Výsledek testu nanečisto" else "Lekce dokončena!",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$pct%", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Úspěšnost", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${session.correctAttempts}/${session.totalAttempts}", style = MaterialTheme.typography.headlineMedium)
                    Text("Správně", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (session.mode == SessionMode.MOCK_TEST) {
                    val grade = LearningEngine.computeCzechGrade(session.correctAttempts, session.totalAttempts)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$grade", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
                        Text("Známka", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (missedWords.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Slovíčka, kde ses spletl/a (${missedWords.size}):",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    missedWords.forEach { w ->
                        Text(
                            text = "• ${w.displayGermanWithPlural} — ${w.czech}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onPracticeMissed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Procvičit chybová slova znovu")
            }
        }

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Zpět na přehled", style = MaterialTheme.typography.titleMedium)
        }
    }
}
