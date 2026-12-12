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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.domain.SessionMode
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.ui.CategoryOverview
import com.example.de_czlearn.ui.DashboardStats
import com.example.de_czlearn.ui.theme.LocalGenderPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private fun formatDaysCz(n: Int): String = when {
    n == 1 -> "1 den"
    n in 2..4 -> "$n dny"
    else -> "$n dní"
}

private fun formatWordsCountCz(n: Int): String = when {
    n == 1 -> "1 slovo s chybou"
    n in 2..4 -> "$n slova s chybami"
    else -> "$n slov s chybami"
}

@Composable
fun HomeScreen(
    stats: DashboardStats,
    settings: AppSettings,
    onToggleTheme: (currentlyDark: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onStartSmartLesson: () -> Unit,
    onStartWeakWords: () -> Unit,
    onStartMockTest: (Int?) -> Unit,
    onStartCategory: (String) -> Unit,
    onUpdateExamDate: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMockTestPicker by remember { mutableStateOf(false) }
    var showExamDatePicker by remember { mutableStateOf(false) }
    var expandLesson1 by remember { mutableStateOf(true) }
    var expandLesson2 by remember { mutableStateOf(true) }

    val lesson1Cats = remember(stats.categories) { stats.categories.filter { it.category.lessonId == 1 } }
    val lesson2Cats = remember(stats.categories) { stats.categories.filter { it.category.lessonId == 2 } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DE_CZ Learn",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${stats.masteredCount}/${stats.totalWords} slovíček zvládnuto • Připravenost ${stats.overallReadinessPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val isDarkNow = LocalGenderPalette.current.isDark
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onToggleTheme(isDarkNow) }) {
                        val icon = if (!isDarkNow) {
                            Icons.Rounded.DarkMode
                        } else {
                            Icons.Rounded.LightMode
                        }
                        Icon(icon, contentDescription = "Přepnout světlý/tmavý režim")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Nastavení")
                    }
                }
            }
        }

        // Daily goal + Streak + Exam countdown row
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Daily goal ring
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            val goalProgress = (stats.todayReviewed.toFloat() / settings.dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                            CircularProgressIndicator(
                                progress = { goalProgress },
                                modifier = Modifier.size(46.dp),
                                strokeWidth = 5.dp,
                                strokeCap = StrokeCap.Round,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${stats.todayReviewed}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Denní cíl",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${stats.todayReviewed} / ${settings.dailyGoal} odpovědí",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Streak + Exam pills
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${formatDaysCz(stats.currentStreakDays)} v řadě",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showExamDatePicker = true },
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                val examLabel = when {
                                    stats.daysUntilExam == null -> "Nastavit datum testu"
                                    stats.daysUntilExam <= 0 -> "Test je dnes!"
                                    stats.daysUntilExam == 1 -> "Test zítra!"
                                    else -> "Test za ${formatDaysCz(stats.daysUntilExam)}"
                                }
                                Text(
                                    text = examLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Hero CTA: Smart Lesson
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onStartSmartLesson),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "ADAPTIVNÍ PROCVIČOVÁNÍ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Spustit chytrou lekci",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        val infoText = buildString {
                            if (stats.dueNowCount > 0) append("${stats.dueNowCount} k opakování")
                            if (stats.weakCount > 0) {
                                if (isNotEmpty()) append(" • ")
                                append("${stats.weakCount} slabých")
                            }
                            if (isEmpty()) append("Mix nových a rozpracovaných slovíček")
                        }
                        Text(
                            text = infoText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Spustit",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(28.dp)
                        )
                    }
                }
            }
        }

        // Secondary Actions: Weak Words + Mock Test
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onStartWeakWords),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Slabá místa",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (stats.topWeakWords.isEmpty()) "Zatím bez chyb" else formatWordsCountCz(stats.topWeakWords.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showMockTestPicker = true },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            Icons.Rounded.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = SessionMode.MOCK_TEST.titleCz,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "20 otázek bez nápovědy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Lesson 1 Accordion
        item {
            LessonAccordionCard(
                title = "Lekce 1: Bydlení a volný čas",
                readinessPercent = stats.lesson1ReadinessPercent,
                categories = lesson1Cats,
                expanded = expandLesson1,
                onToggleExpand = { expandLesson1 = !expandLesson1 },
                onStartCategory = onStartCategory
            )
        }

        // Lesson 2 Accordion
        item {
            LessonAccordionCard(
                title = "Lekce 2: Pozvání, dárky a oslavy",
                readinessPercent = stats.lesson2ReadinessPercent,
                categories = lesson2Cats,
                expanded = expandLesson2,
                onToggleExpand = { expandLesson2 = !expandLesson2 },
                onStartCategory = onStartCategory
            )
        }
    }

    if (showMockTestPicker) {
        AlertDialog(
            onDismissRequest = { showMockTestPicker = false },
            title = { Text("Vyber rozsah testu nanečisto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Čeká tě 20 otázek bez nápovědy a na konci školní známka 1–5.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            showMockTestPicker = false
                            onStartMockTest(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Obě lekce dohromady") }
                    Button(
                        onClick = {
                            showMockTestPicker = false
                            onStartMockTest(1)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pouze Lekce 1 (Bydlení a volný čas)") }
                    Button(
                        onClick = {
                            showMockTestPicker = false
                            onStartMockTest(2)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pouze Lekce 2 (Pozvání a oslavy)") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMockTestPicker = false }) { Text("Zrušit") }
            }
        )
    }

    if (showExamDatePicker) {
        val today = LocalDate.now()
        val fmt = DateTimeFormatter.ofPattern("d. M. yyyy")
        AlertDialog(
            onDismissRequest = { showExamDatePicker = false },
            title = { Text("Kdy píšeš test?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Aplikace podle termínu zhustí opakování, aby ses všechna slova stihl/a naučit včas.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    listOf(1L, 3L, 5L, 7L, 14L).forEach { days ->
                        val date = today.plusDays(days)
                        Button(
                            onClick = {
                                onUpdateExamDate(date.toEpochDay())
                                showExamDatePicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Za ${formatDaysCz(days.toInt())} (${date.format(fmt)})")
                        }
                    }
                    if (settings.examDateEpochDay != null) {
                        TextButton(
                            onClick = {
                                onUpdateExamDate(null)
                                showExamDatePicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Zrušit termín testu")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExamDatePicker = false }) { Text("Zavřít") }
            }
        )
    }
}

@Composable
private fun LessonAccordionCard(
    title: String,
    readinessPercent: Int,
    categories: List<CategoryOverview>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onStartCategory: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { readinessPercent / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "$readinessPercent%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { ov ->
                        CategoryRow(ov = ov, onClick = { onStartCategory(ov.category.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    ov: CategoryOverview,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ov.category.germanTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${ov.category.czechTitle} • ${ov.masteredCount}/${ov.totalWords} zvládnuto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${ov.avgMasteryPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (ov.dueCount > 0 || ov.weakCount > 0) {
                    Text(
                        text = if (ov.weakCount > 0) "${ov.weakCount} slabých" else "${ov.dueCount} k opak.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ov.weakCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
