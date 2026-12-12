package com.example.de_czlearn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.audio.AudioPlaybackState
import com.example.de_czlearn.course.AudioTranscript
import com.example.de_czlearn.course.CatMode
import com.example.de_czlearn.course.CourseAnswerChecker
import com.example.de_czlearn.course.CourseExercise
import com.example.de_czlearn.course.CourseExercisePayload
import com.example.de_czlearn.course.CourseMedia
import com.example.de_czlearn.course.CourseStimulus
import com.example.de_czlearn.course.ItemCheckStatus
import com.example.de_czlearn.domain.TextNormalizer
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.ui.components.AssetImage
import com.example.de_czlearn.ui.components.CourseAudioPlayerBar
import com.example.de_czlearn.ui.components.SpeakButton
import com.example.de_czlearn.ui.components.UmlautKeyboardBar
import com.example.de_czlearn.ui.theme.LocalGenderPalette

@Composable
fun CourseExerciseScreen(
    exercise: CourseExercise,
    settings: AppSettings,
    ttsReady: Boolean,
    audioPlaybackState: AudioPlaybackState,
    transcriptsByTrack: Map<Int, AudioTranscript>,
    hasPrev: Boolean,
    hasNext: Boolean,
    onBack: () -> Unit,
    onNavigateDelta: (Int) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekAudio: (Int) -> Unit,
    onRewind5s: () -> Unit,
    onToggleSpeed: () -> Unit,
    onSpeakGerman: (String) -> Unit,
    onRecordCheck: (exerciseId: String, score: Int, maxScore: Int, completed: Boolean) -> Unit
) {
    val textAnswers = remember(exercise.id) { mutableStateMapOf<String, TextFieldValue>() }
    val choiceAnswers = remember(exercise.id) { mutableStateMapOf<String, Set<String>>() }
    var focusedFieldKey by remember(exercise.id) { mutableStateOf<String?>(null) }

    var isChecked by remember(exercise.id) { mutableStateOf(false) }
    var checkStatuses by remember(exercise.id) { mutableStateOf<Map<String, ItemCheckStatus>>(emptyMap()) }
    var expectedDisplayMap by remember(exercise.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var scorePair by remember(exercise.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var globalHintLevel by remember(exercise.id) { mutableIntStateOf(0) }
    var resetCounter by remember(exercise.id) { mutableIntStateOf(0) }

    val orderedEditableKeys = remember(exercise.id) {
        when (val p = exercise.payload) {
            is CourseExercisePayload.FillBlankPayload -> p.items.flatMap { item ->
                when {
                    item.subBlanks.isNotEmpty() -> item.subBlanks.mapIndexedNotNull { idx, sb ->
                        if (sb.exampleGiven) null else "${item.key}_$idx"
                    }
                    !item.exampleGiven && item.acceptedAnswers.isNotEmpty() -> listOf(item.key)
                    else -> emptyList()
                }
            }
            is CourseExercisePayload.ImageLabelingPayload -> p.items.filter { !it.exampleGiven }.flatMap { item ->
                if (p.dualFields) listOf(item.key, "${item.key}_sec") else listOf(item.key)
            }
            is CourseExercisePayload.SentenceBuilderPayload -> p.items.filter { !it.exampleGiven }.map { it.key }
            is CourseExercisePayload.ErrorCorrectionPayload -> p.items.filter { !it.exampleGiven }.map { it.key }
            is CourseExercisePayload.CrosswordPayload -> p.rows.filter { !it.exampleGiven }.map { "${it.number}" }
            is CourseExercisePayload.MatchingPayload -> if (p.isFreeTyping) p.items.filter { !it.exampleGiven }.map { it.key } else emptyList()
            is CourseExercisePayload.StudyPromptPayload -> buildList {
                addAll(p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.map { it.key })
                if (p.kind == com.example.de_czlearn.course.StudyKind.WRITING_PROMPT) add("_free_write")
            }
            else -> emptyList()
        }
    }
    val hasTextInputs = orderedEditableKeys.isNotEmpty()
    val hasHintableTargets = remember(exercise.id) {
        when (val p = exercise.payload) {
            is CourseExercisePayload.FillBlankPayload,
            is CourseExercisePayload.ImageLabelingPayload,
            is CourseExercisePayload.SentenceBuilderPayload,
            is CourseExercisePayload.ErrorCorrectionPayload,
            is CourseExercisePayload.CrosswordPayload -> true
            is CourseExercisePayload.MatchingPayload -> p.isFreeTyping
            is CourseExercisePayload.StudyPromptPayload -> p.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            else -> false
        }
    }

    fun getTextValue(key: String): TextFieldValue = textAnswers[key] ?: TextFieldValue("")

    fun insertUmlautIntoFocused(snippet: String) {
        val targetKey = focusedFieldKey?.takeIf { it in orderedEditableKeys }
            ?: orderedEditableKeys.firstOrNull { textAnswers[it]?.text.isNullOrEmpty() }
            ?: orderedEditableKeys.firstOrNull()
            ?: return
        val cur = getTextValue(targetKey)
        val (newText, newCursor) = TextNormalizer.insertAtSelection(
            text = cur.text,
            start = cur.selection.start,
            end = cur.selection.end,
            snippet = snippet
        )
        textAnswers[targetKey] = TextFieldValue(newText, TextRange(newCursor))
    }

    fun resetExercise() {
        textAnswers.clear()
        choiceAnswers.clear()
        focusedFieldKey = null
        globalHintLevel = 0
        resetCounter++
        isChecked = false
        checkStatuses = emptyMap()
        expectedDisplayMap = emptyMap()
        scorePair = null
    }

    fun performCheck() {
        val (statuses, expected, score, max) = evaluateExercise(
            exercise = exercise,
            textAnswers = textAnswers,
            choiceAnswers = choiceAnswers,
            strictDiacritics = settings.strictDiacritics
        )
        checkStatuses = statuses
        expectedDisplayMap = expected
        scorePair = score to max
        isChecked = true
        onRecordCheck(exercise.id, score, max, max == 0 || score * 2 >= max)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zpět")
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "L${exercise.lesson} • ${exercise.book.shortLabel} ${exercise.section}${exercise.exerciseNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = exercise.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                }
                Row {
                    IconButton(onClick = { onNavigateDelta(-1) }, enabled = hasPrev) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Předchozí cvičení")
                    }
                    IconButton(onClick = { onNavigateDelta(1) }, enabled = hasNext) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Další cvičení")
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasTextInputs && !isChecked) {
                        UmlautKeyboardBar(onInsert = ::insertUmlautIntoFocused)
                    }

                    if (isChecked && scorePair != null && scorePair!!.second > 0) {
                        val (sc, mx) = scorePair!!
                        val pct = (sc * 100) / mx.coerceAtLeast(1)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (pct >= 60) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Výsledek: $sc / $mx ($pct%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (pct >= 80) "Výborně!" else if (pct >= 60) "Dobrá práce" else "Zkus projít chyby",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isChecked) {
                            if (exercise.isAutoCheckable) {
                                if (hasHintableTargets) {
                                    OutlinedButton(
                                        onClick = {
                                            globalHintLevel = (globalHintLevel + 1).coerceAtMost(2)
                                        },
                                        enabled = globalHintLevel < 2,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (globalHintLevel == 0) "Nápověda" else if (globalHintLevel == 1) "Více" else "Nápověda max")
                                    }
                                }
                                Button(
                                    onClick = ::performCheck,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Zkontrolovat", style = MaterialTheme.typography.titleMedium)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        isChecked = true
                                        onRecordCheck(exercise.id, 0, 0, true)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Označit jako splněné", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = ::resetExercise,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Zkusit znovu")
                            }
                            if (hasNext) {
                                Button(
                                    onClick = { onNavigateDelta(1) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Další cvičení")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(exercise.id) {
            scrollState.scrollTo(0)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            // Instruction Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = exercise.instruction,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    exercise.crossRef?.let { ref ->
                        Text(
                            text = "Odkaz v učebnici: $ref • str. ${exercise.pageBook}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Audio Player Bar
            CourseAudioPlayerBar(
                tracks = exercise.audioTrackNumbers,
                playbackState = audioPlaybackState,
                transcriptsByTrack = transcriptsByTrack,
                allowTranscript = true,
                isTtsFallback = exercise.isTtsAudioFallback,
                audioRawLabel = exercise.audioTrackRaw,
                onPlayTrack = onPlayTrack,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekAudio,
                onRewind5s = onRewind5s,
                onToggleSpeed = onToggleSpeed,
                resetKey = exercise.id,
                ttsReady = ttsReady,
                onSpeakFallback = {
                    val sample = buildTtsSummaryForExercise(exercise)
                    if (sample.isNotBlank()) onSpeakGerman(sample)
                }
            )

            // Stimuli (emails, ads, tipp boxes, etc.)
            exercise.stimuli.forEach { st ->
                StimulusCard(stimulus = st, ttsReady = ttsReady, onSpeak = onSpeakGerman)
            }

            // Grammar Box / Redemittel Box
            exercise.grammarBoxText?.let { gText ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = gText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (exercise.redemittelBoxLines.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Užitečné fráze (Redemittel)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        exercise.redemittelBoxLines.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                SpeakButton(onClick = { onSpeakGerman(line) }, enabled = ttsReady, size = 30.dp)
                            }
                        }
                    }
                }
            }

            // Show exercise-level media that is not already rendered inside individual items
            val unrenderedMedia = remember(exercise.id) {
                val rendered = collectRenderedMediaPaths(exercise.payload)
                exercise.media.filter { it.assetPath !in rendered }
            }
            if (unrenderedMedia.isNotEmpty()) {
                MediaGalleryStrip(media = unrenderedMedia)
            }

            // Interactive Exercise Body
            when (val payload = exercise.payload) {
                is CourseExercisePayload.MultipleChoicePayload -> MultipleChoiceWidget(
                    payload = payload,
                    choiceAnswers = choiceAnswers,
                    isChecked = isChecked,
                    statuses = checkStatuses
                )

                is CourseExercisePayload.FillBlankPayload -> FillBlankWidget(
                    payload = payload,
                    struckWords = exercise.struckWordBank,
                    textAnswers = textAnswers,
                    focusedKey = focusedFieldKey,
                    orderedEditableKeys = orderedEditableKeys,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.MatchingPayload -> MatchingWidget(
                    payload = payload,
                    resetCounter = resetCounter,
                    choiceAnswers = choiceAnswers,
                    textAnswers = textAnswers,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.ImageLabelingPayload -> ImageLabelingWidget(
                    payload = payload,
                    textAnswers = textAnswers,
                    focusedKey = focusedFieldKey,
                    orderedEditableKeys = orderedEditableKeys,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.CategorizationPayload -> CategorizationWidget(
                    payload = payload,
                    choiceAnswers = choiceAnswers,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.SentenceBuilderPayload -> SentenceBuilderWidget(
                    payload = payload,
                    struckWords = exercise.struckWordBank,
                    textAnswers = textAnswers,
                    focusedKey = focusedFieldKey,
                    orderedEditableKeys = orderedEditableKeys,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.ErrorCorrectionPayload -> ErrorCorrectionWidget(
                    payload = payload,
                    textAnswers = textAnswers,
                    choiceAnswers = choiceAnswers,
                    onFocusField = { focusedFieldKey = it },
                    onClearFocusIfKey = { k -> if (focusedFieldKey == k) focusedFieldKey = null },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap
                )

                is CourseExercisePayload.CrosswordPayload -> CrosswordWidget(
                    payload = payload,
                    textAnswers = textAnswers,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses
                )

                is CourseExercisePayload.StudyPromptPayload -> StudyPromptWidget(
                    payload = payload,
                    ttsReady = ttsReady,
                    textAnswers = textAnswers,
                    onFocusField = { focusedFieldKey = it },
                    hintLevel = globalHintLevel,
                    isChecked = isChecked,
                    statuses = checkStatuses,
                    expectedMap = expectedDisplayMap,
                    onSpeak = onSpeakGerman
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// =========================================================================
// Stimuli & Media Helpers
// =========================================================================

@Composable
private fun StimulusCard(stimulus: CourseStimulus, ttsReady: Boolean, onSpeak: (String) -> Unit) {
    val isTip = stimulus.type == "tipp" || stimulus.type == "grammar_hint"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isTip) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isTip) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val header = stimulus.title ?: stimulus.heading ?: when (stimulus.type) {
                "email" -> "E-mail"
                "apartment_ad" -> "Inzerát bytu"
                "advertisement" -> "Inzerát"
                "internet_listing" -> "Informace na internetu"
                "cloze_passage" -> "Text k doplnění"
                else -> null
            }
            if (!header.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = header,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isTip) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    stimulus.body?.let { b ->
                        SpeakButton(onClick = { onSpeak(b) }, enabled = ttsReady, size = 32.dp)
                    }
                }
            }
            if (!stimulus.from.isNullOrBlank() || !stimulus.to.isNullOrBlank() || !stimulus.subject.isNullOrBlank()) {
                val meta = listOfNotNull(
                    stimulus.from?.let { "Od: $it" },
                    stimulus.to?.let { "Komu: $it" },
                    stimulus.subject?.let { "Předmět: $it" }
                ).joinToString(" • ")
                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            stimulus.body?.let { body ->
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            stimulus.extraLines.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodyMedium)
            }
            stimulus.contact?.let { c ->
                Text(c, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun MediaGalleryStrip(media: List<CourseMedia>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        media.forEach { m ->
            AssetImage(
                assetPath = m.assetPath,
                contentDescription = m.description,
                modifier = Modifier.size(width = 180.dp, height = 135.dp)
            )
        }
    }
}

// =========================================================================
// 9 Interactive Exercise Widgets
// =========================================================================

@Composable
private fun MultipleChoiceWidget(
    payload: CourseExercisePayload.MultipleChoicePayload,
    choiceAnswers: MutableMap<String, Set<String>>,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        payload.items.forEach { item ->
            val userSelected = choiceAnswers[item.key] ?: emptySet()
            val selected = if (item.exampleGiven) {
                item.exampleAnswers
            } else {
                userSelected + item.exampleAnswers
            }
            val status = statuses[item.key]

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, status))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = (if (item.exampleGiven) "Vzor: " else "") + item.prompt,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadgeIcon(isChecked && !item.exampleGiven, status)
                    }

                    item.imagePath?.let { path ->
                        AssetImage(path, item.prompt, modifier = Modifier.fillMaxWidth().height(150.dp))
                    }

                    item.options.forEach { opt ->
                        val isLockedExample = !item.exampleGiven && opt.key in item.exampleAnswers
                        val isOptSelected = opt.key in selected
                        val isOptCorrect = opt.key in item.correctAnswers
                        val bg = when {
                            isChecked && isOptCorrect -> MaterialTheme.colorScheme.primaryContainer
                            isChecked && isOptSelected && !isOptCorrect -> MaterialTheme.colorScheme.errorContainer
                            isOptSelected -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isChecked && !item.exampleGiven && !isLockedExample) {
                                    if (payload.isMultiSelect) {
                                        val next = if (opt.key in userSelected) userSelected - opt.key else userSelected + opt.key
                                        choiceAnswers[item.key] = next
                                    } else {
                                        choiceAnswers[item.key] = setOf(opt.key)
                                    }
                                },
                            color = bg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (payload.isMultiSelect) {
                                    Checkbox(
                                        checked = isOptSelected,
                                        onCheckedChange = null
                                    )
                                }
                                opt.imagePath?.let { img ->
                                    AssetImage(img, opt.text, modifier = Modifier.size(64.dp), allowZoom = false)
                                }
                                val baseLabel = if (opt.text == opt.key) opt.key else "${opt.key}) ${opt.text}"
                                val displayLabel = if (isLockedExample) "$baseLabel (vzor)" else baseLabel
                                Text(displayLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FillBlankWidget(
    payload: CourseExercisePayload.FillBlankPayload,
    struckWords: Set<String>,
    textAnswers: MutableMap<String, TextFieldValue>,
    focusedKey: String?,
    orderedEditableKeys: List<String>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    WordBankStrip(
        wordBank = payload.wordBank,
        struckWords = struckWords,
        textAnswers = textAnswers,
        focusedKey = focusedKey,
        orderedEditableKeys = orderedEditableKeys,
        isChecked = isChecked
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            if (item.subBlanks.isNotEmpty()) {
                val editableSubs = item.subBlanks.mapIndexedNotNull { i, sb ->
                    if (sb.exampleGiven) null else statuses["${item.key}_$i"]
                }
                val aggregateStatus = when {
                    !isChecked || editableSubs.isEmpty() -> null
                    editableSubs.all { it == ItemCheckStatus.CORRECT } -> ItemCheckStatus.CORRECT
                    editableSubs.all { it == ItemCheckStatus.CORRECT || it == ItemCheckStatus.ALMOST } -> ItemCheckStatus.ALMOST
                    else -> ItemCheckStatus.INCORRECT
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, statusBorderColor(isChecked && editableSubs.isNotEmpty(), aggregateStatus))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                item.speaker?.let { sp ->
                                    Text(sp, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                }
                                item.label?.let { lbl ->
                                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(item.promptBefore, style = MaterialTheme.typography.bodyLarge)
                            }
                            StatusBadgeIcon(isChecked && editableSubs.isNotEmpty(), aggregateStatus)
                        }
                        item.subBlanks.forEachIndexed { idx, sb ->
                            if (sb.exampleGiven) {
                                Text(
                                    text = "Vzor (${sb.label ?: "Mezera ${idx + 1}"}): ${sb.exampleAnswer.orEmpty()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                val subKey = "${item.key}_$idx"
                                val st = statuses[subKey]
                                val hintText = if (hintLevel > 0 && sb.acceptedAnswers.isNotEmpty()) {
                                    CourseAnswerChecker.buildGentleHint(sb.acceptedAnswers.first(), hintLevel)
                                } else null
                                OutlinedTextField(
                                    value = textAnswers[subKey] ?: TextFieldValue(""),
                                    onValueChange = { if (!isChecked) textAnswers[subKey] = it },
                                    enabled = !isChecked,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                    label = { Text(hintText ?: (sb.label ?: "Mezera ${idx + 1}")) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (it.isFocused) onFocusField(subKey) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                                    Text(
                                        text = "Správně: ${expectedMap[subKey].orEmpty()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                                    Text(
                                        text = "Téměř správně (přehláska/překlep): ${expectedMap[subKey].orEmpty()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LocalGenderPalette.current.warning
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val st = statuses[item.key]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, st))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                item.speaker?.let { sp ->
                                    Text(sp, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                }
                                item.label?.let { lbl ->
                                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                if (item.promptBefore.isNotBlank()) {
                                    Text(item.promptBefore, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                            StatusBadgeIcon(isChecked && !item.exampleGiven && item.acceptedAnswers.isNotEmpty(), st)
                        }

                        if (item.exampleGiven) {
                            item.exampleAnswer?.let { exAns ->
                                Text("Vzor: $exAns", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        } else if (item.acceptedAnswers.isNotEmpty()) {
                            val hintText = if (hintLevel > 0) {
                                CourseAnswerChecker.buildGentleHint(item.acceptedAnswers.first(), hintLevel)
                            } else null
                            OutlinedTextField(
                                value = textAnswers[item.key] ?: TextFieldValue(""),
                                onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                                enabled = !isChecked,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                label = { Text(hintText ?: "Doplň odpověď") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                                shape = RoundedCornerShape(12.dp)
                            )
                            if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                                Text(
                                    text = "Správně: ${expectedMap[item.key].orEmpty()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                                Text(
                                    text = "Téměř správně (přehláska/překlep): ${expectedMap[item.key].orEmpty()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LocalGenderPalette.current.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordBankStrip(
    wordBank: List<String>,
    struckWords: Set<String>,
    textAnswers: MutableMap<String, TextFieldValue>,
    focusedKey: String?,
    orderedEditableKeys: List<String>,
    isChecked: Boolean
) {
    if (wordBank.isEmpty()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nabídka slov (klepni pro doplnění):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                wordBank.forEach { word ->
                    val isStruck = word in struckWords
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isChecked && !isStruck) {
                                val targetKey = focusedKey?.takeIf { it in orderedEditableKeys }
                                    ?: orderedEditableKeys.firstOrNull { textAnswers[it]?.text.isNullOrBlank() }
                                    ?: orderedEditableKeys.firstOrNull()
                                if (targetKey != null) {
                                    textAnswers[targetKey] = TextFieldValue(word, TextRange(word.length))
                                }
                            },
                        color = if (isStruck) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = word,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (isStruck) TextDecoration.LineThrough else null,
                            color = if (isStruck) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchingWidget(
    payload: CourseExercisePayload.MatchingPayload,
    resetCounter: Int,
    choiceAnswers: MutableMap<String, Set<String>>,
    textAnswers: MutableMap<String, TextFieldValue>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    var activeItemKey by remember(payload, resetCounter) {
        mutableStateOf(payload.items.firstOrNull { !it.exampleGiven }?.key)
    }

    if (!payload.isFreeTyping && payload.choices.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Klepni na řádek níže a vyber k němu shodu:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    payload.choices.forEach { ch ->
                        val label = if (ch.text == ch.key) ch.key else "${ch.key}: ${ch.text}"
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isChecked) {
                                    val target = activeItemKey ?: payload.items.firstOrNull { !it.exampleGiven }?.key
                                    if (target != null) {
                                        choiceAnswers[target] = setOf(ch.key)
                                        val nextUnfilled = payload.items.firstOrNull {
                                            !it.exampleGiven && it.key != target && choiceAnswers[it.key].isNullOrEmpty()
                                        }
                                        if (nextUnfilled != null) activeItemKey = nextUnfilled.key
                                    }
                                },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val st = statuses[item.key]
            val isActive = activeItemKey == item.key && !isChecked && !item.exampleGiven
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isChecked && !item.exampleGiven && !payload.isFreeTyping) {
                        activeItemKey = item.key
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (isActive) 2.dp else 1.dp,
                    if (isActive) MaterialTheme.colorScheme.secondary else statusBorderColor(isChecked && !item.exampleGiven, st)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.prompt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        StatusBadgeIcon(isChecked && !item.exampleGiven, st)
                    }

                    item.imagePath?.let { path ->
                        AssetImage(path, item.prompt, modifier = Modifier.fillMaxWidth().height(130.dp))
                    }

                    if (item.exampleGiven) {
                        Text("Vzor: ${item.exampleAnswer.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    } else if (payload.isFreeTyping) {
                        val hintText = if (hintLevel > 0 && item.acceptedAnswers.isNotEmpty()) {
                            CourseAnswerChecker.buildGentleHint(item.acceptedAnswers.first(), hintLevel)
                        } else null
                        OutlinedTextField(
                            value = textAnswers[item.key] ?: TextFieldValue(""),
                            onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                            enabled = !isChecked,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            label = { Text(hintText ?: "Doplň") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        val chosenKey = choiceAnswers[item.key]?.firstOrNull()
                        val chosenChoice = payload.choices.firstOrNull { it.key == chosenKey }
                        val display = chosenChoice?.let {
                            if (it.text == it.key) it.key else "${it.key}: ${it.text}"
                        } ?: "Klepni na možnost výše…"
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (chosenKey != null) 0.7f else 0.25f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = display,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (chosenKey != null) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (isChecked && !item.exampleGiven && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                        Text(
                            text = "Správně: ${expectedMap[item.key].orEmpty()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (isChecked && !item.exampleGiven && st == ItemCheckStatus.ALMOST) {
                        Text(
                            text = "Téměř správně (přehláska/překlep): ${expectedMap[item.key].orEmpty()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = LocalGenderPalette.current.warning
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageLabelingWidget(
    payload: CourseExercisePayload.ImageLabelingPayload,
    textAnswers: MutableMap<String, TextFieldValue>,
    focusedKey: String?,
    orderedEditableKeys: List<String>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    payload.sharedImage?.let { img ->
        AssetImage(
            assetPath = img.assetPath,
            contentDescription = img.description,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        )
    }

    if (payload.wordBank.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            payload.wordBank.forEach { w ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isChecked) {
                            val targetKey = focusedKey?.takeIf { it in orderedEditableKeys }
                                ?: orderedEditableKeys.firstOrNull { textAnswers[it]?.text.isNullOrBlank() }
                                ?: orderedEditableKeys.firstOrNull()
                            if (targetKey != null) {
                                textAnswers[targetKey] = TextFieldValue(w, TextRange(w.length))
                            }
                        },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(w, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val stPrimary = statuses[item.key]
            val stSec = statuses["${item.key}_sec"]
            val combinedStatus = if (payload.dualFields) {
                when {
                    !isChecked || item.exampleGiven -> null
                    stPrimary == ItemCheckStatus.INCORRECT || stPrimary == ItemCheckStatus.UNANSWERED ||
                        stSec == ItemCheckStatus.INCORRECT || stSec == ItemCheckStatus.UNANSWERED -> ItemCheckStatus.INCORRECT
                    stPrimary == ItemCheckStatus.ALMOST || stSec == ItemCheckStatus.ALMOST -> ItemCheckStatus.ALMOST
                    stPrimary == ItemCheckStatus.CORRECT && stSec == ItemCheckStatus.CORRECT -> ItemCheckStatus.CORRECT
                    else -> stPrimary ?: stSec
                }
            } else {
                stPrimary
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, combinedStatus))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.imagePath?.let { path ->
                        AssetImage(path, item.prompt, modifier = Modifier.fillMaxWidth().height(150.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusBadgeIcon(isChecked && !item.exampleGiven, combinedStatus)
                    }

                    if (item.exampleGiven) {
                        Text("Vzor: ${item.examplePrimary.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        item.exampleSecondary?.let {
                            Text("Vzor 2: $it", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        val hint1 = if (hintLevel > 0 && item.acceptedPrimary.isNotEmpty()) {
                            CourseAnswerChecker.buildGentleHint(item.acceptedPrimary.first(), hintLevel)
                        } else null
                        OutlinedTextField(
                            value = textAnswers[item.key] ?: TextFieldValue(""),
                            onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                            enabled = !isChecked,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            label = { Text(hint1 ?: if (payload.dualFields) payload.columnLabels.first else "Popisek / odpověď") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (isChecked && (stPrimary == ItemCheckStatus.INCORRECT || stPrimary == ItemCheckStatus.UNANSWERED)) {
                            Text("Správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        } else if (isChecked && stPrimary == ItemCheckStatus.ALMOST) {
                            Text("Téměř správně (přehláska/překlep): ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                        }

                        if (payload.dualFields) {
                            val secKey = "${item.key}_sec"
                            val hint2 = if (hintLevel > 0 && item.acceptedSecondary.isNotEmpty()) {
                                CourseAnswerChecker.buildGentleHint(item.acceptedSecondary.first(), hintLevel)
                            } else null
                            OutlinedTextField(
                                value = textAnswers[secKey] ?: TextFieldValue(""),
                                onValueChange = { if (!isChecked) textAnswers[secKey] = it },
                                enabled = !isChecked,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                label = { Text(hint2 ?: payload.columnLabels.second) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (it.isFocused) onFocusField(secKey) },
                                shape = RoundedCornerShape(12.dp)
                            )
                            if (isChecked && (stSec == ItemCheckStatus.INCORRECT || stSec == ItemCheckStatus.UNANSWERED)) {
                                Text("Správně (${payload.columnLabels.second}): ${expectedMap[secKey].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            } else if (isChecked && stSec == ItemCheckStatus.ALMOST) {
                                Text("Téměř správně (${payload.columnLabels.second}): ${expectedMap[secKey].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategorizationWidget(
    payload: CourseExercisePayload.CategorizationPayload,
    choiceAnswers: MutableMap<String, Set<String>>,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val selected = choiceAnswers[item.key] ?: emptySet()
            val st = statuses[item.key]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, st))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (payload.mode == CatMode.HIGHLIGHT_WORDS) {
                        val tokens = item.prompt.split(Regex("\\s+")).filter { it.isNotBlank() }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Klepni na správná slova ve větě:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadgeIcon(isChecked && !item.exampleGiven, st)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tokens.forEachIndexed { tIdx, tok ->
                                val tokKey = "${tIdx}_$tok"
                                val isTokSel = tokKey in selected
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isChecked && !item.exampleGiven) {
                                            choiceAnswers[item.key] = if (isTokSel) selected - tokKey else selected + tokKey
                                        },
                                    color = if (isTokSel) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(tok, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        }
                        if (item.exampleGiven) {
                            Text("Vzor: ${item.exampleAnswer.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadgeIcon(isChecked && !item.exampleGiven, st)
                        }
                        val opts = item.options.ifEmpty { payload.categories }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            opts.forEach { opt ->
                                val isSel = opt in selected || (item.exampleGiven && opt == item.exampleAnswer)
                                val isRight = opt in item.acceptedAnswers
                                val bg = when {
                                    isChecked && isRight -> MaterialTheme.colorScheme.primaryContainer
                                    isChecked && isSel && !isRight -> MaterialTheme.colorScheme.errorContainer
                                    isSel -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isChecked && !item.exampleGiven) {
                                            choiceAnswers[item.key] = setOf(opt)
                                        },
                                    color = bg,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                                }
                            }
                        }
                        if (item.exampleGiven && !item.exampleAnswer.isNullOrBlank() && item.exampleAnswer !in opts) {
                            Text("Vzor: ${item.exampleAnswer}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (isChecked && !item.exampleGiven && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                        Text("Správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    } else if (isChecked && !item.exampleGiven && st == ItemCheckStatus.ALMOST) {
                        Text("Téměř správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                    }
                }
            }
        }
    }
}

@Composable
private fun SentenceBuilderWidget(
    payload: CourseExercisePayload.SentenceBuilderPayload,
    struckWords: Set<String>,
    textAnswers: MutableMap<String, TextFieldValue>,
    focusedKey: String?,
    orderedEditableKeys: List<String>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    WordBankStrip(
        wordBank = payload.wordBank,
        struckWords = struckWords,
        textAnswers = textAnswers,
        focusedKey = focusedKey,
        orderedEditableKeys = orderedEditableKeys,
        isChecked = isChecked
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val st = statuses[item.key]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, st))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.imagePath?.let { path ->
                        AssetImage(path, item.prompt, modifier = Modifier.fillMaxWidth().height(130.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.prompt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        StatusBadgeIcon(isChecked && !item.exampleGiven, st)
                    }
                    if (item.exampleGiven) {
                        Text("Vzor: ${item.exampleAnswer.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    } else {
                        val hint = if (hintLevel > 0 && item.acceptedAnswers.isNotEmpty()) {
                            CourseAnswerChecker.buildGentleHint(item.acceptedAnswers.first(), hintLevel)
                        } else null
                        OutlinedTextField(
                            value = textAnswers[item.key] ?: TextFieldValue(""),
                            onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                            enabled = !isChecked,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            label = { Text(hint ?: (item.answerPrefix?.let { "$it …" } ?: "Napiš větu / tvar")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                            Text("Správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                            Text("Téměř správně (přehláska/překlep): ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorCorrectionWidget(
    payload: CourseExercisePayload.ErrorCorrectionPayload,
    textAnswers: MutableMap<String, TextFieldValue>,
    choiceAnswers: MutableMap<String, Set<String>>,
    onFocusField: (String) -> Unit,
    onClearFocusIfKey: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val st = statuses[item.key]
            val markedOk = "richtig" in (choiceAnswers[item.key] ?: emptySet())
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !item.exampleGiven, st))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.imagePath?.let { path ->
                        AssetImage(path, item.text, modifier = Modifier.fillMaxWidth().height(150.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        StatusBadgeIcon(isChecked && !item.exampleGiven, st)
                    }
                    item.highlightedError?.takeIf { it.isNotBlank() }?.let { errToken ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Chybná část: $errToken",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (item.exampleGiven) {
                        Text("Vzor: ${item.exampleAnswer.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    } else {
                        if (item.canBeCorrect) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isChecked) {
                                        if (markedOk) {
                                            choiceAnswers.remove(item.key)
                                        } else {
                                            choiceAnswers[item.key] = setOf("richtig")
                                            onClearFocusIfKey(item.key)
                                        }
                                    },
                                color = if (markedOk) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (markedOk) "✓ Označeno jako správné" else "Řádek je bez chyby (✓)",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (!markedOk) {
                            val hint = if (hintLevel > 0 && item.acceptedAnswers.isNotEmpty()) {
                                CourseAnswerChecker.buildGentleHint(item.acceptedAnswers.first(), hintLevel)
                            } else null
                            OutlinedTextField(
                                value = textAnswers[item.key] ?: TextFieldValue(""),
                                onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                                enabled = !isChecked,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                label = { Text(hint ?: "Oprava") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                            Text("Správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                            Text("Téměř správně (přehláska/překlep): ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrosswordWidget(
    payload: CourseExercisePayload.CrosswordPayload,
    textAnswers: MutableMap<String, TextFieldValue>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.rows.forEach { row ->
            val key = "${row.number}"
            val typed = if (row.exampleGiven) row.answer else (textAnswers[key]?.text.orEmpty())
            val st = statuses[key]

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && !row.exampleGiven, st))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${row.number}. ${row.clue} (${row.length})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        StatusBadgeIcon(isChecked && !row.exampleGiven, st)
                    }

                    // Letter cells preview with shaded solution column
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0 until row.length) {
                            val isSolCol = i == row.solutionCharIndex
                            val preChar = row.prefilled[i]
                            val ch = typed.getOrNull(i)?.let { if (it == 'ß') "ß" else it.uppercase() } ?: preChar ?: ""
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(
                                        when {
                                            isSolCol -> MaterialTheme.colorScheme.primaryContainer
                                            preChar != null -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> MaterialTheme.colorScheme.background
                                        },
                                        RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSolCol || preChar != null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSolCol) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (!row.exampleGiven) {
                        val hint = if (hintLevel > 0) CourseAnswerChecker.buildGentleHint(row.answer, hintLevel) else null
                        OutlinedTextField(
                            value = textAnswers[key] ?: TextFieldValue(""),
                            onValueChange = { if (!isChecked && it.text.length <= row.length + 2) textAnswers[key] = it },
                            enabled = !isChecked,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            label = { Text(hint ?: "Napiš slovo (${row.length} písmen)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocusField(key) },
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                            Text("Správně: ${row.answer}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                            Text("Téměř správně (přehláska/překlep): ${row.answer}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                        }
                    }
                }
            }
        }

        if (isChecked) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Tajenka (Lösungswort): ${payload.solutionWord}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StudyPromptWidget(
    payload: CourseExercisePayload.StudyPromptPayload,
    ttsReady: Boolean,
    textAnswers: MutableMap<String, TextFieldValue>,
    onFocusField: (String) -> Unit,
    hintLevel: Int,
    isChecked: Boolean,
    statuses: Map<String, ItemCheckStatus>,
    expectedMap: Map<String, String>,
    onSpeak: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.items.forEach { item ->
            val st = statuses[item.key]
            val checkable = !item.exampleGiven && item.acceptedAnswers.isNotEmpty()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusBorderColor(isChecked && checkable, st))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.imagePath?.let { path ->
                        AssetImage(path, item.title, modifier = Modifier.fillMaxWidth().height(160.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (item.prompt.isNotBlank()) {
                                SpeakButton(onClick = { onSpeak(item.prompt) }, enabled = ttsReady, size = 32.dp)
                            }
                            StatusBadgeIcon(isChecked && checkable, st)
                        }
                    }
                    if (item.prompt.isNotBlank()) {
                        Text(item.prompt, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (item.exampleGiven) {
                        item.exampleAnswer?.let { ex ->
                            Text("Vzor: $ex", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else if (checkable) {
                        val hint = if (hintLevel > 0) CourseAnswerChecker.buildGentleHint(item.acceptedAnswers.first(), hintLevel) else null
                        OutlinedTextField(
                            value = textAnswers[item.key] ?: TextFieldValue(""),
                            onValueChange = { if (!isChecked) textAnswers[item.key] = it },
                            enabled = !isChecked,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            label = { Text(hint ?: "Odpověď") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocusField(item.key) },
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (isChecked && (st == ItemCheckStatus.INCORRECT || st == ItemCheckStatus.UNANSWERED)) {
                            Text("Vzorová odpověď: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        } else if (isChecked && st == ItemCheckStatus.ALMOST) {
                            Text("Téměř správně: ${expectedMap[item.key].orEmpty()}", style = MaterialTheme.typography.labelLarge, color = LocalGenderPalette.current.warning)
                        }
                    }
                }
            }
        }

        if (payload.kind == com.example.de_czlearn.course.StudyKind.WRITING_PROMPT) {
            OutlinedTextField(
                value = textAnswers["_free_write"] ?: TextFieldValue(""),
                onValueChange = { if (!isChecked) textAnswers["_free_write"] = it },
                enabled = !isChecked,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                minLines = 4,
                label = { Text("Tvoje poznámka / text v němčině") },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onFocusField("_free_write") },
                shape = RoundedCornerShape(14.dp)
            )
            if (isChecked && !payload.modelAnswer.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Vzorové řešení:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(payload.modelAnswer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// =========================================================================
// Check / Evaluation Helpers
// =========================================================================

private data class QuadEval(
    val statuses: Map<String, ItemCheckStatus>,
    val expected: Map<String, String>,
    val score: Int,
    val maxScore: Int
)

private fun evaluateExercise(
    exercise: CourseExercise,
    textAnswers: Map<String, TextFieldValue>,
    choiceAnswers: Map<String, Set<String>>,
    strictDiacritics: Boolean
): QuadEval {
    val statuses = LinkedHashMap<String, ItemCheckStatus>()
    val expected = LinkedHashMap<String, String>()
    var score = 0
    var maxScore = 0

    fun recordText(key: String, accepted: List<String>) {
        if (accepted.isEmpty()) return
        maxScore++
        val st = CourseAnswerChecker.checkTextAnswer(textAnswers[key]?.text.orEmpty(), accepted, strictDiacritics)
        statuses[key] = st
        expected[key] = accepted.joinToString(" / ")
        if (st == ItemCheckStatus.CORRECT || st == ItemCheckStatus.ALMOST) score++
    }

    when (val p = exercise.payload) {
        is CourseExercisePayload.MultipleChoicePayload -> {
            p.items.filter { !it.exampleGiven && it.correctAnswers.isNotEmpty() }.forEach { item ->
                maxScore++
                val rawChosen = choiceAnswers[item.key] ?: emptySet()
                val effectiveChosen = if (rawChosen.isEmpty()) emptySet() else rawChosen + item.exampleAnswers
                val ok = effectiveChosen == item.correctAnswers
                statuses[item.key] = when {
                    rawChosen.isEmpty() -> ItemCheckStatus.UNANSWERED
                    ok -> ItemCheckStatus.CORRECT
                    else -> ItemCheckStatus.INCORRECT
                }
                expected[item.key] = item.correctAnswers.joinToString(", ")
                if (ok) score++
            }
        }

        is CourseExercisePayload.FillBlankPayload -> {
            p.items.forEach { item ->
                if (item.subBlanks.isNotEmpty()) {
                    item.subBlanks.forEachIndexed { idx, sb ->
                        if (!sb.exampleGiven) recordText("${item.key}_$idx", sb.acceptedAnswers)
                    }
                } else if (!item.exampleGiven) {
                    recordText(item.key, item.acceptedAnswers)
                }
            }
        }

        is CourseExercisePayload.MatchingPayload -> {
            p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                if (p.isFreeTyping) {
                    recordText(item.key, item.acceptedAnswers)
                } else {
                    maxScore++
                    val chosen = choiceAnswers[item.key]?.firstOrNull().orEmpty()
                    val ok = item.acceptedAnswers.any { it.equals(chosen, ignoreCase = true) }
                    statuses[item.key] = when {
                        chosen.isEmpty() -> ItemCheckStatus.UNANSWERED
                        ok -> ItemCheckStatus.CORRECT
                        else -> ItemCheckStatus.INCORRECT
                    }
                    expected[item.key] = item.acceptedAnswers.joinToString(" / ")
                    if (ok) score++
                }
            }
        }

        is CourseExercisePayload.ImageLabelingPayload -> {
            p.items.filter { !it.exampleGiven }.forEach { item ->
                recordText(item.key, item.acceptedPrimary)
                if (p.dualFields) {
                    recordText("${item.key}_sec", item.acceptedSecondary)
                }
            }
        }

        is CourseExercisePayload.CategorizationPayload -> {
            p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                maxScore++
                val chosenSet = choiceAnswers[item.key] ?: emptySet()
                val ok = if (p.mode == CatMode.HIGHLIGHT_WORDS) {
                    val chosenWords = chosenSet
                        .sortedBy { it.substringBefore("_").toIntOrNull() ?: Int.MAX_VALUE }
                        .joinToString(" ") { it.substringAfter("_").trim('.', ',', '?', '!') }
                    CourseAnswerChecker.checkTextAnswer(chosenWords, item.acceptedAnswers, strictDiacritics) == ItemCheckStatus.CORRECT
                } else {
                    val chosen = chosenSet.firstOrNull().orEmpty()
                    item.acceptedAnswers.any { it.equals(chosen, ignoreCase = true) }
                }
                statuses[item.key] = when {
                    chosenSet.isEmpty() -> ItemCheckStatus.UNANSWERED
                    ok -> ItemCheckStatus.CORRECT
                    else -> ItemCheckStatus.INCORRECT
                }
                expected[item.key] = item.acceptedAnswers.joinToString(" / ")
                if (ok) score++
            }
        }

        is CourseExercisePayload.SentenceBuilderPayload -> {
            p.items.filter { !it.exampleGiven }.forEach { item ->
                recordText(item.key, item.acceptedAnswers)
            }
        }

        is CourseExercisePayload.ErrorCorrectionPayload -> {
            p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                maxScore++
                val markedOk = "richtig" in (choiceAnswers[item.key] ?: emptySet())
                val ansText = if (markedOk) "richtig" else textAnswers[item.key]?.text.orEmpty()
                val st = CourseAnswerChecker.checkTextAnswer(ansText, item.acceptedAnswers, strictDiacritics)
                statuses[item.key] = st
                expected[item.key] = item.acceptedAnswers.first()
                if (st == ItemCheckStatus.CORRECT || st == ItemCheckStatus.ALMOST) score++
            }
        }

        is CourseExercisePayload.CrosswordPayload -> {
            p.rows.filter { !it.exampleGiven && it.answer.isNotBlank() }.forEach { row ->
                recordText("${row.number}", listOf(row.answer))
            }
        }

        is CourseExercisePayload.StudyPromptPayload -> {
            p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                recordText(item.key, item.acceptedAnswers)
            }
        }
    }
    return QuadEval(statuses, expected, score, maxScore)
}

@Composable
private fun statusBorderColor(show: Boolean, status: ItemCheckStatus?): androidx.compose.ui.graphics.Color {
    if (!show || status == null) return MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    return when (status) {
        ItemCheckStatus.CORRECT -> MaterialTheme.colorScheme.primary
        ItemCheckStatus.ALMOST -> LocalGenderPalette.current.warning
        ItemCheckStatus.INCORRECT, ItemCheckStatus.UNANSWERED -> MaterialTheme.colorScheme.error
    }
}

@Composable
private fun StatusBadgeIcon(show: Boolean, status: ItemCheckStatus?) {
    if (!show || status == null) return
    when (status) {
        ItemCheckStatus.CORRECT -> Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        ItemCheckStatus.ALMOST -> Icon(Icons.Rounded.CheckCircle, null, tint = LocalGenderPalette.current.warning, modifier = Modifier.size(20.dp))
        ItemCheckStatus.INCORRECT, ItemCheckStatus.UNANSWERED -> Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
    }
}

private fun collectRenderedMediaPaths(payload: CourseExercisePayload): Set<String> {
    return when (payload) {
        is CourseExercisePayload.MatchingPayload -> payload.items.mapNotNull { it.imagePath }.toSet()
        is CourseExercisePayload.ImageLabelingPayload ->
            (listOfNotNull(payload.sharedImage?.assetPath) + payload.items.mapNotNull { it.imagePath }).toSet()
        is CourseExercisePayload.SentenceBuilderPayload -> payload.items.mapNotNull { it.imagePath }.toSet()
        is CourseExercisePayload.ErrorCorrectionPayload -> payload.items.mapNotNull { it.imagePath }.toSet()
        is CourseExercisePayload.StudyPromptPayload -> payload.items.mapNotNull { it.imagePath }.toSet()
        else -> emptySet()
    }
}

private fun buildTtsSummaryForExercise(exercise: CourseExercise): String {
    return when (val p = exercise.payload) {
        is CourseExercisePayload.FillBlankPayload -> p.items.mapNotNull {
            val ans = it.acceptedAnswers.firstOrNull() ?: it.exampleAnswer
            ans
        }.joinToString(". ")
        is CourseExercisePayload.MultipleChoicePayload -> p.items.joinToString(". ") { it.prompt }
        is CourseExercisePayload.StudyPromptPayload -> p.items.joinToString(". ") { it.prompt }
        else -> exercise.title
    }
}
