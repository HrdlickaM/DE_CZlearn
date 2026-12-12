package com.example.de_czlearn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.audio.AudioPlaybackState
import com.example.de_czlearn.course.AudioTranscript
import com.example.de_czlearn.course.GradedTestReport
import com.example.de_czlearn.course.ItemCheckStatus
import com.example.de_czlearn.course.TestQuestionKind
import com.example.de_czlearn.course.TextbookTestPreset
import com.example.de_czlearn.course.UserTestAnswer
import com.example.de_czlearn.domain.TextNormalizer
import com.example.de_czlearn.ui.TextbookTestState
import com.example.de_czlearn.ui.components.AssetImage
import com.example.de_czlearn.ui.components.CourseAudioPlayerBar
import com.example.de_czlearn.ui.components.UmlautKeyboardBar
import com.example.de_czlearn.ui.theme.LocalGenderPalette

@Composable
fun TextbookTestScreen(
    testState: TextbookTestState,
    audioPlaybackState: AudioPlaybackState,
    transcriptsByTrack: Map<Int, AudioTranscript>,
    onClose: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onSetAnswer: (String, UserTestAnswer) -> Unit,
    onSubmitTest: () -> Unit,
    onRetakeTest: (TextbookTestPreset) -> Unit,
    onOpenSourceExercise: (String) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekAudio: (Int) -> Unit,
    onRewind5s: () -> Unit,
    onToggleSpeed: () -> Unit
) {
    val report = testState.report
    if (report != null) {
        TestReportView(
            preset = testState.preset,
            report = report,
            onClose = onClose,
            onRetake = { onRetakeTest(testState.preset) },
            onOpenExercise = onOpenSourceExercise
        )
        return
    }

    val q = testState.currentQuestion ?: return
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showContext by remember(q.uid) { mutableStateOf(true) }

    // Keep cursor-preserving TextFieldValue per question UID
    val textFieldMap = remember(testState.questions) { mutableStateMapOf<String, TextFieldValue>() }
    val savedText = (testState.answers[q.uid] as? UserTestAnswer.TextAnswer)?.text.orEmpty()
    val curTextValue = textFieldMap[q.uid] ?: TextFieldValue(
        text = savedText,
        selection = TextRange(savedText.length)
    )

    val isTypingQuestion = q.kind is TestQuestionKind.FillTyping || q.kind is TestQuestionKind.ImageLabel
    val answeredCount = testState.answers.count { (_, ans) ->
        when (ans) {
            is UserTestAnswer.ChoiceAnswer -> ans.selectedKeys.isNotEmpty()
            is UserTestAnswer.TextAnswer -> ans.text.isNotBlank()
        }
    }

    val pillsState = rememberLazyListState()
    LaunchedEffect(testState.currentIndex) {
        if (testState.currentIndex in testState.questions.indices) {
            pillsState.animateScrollToItem(testState.currentIndex)
        }
    }

    BackHandler(enabled = true) {
        if (answeredCount > 0) showExitConfirm = true else onClose()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        topBar = {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { if (answeredCount > 0) showExitConfirm = true else onClose() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Ukončit test")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(testState.preset.titleCz, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Otázka ${testState.currentIndex + 1}/${testState.questions.size} • Zodpovězeno $answeredCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showSubmitConfirm = true }) {
                        Text("Odevzdat", fontWeight = FontWeight.Bold)
                    }
                }

                // Question number navigator pills
                LazyRow(state = pillsState, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(testState.questions) { idx, item ->
                        val ans = testState.answers[item.uid]
                        val isAnswered = when (ans) {
                            is UserTestAnswer.ChoiceAnswer -> ans.selectedKeys.isNotEmpty()
                            is UserTestAnswer.TextAnswer -> ans.text.isNotBlank()
                            null -> false
                        }
                        val isCurrent = idx == testState.currentIndex
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onSelectIndex(idx) },
                            shape = CircleShape,
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isTypingQuestion) {
                        UmlautKeyboardBar(onInsert = { snippet ->
                            val (newText, newCursor) = TextNormalizer.insertAtSelection(
                                text = curTextValue.text,
                                start = curTextValue.selection.start,
                                end = curTextValue.selection.end,
                                snippet = snippet
                            )
                            val updated = TextFieldValue(newText, TextRange(newCursor))
                            textFieldMap[q.uid] = updated
                            onSetAnswer(q.uid, UserTestAnswer.TextAnswer(newText))
                        })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSelectIndex(testState.currentIndex - 1) },
                            enabled = testState.currentIndex > 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Předchozí")
                        }
                        if (testState.currentIndex < testState.questions.lastIndex) {
                            Button(
                                onClick = { onSelectIndex(testState.currentIndex + 1) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Další")
                            }
                        } else {
                            Button(
                                onClick = { showSubmitConfirm = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Odevzdat test")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val bodyScroll = rememberScrollState()
        LaunchedEffect(q.uid) {
            bodyScroll.scrollTo(0)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(bodyScroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            // Metadata pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = q.skillCategory,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${q.sourceLabel} • ${q.points} b.",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Audio player (transcript hidden during exam!)
            q.audioTrack?.let { tr ->
                CourseAudioPlayerBar(
                    tracks = listOf(tr),
                    playbackState = audioPlaybackState,
                    transcriptsByTrack = transcriptsByTrack,
                    allowTranscript = false,
                    isTtsFallback = false,
                    audioRawLabel = "Track $tr",
                    onPlayTrack = onPlayTrack,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekAudio,
                    onRewind5s = onRewind5s,
                    onToggleSpeed = onToggleSpeed,
                    resetKey = q.uid
                )
            }

            // Collapsible context text (e.g. email / ad / cloze passage)
            q.contextText?.let { ctx ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showContext = !showContext },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Výchozí text", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Icon(if (showContext) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(visible = showContext) {
                            Text(ctx, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }

            q.imagePath?.let { path ->
                AssetImage(
                    assetPath = path,
                    contentDescription = q.instruction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }

            // Instruction & Question Body
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(q.instruction, style = MaterialTheme.typography.titleMedium)

                    when (val kind = q.kind) {
                        is TestQuestionKind.SingleChoice -> {
                            val selected = (testState.answers[q.uid] as? UserTestAnswer.ChoiceAnswer)?.selectedKeys ?: emptySet()
                            kind.options.forEach { opt ->
                                val isSel = opt.key in selected
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSetAnswer(q.uid, UserTestAnswer.ChoiceAnswer(setOf(opt.key))) },
                                    color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (isSel) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        opt.imagePath?.let { AssetImage(it, opt.text, modifier = Modifier.size(56.dp), allowZoom = false) }
                                        val lbl = if (opt.text == opt.key) opt.key else "${opt.key}) ${opt.text}"
                                        Text(lbl, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }

                        is TestQuestionKind.MultiChoice -> {
                            val selected = (testState.answers[q.uid] as? UserTestAnswer.ChoiceAnswer)?.selectedKeys ?: emptySet()
                            kind.options.forEach { opt ->
                                val isSel = opt.key in selected
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val next = if (isSel) selected - opt.key else selected + opt.key
                                            onSetAnswer(q.uid, UserTestAnswer.ChoiceAnswer(next))
                                        },
                                    color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(checked = isSel, onCheckedChange = null)
                                        opt.imagePath?.let { AssetImage(it, opt.text, modifier = Modifier.size(56.dp), allowZoom = false) }
                                        val lbl = if (opt.text == opt.key) opt.key else "${opt.key}) ${opt.text}"
                                        Text(lbl, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }

                        is TestQuestionKind.MatchPick -> {
                            Text(kind.prompt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            val selected = (testState.answers[q.uid] as? UserTestAnswer.ChoiceAnswer)?.selectedKeys ?: emptySet()
                            kind.choices.forEach { ch ->
                                val isSel = ch.key in selected
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSetAnswer(q.uid, UserTestAnswer.ChoiceAnswer(setOf(ch.key))) },
                                    color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    val lbl = if (ch.text == ch.key) ch.key else "${ch.key}: ${ch.text}"
                                    Text(lbl, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }

                        is TestQuestionKind.FillTyping -> {
                            if (kind.promptBefore.isNotBlank()) {
                                Text(kind.promptBefore, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                            if (kind.promptAfter.isNotBlank()) {
                                Text(kind.promptAfter, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (kind.wordBankHints.isNotEmpty()) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    kind.wordBankHints.forEach { wb ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val tf = TextFieldValue(wb, TextRange(wb.length))
                                                    textFieldMap[q.uid] = tf
                                                    onSetAnswer(q.uid, UserTestAnswer.TextAnswer(wb))
                                                },
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(wb, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = curTextValue,
                                onValueChange = { tf ->
                                    textFieldMap[q.uid] = tf
                                    onSetAnswer(q.uid, UserTestAnswer.TextAnswer(tf.text))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                label = { Text("Tvoje odpověď") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        is TestQuestionKind.ImageLabel -> {
                            Text(kind.prompt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (kind.chipBank.isNotEmpty()) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    kind.chipBank.forEach { w ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val tf = TextFieldValue(w, TextRange(w.length))
                                                    textFieldMap[q.uid] = tf
                                                    onSetAnswer(q.uid, UserTestAnswer.TextAnswer(w))
                                                },
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(w, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = curTextValue,
                                onValueChange = { tf ->
                                    textFieldMap[q.uid] = tf
                                    onSetAnswer(q.uid, UserTestAnswer.TextAnswer(tf.text))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                label = { Text("Napiš odpověď") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Odevzdat test?") },
            text = {
                Text("Zodpovězeno $answeredCount z ${testState.questions.size} otázek. Po odevzdání se test oboduje a oznámkuje.")
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    onSubmitTest()
                }) { Text("Odevzdat a obodovat") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Zpět k testu") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Ukončit test?") },
            text = { Text("Máš vyplněno $answeredCount otázek. Pokud test ukončíš, dosavadní odpovědi se zahodí.") },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    onClose()
                }) { Text("Ukončit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Pokračovat v testu") }
            }
        )
    }
}

@Composable
private fun TestReportView(
    preset: TextbookTestPreset,
    report: GradedTestReport,
    onClose: () -> Unit,
    onRetake: () -> Unit,
    onOpenExercise: (String) -> Unit
) {
    val palette = LocalGenderPalette.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(
                        Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(40.dp)
                    )
                }
                Text(preset.titleCz, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            }
        }

        // Grade + Points Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${report.grade}", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Známka", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${report.totalPoints}/${report.maxPoints}", style = MaterialTheme.typography.headlineLarge)
                        Text("Body", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${report.percent}%", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.secondary)
                        Text("Úspěšnost", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Skill Breakdown
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Body podle oblastí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    report.skillBreakdown.forEach { sb ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(sb.skill, style = MaterialTheme.typography.bodyMedium)
                                Text("${sb.earnedPoints}/${sb.maxPoints} b. (${sb.percent}%)", style = MaterialTheme.typography.labelLarge)
                            }
                            LinearProgressIndicator(
                                progress = { sb.percent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRetake,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Nový test") }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Zpět do učebnice") }
            }
        }

        item {
            Text("Přehled odpovědí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        itemsIndexed(report.questionResults) { idx, item ->
            val color = when (item.status) {
                ItemCheckStatus.CORRECT -> MaterialTheme.colorScheme.primary
                ItemCheckStatus.ALMOST -> palette.warning
                ItemCheckStatus.INCORRECT, ItemCheckStatus.UNANSWERED -> MaterialTheme.colorScheme.error
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenExercise(item.question.sourceExerciseId) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}. ${item.question.sourceLabel} • ${item.earnedPoints}/${item.maxPoints} b.",
                            style = MaterialTheme.typography.labelLarge,
                            color = color
                        )
                        Icon(
                            if (item.earnedPoints == item.maxPoints) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(item.question.instruction, style = MaterialTheme.typography.bodyMedium)
                    Text("Tvoje odpověď: ${item.userAnswerDisplay}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.earnedPoints < item.maxPoints) {
                        Text("Správně: ${item.expectedDisplay}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    } else if (item.status == ItemCheckStatus.ALMOST) {
                        Text("Přesný tvar (pozor na přehlásku/překlep): ${item.expectedDisplay}", style = MaterialTheme.typography.labelMedium, color = palette.warning)
                    }
                    Text(
                        text = "Klepnutím otevřeš zdrojové cvičení →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
