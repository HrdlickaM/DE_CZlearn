package com.example.de_czlearn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.course.CourseCatalog
import com.example.de_czlearn.course.ExerciseProgress
import com.example.de_czlearn.course.TextbookTestResult
import com.example.de_czlearn.data.GrammarCatalog
import com.example.de_czlearn.model.GrammarTopicStat
import com.example.de_czlearn.model.VocabWord
import com.example.de_czlearn.ui.DashboardStats

@Composable
fun StatsScreen(
    stats: DashboardStats,
    grammarStats: Map<String, GrammarTopicStat>,
    courseCatalog: CourseCatalog?,
    exerciseProgress: Map<String, ExerciseProgress>,
    testResults: List<TextbookTestResult>,
    onStartWeakWords: () -> Unit,
    onOpenWord: (VocabWord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Statistiky & Pokrok", style = MaterialTheme.typography.headlineMedium)
        }

        // Readiness Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { stats.overallReadinessPercent / 100f },
                            modifier = Modifier.size(82.dp),
                            strokeWidth = 8.dp,
                            strokeCap = StrokeCap.Round,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${stats.overallReadinessPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Připravenost na test", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LessonBar("Lekce 1 (Bydlení)", stats.lesson1ReadinessPercent)
                        LessonBar("Lekce 2 (Oslavy)", stats.lesson2ReadinessPercent)
                    }
                }
            }
        }

        // Quick metric tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Přesnost", "${stats.overallAccuracyPercent}%", Modifier.weight(1f))
                MetricBox("Odpovědí", "${stats.totalReviewsAllTime}", Modifier.weight(1f))
                MetricBox("Nejlepší série", "${stats.bestStreakDays} d.", Modifier.weight(1f))
            }
        }

        // Distribution stacked bar
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rozložení slovíček (${stats.totalWords} celkem)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val total = stats.totalWords.coerceAtLeast(1).toFloat()
                    val segments = listOf(
                        Triple("Zvládnuto", stats.masteredCount, MaterialTheme.colorScheme.primary),
                        Triple("Procvičuji", stats.practicingCount, MaterialTheme.colorScheme.secondary),
                        Triple("Učím se", stats.learningCount, MaterialTheme.colorScheme.tertiary),
                        Triple("Problémové", stats.weakCount, MaterialTheme.colorScheme.error),
                        Triple("Nové", stats.newCount, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                    ) {
                        segments.forEach { (_, count, color) ->
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(count / total)
                                        .height(14.dp)
                                        .background(color)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        segments.forEach { (label, count, color) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text("$count", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // 14-day activity bar chart
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Aktivita za posledních 14 dní", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val maxVal = (stats.last14Days.maxOfOrNull { it.reviewedCount } ?: 0).coerceAtLeast(10)
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    val cornerPx = with(LocalDensity.current) { 3.dp.toPx() }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val count = stats.last14Days.size.coerceAtLeast(1)
                        val slotW = size.width / count
                        val barW = slotW * 0.56f
                        stats.last14Days.forEachIndexed { idx, day ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                            val h = (day.reviewedCount.toFloat() / maxVal) * size.height
                            if (h > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Dnes procvičeno: ${stats.todayReviewed} • Úspěšnost dnes: ${stats.todayAccuracyPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Top weak words
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nejchybovější slovíčka", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (stats.topWeakWords.isNotEmpty()) {
                            Button(onClick = onStartWeakWords, shape = RoundedCornerShape(10.dp)) {
                                Text("Procvičit")
                            }
                        }
                    }
                    if (stats.topWeakWords.isEmpty()) {
                        Text(
                            text = "Zatím nemáš žádná chybová slovíčka. Jakmile se někde spleteš, objeví se tady pro rychlé zopakování.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        stats.topWeakWords.forEach { (word, prog) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenWord(word) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(word.displayGerman, style = MaterialTheme.typography.titleMedium)
                                    Text(word.czech, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${prog.wrongCount} chyb (${(prog.errorRate * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Textbook & Graded Tests Summary
        item {
            val totalEx = courseCatalog?.exercises?.size ?: 0
            val doneEx = courseCatalog?.exercises?.count { exerciseProgress[it.id]?.completed == true } ?: 0
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Učebnice & Souhrnné testy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            text = if (totalEx > 0) "$doneEx / $totalEx" else "—",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (totalEx == 0) 0f else doneEx.toFloat() / totalEx },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    if (testResults.isEmpty()) {
                        Text(
                            text = "Zatím jsi neabsolvoval/a žádný souhrnný test z učebnice.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        testResults.take(5).forEach { tr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    text = "Známka ${tr.grade} • ${tr.score}/${tr.maxScore} b. (${tr.percent}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Grammar readiness
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gramatika podle okruhů", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    GrammarCatalog.topics.forEach { topic ->
                        val st = grammarStats[topic.id]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = topic.czechSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (st != null && st.attempts > 0) "${st.accuracyPercent}% (${st.correct}/${st.attempts})" else "Nezkoušeno",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (st != null && st.attempts > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Category breakdown
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Přehled všech témat (${stats.categories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    stats.categories.forEach { ov ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("L${ov.category.lessonId}: ${ov.category.germanTitle}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text("${ov.avgMasteryPercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { ov.avgMasteryPercent / 100f },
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
    }
}

@Composable
private fun LessonBar(label: String, percent: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text("$percent%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun MetricBox(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
