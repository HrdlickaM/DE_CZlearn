package com.example.de_czlearn.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.course.BookType
import com.example.de_czlearn.course.CourseCatalog
import com.example.de_czlearn.course.CourseExercise
import com.example.de_czlearn.course.CourseSection
import com.example.de_czlearn.course.ExerciseProgress
import com.example.de_czlearn.course.TextbookTestPreset
import com.example.de_czlearn.course.TextbookTestResult
import com.example.de_czlearn.ui.CourseBookFilter
import com.example.de_czlearn.ui.CourseQuickFilter

@Composable
fun TextbookHubScreen(
    catalog: CourseCatalog?,
    catalogError: String?,
    selectedLesson: Int,
    bookFilter: CourseBookFilter,
    quickFilter: CourseQuickFilter,
    exerciseProgress: Map<String, ExerciseProgress>,
    testResults: List<TextbookTestResult>,
    onSelectLesson: (Int) -> Unit,
    onSelectBookFilter: (CourseBookFilter) -> Unit,
    onSelectQuickFilter: (CourseQuickFilter) -> Unit,
    onRetryLoadCatalog: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onStartTest: (TextbookTestPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    if (catalog == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (catalogError != null) {
                    Text(
                        text = "Nepodařilo se načíst učebnici",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = catalogError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onRetryLoadCatalog) {
                        Text("Zkusit znovu")
                    }
                } else {
                    CircularProgressIndicator()
                    Text("Načítám učebnici a cvičení…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        return
    }

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }

    val completedTotal = remember(catalog, exerciseProgress) {
        catalog.exercises.count { exerciseProgress[it.id]?.completed == true }
    }

    val sectionProgressById = remember(catalog, exerciseProgress) {
        catalog.sections.associate { sec ->
            val done = sec.exercises.count { exerciseProgress[it.id]?.completed == true }
            sec.id to (done to sec.exercises.size)
        }
    }

    val filteredSections = remember(catalog, selectedLesson, bookFilter, quickFilter, exerciseProgress) {
        catalog.sections
            .filter { sec ->
                sec.lesson == selectedLesson && when (bookFilter) {
                    CourseBookFilter.ALL -> true
                    CourseBookFilter.KURSBUCH -> sec.book == BookType.KURSBUCH
                    CourseBookFilter.UEBUNGSBUCH -> sec.book == BookType.UEBUNGSBUCH
                }
            }
            .mapNotNull { sec ->
                val exs = sec.exercises.filter { ex ->
                    when (quickFilter) {
                        CourseQuickFilter.ALL -> true
                        CourseQuickFilter.UNFINISHED -> exerciseProgress[ex.id]?.completed != true
                        CourseQuickFilter.AUDIO -> ex.audioTrackNumbers.isNotEmpty() || ex.isTtsAudioFallback
                        CourseQuickFilter.CHECKABLE -> ex.isAutoCheckable
                    }
                }
                if (exs.isEmpty()) null else sec.copy(exercises = exs)
            }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Učebnice & Pracovní sešit", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "$completedTotal / ${catalog.exercises.size} cvičení splněno • Lekce 11 a 12",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Graded Tests Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Souhrnné testy na body a známku",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(TextbookTestPreset.entries) { preset ->
                        val latest = testResults.firstOrNull { it.testId == preset.id }
                        TestPresetCard(
                            preset = preset,
                            latestResult = latest,
                            onClick = { onStartTest(preset) }
                        )
                    }
                }
            }
        }

        // Lesson switcher + filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        11 to "Lekce 11: Oslavy & Dativ",
                        12 to "Lekce 12: Bydlení & Poloha"
                    ).forEach { (lessonNum, title) ->
                        val selected = selectedLesson == lessonNum
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectLesson(lessonNum) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                            )
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CourseBookFilter.entries) { bf ->
                        FilterChip(
                            selected = bookFilter == bf,
                            onClick = { onSelectBookFilter(bf) },
                            label = { Text(bf.labelCz) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CourseQuickFilter.entries) { qf ->
                        FilterChip(
                            selected = quickFilter == qf,
                            onClick = { onSelectQuickFilter(qf) },
                            label = { Text(qf.labelCz) }
                        )
                    }
                }
            }
        }

        if (filteredSections.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "Pro zvolený filtr tu nejsou žádná cvičení.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredSections, key = { it.id }) { section ->
                val isExpanded = expandedSections[section.id] ?: (section.book == BookType.UEBUNGSBUCH)
                val (doneInSec, totalInSec) = sectionProgressById[section.id] ?: (0 to section.exercises.size)
                SectionCard(
                    section = section,
                    completedCount = doneInSec,
                    totalCount = totalInSec,
                    expanded = isExpanded,
                    progressMap = exerciseProgress,
                    onToggleExpand = { expandedSections[section.id] = !isExpanded },
                    onOpenExercise = onOpenExercise
                )
            }
        }
    }
}

@Composable
private fun TestPresetCard(
    preset: TextbookTestPreset,
    latestResult: TextbookTestResult?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${preset.questionCount} otázek",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (latestResult != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Známka ${latestResult.grade} (${latestResult.percent}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(
                text = preset.titleCz,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = preset.subtitleCz,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun SectionCard(
    section: CourseSection,
    completedCount: Int,
    totalCount: Int,
    expanded: Boolean,
    progressMap: Map<String, ExerciseProgress>,
    onToggleExpand: () -> Unit,
    onOpenExercise: (String) -> Unit
) {
    val progressRatio = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (section.book == BookType.UEBUNGSBUCH) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = section.book.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (section.book == BookType.UEBUNGSBUCH) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${section.code} • ${section.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$completedCount/$totalCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    section.exercises.forEach { ex ->
                        ExerciseRow(
                            exercise = ex,
                            progress = progressMap[ex.id],
                            onClick = { onOpenExercise(ex.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseRow(
    exercise: CourseExercise,
    progress: ExerciseProgress?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${exercise.exerciseNumber}. ${exercise.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "str. ${exercise.pageBook}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (exercise.audioTrackNumbers.isNotEmpty() || exercise.isTtsAudioFallback) {
                        Icon(
                            Icons.Rounded.Headphones,
                            contentDescription = "Poslech",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (exercise.media.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = "Obrázky",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (exercise.isAutoCheckable) {
                        Text(
                            text = "✓ kontrola",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (progress?.completed == true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (progress.maxScore > 0) {
                        Text(
                            text = "${progress.bestScore}/${progress.maxScore}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Hotovo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
