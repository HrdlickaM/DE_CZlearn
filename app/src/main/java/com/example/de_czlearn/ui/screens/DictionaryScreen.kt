package com.example.de_czlearn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.model.VocabWord
import com.example.de_czlearn.model.WordProgress
import com.example.de_czlearn.ui.DictionaryFilter
import com.example.de_czlearn.ui.components.GenderArticleBadge
import com.example.de_czlearn.ui.components.MasteryDots
import com.example.de_czlearn.ui.components.SpeakButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    query: String,
    filter: DictionaryFilter,
    results: List<VocabWord>,
    progressMap: Map<String, WordProgress>,
    selectedWord: VocabWord?,
    ttsReady: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (DictionaryFilter) -> Unit,
    onSelectWord: (VocabWord?) -> Unit,
    onSpeak: (VocabWord) -> Unit,
    onPracticeWord: (VocabWord) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Slovníček CZ ↔ DE",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                placeholder = { Text("Hledej česky nebo německy (např. kuchyň, Küche, vytah)…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Vymazat")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DictionaryFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { onFilterChange(f) },
                        label = { Text(f.labelCz) }
                    )
                }
            }

            Text(
                text = "Nalezeno ${results.size} položek",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(results, key = { it.id }) { word ->
                val progress = progressMap[word.id]
                DictionaryWordRow(
                    word = word,
                    progress = progress,
                    ttsReady = ttsReady,
                    onClick = { onSelectWord(word) },
                    onSpeak = { onSpeak(word) }
                )
            }
        }
    }

    if (selectedWord != null) {
        ModalBottomSheet(onDismissRequest = { onSelectWord(null) }) {
            WordDetailSheetContent(
                word = selectedWord,
                progress = progressMap[selectedWord.id],
                ttsReady = ttsReady,
                onSpeak = { onSpeak(selectedWord) },
                onOpenAntonym = { ant -> onSelectWord(ant) },
                onPracticeWord = { onPracticeWord(selectedWord) }
            )
        }
    }
}

@Composable
private fun DictionaryWordRow(
    word: VocabWord,
    progress: WordProgress?,
    ttsReady: Boolean,
    onClick: () -> Unit,
    onSpeak: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    word.displayArticlePrefix?.let { art ->
                        GenderArticleBadge(article = art, gender = word.gender)
                    }
                    Text(
                        text = word.german + (word.plural?.let { ", $it" } ?: ""),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = word.czech,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MasteryDots(
                    stage = progress?.stage ?: 0,
                    isWeak = progress?.isWeak == true
                )
                SpeakButton(onClick = onSpeak, enabled = ttsReady, size = 34.dp)
            }
        }
    }
}

@Composable
private fun WordDetailSheetContent(
    word: VocabWord,
    progress: WordProgress?,
    ttsReady: Boolean,
    onSpeak: () -> Unit,
    onOpenAntonym: (VocabWord) -> Unit,
    onPracticeWord: () -> Unit
) {
    val nowMs = remember(word.id, progress) { System.currentTimeMillis() }
    val nextReviewFmt = remember {
        DateTimeFormatter.ofPattern("d. M. HH:mm").withZone(ZoneId.systemDefault())
    }
    val masteryPct = progress?.masteryPercent(nowMs) ?: 0
    val category = VocabularyCatalog.categoryById[word.categoryId]
    val antonym = word.antonymId?.let { VocabularyCatalog.wordById[it] }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                word.displayArticlePrefix?.let { GenderArticleBadge(it, word.gender) }
                Text(
                    text = "${word.wordType.czechLabel} • Lekce ${word.lessonId}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SpeakButton(onClick = onSpeak, enabled = ttsReady)
        }

        Text(
            text = word.displayGermanWithPlural,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = word.czech,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        category?.let {
            Text(
                text = "Okruh: ${it.germanTitle} (${it.czechTitle})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        word.note?.let { n ->
            Text(
                text = "Poznámka: $n",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (antonym != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenAntonym(antonym) },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Opak (≠): ${antonym.displayGerman} (${antonym.czech}) →",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Personal stats card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tvoje znalost slova", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$masteryPct% (${progress?.masteryBucket?.labelCz ?: "Nové"})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { masteryPct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                val total = progress?.totalReviews ?: 0
                val correct = progress?.correctCount ?: 0
                val wrong = progress?.wrongCount ?: 0
                val artWrong = progress?.articleWrongCount ?: 0
                Text(
                    text = "Fáze učení: ${progress?.stage ?: 0}/5 • Správně: $correct/$total • Chyb: $wrong" +
                        if (artWrong > 0) " (z toho člen: $artWrong)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (progress != null && progress.nextReviewAt > 0L) {
                    val nextLabel = if (progress.nextReviewAt <= nowMs) {
                        "Teď (čeká na opakování)"
                    } else {
                        nextReviewFmt.format(Instant.ofEpochMilli(progress.nextReviewAt))
                    }
                    Text(
                        text = "Příští opakování: $nextLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick = onPracticeWord,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Procvičit toto slovíčko hned", style = MaterialTheme.typography.titleMedium)
        }
    }
}
