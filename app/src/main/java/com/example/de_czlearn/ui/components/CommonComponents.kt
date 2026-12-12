package com.example.de_czlearn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.de_czlearn.model.Gender
import com.example.de_czlearn.ui.theme.LocalGenderPalette

@Composable
fun GenderArticleBadge(
    article: String,
    gender: Gender,
    modifier: Modifier = Modifier
) {
    val palette = LocalGenderPalette.current
    val fg = palette.colorFor(gender)
    val bg = palette.bgFor(gender)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Text(
            text = article,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MasteryDots(
    stage: Int,
    isWeak: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        isWeak -> MaterialTheme.colorScheme.error
        stage >= 5 -> MaterialTheme.colorScheme.primary
        stage >= 3 -> MaterialTheme.colorScheme.secondary
        stage >= 1 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    val inactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            Box(
                modifier = Modifier
                    .width(if (i == stage) 10.dp else 7.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (i <= stage) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
fun SpeakButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.secondary
        )
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Přehrát německou výslovnost",
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun UmlautKeyboardBar(
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val chars = listOf("ä", "ö", "ü", "ß", "Ä", "Ö", "Ü")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chars.forEach { ch ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onInsert(ch) },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = ch,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ArticleSelectorRow(
    selectedArticle: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGenderPalette.current
    val options = listOf("der", "die", "das")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { art ->
            val isSelected = selectedArticle == art
            val fg = palette.colorForArticle(art)
            val bg = if (isSelected) palette.bgForArticle(art) else MaterialTheme.colorScheme.surfaceVariant
            val borderColor = if (isSelected) fg else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(if (isSelected) null else art) },
                color = bg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = art,
                        color = if (isSelected) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun WechselpraepositionenDiagram(
    modifier: Modifier = Modifier
) {
    val boxColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dotColor = MaterialTheme.colorScheme.primary
    val preps = listOf("an", "auf", "in", "hinter", "vor", "über", "unter", "neben", "zwischen")

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Vizuální přehled předložek (Wechselpräpositionen)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))

            val rows = preps.chunked(3)
            rows.forEachIndexed { rIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { prep ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(12.dp)
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Canvas(modifier = Modifier.size(width = 64.dp, height = 42.dp)) {
                                val dashPx = 5.dp.toPx()
                                val gapPx = 4.dp.toPx()
                                val cornerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                val stroke = Stroke(width = 2.dp.toPx())
                                val dashed = Stroke(
                                    width = 1.8.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx))
                                )
                                val r = size.height * 0.13f
                                val boxW = size.width * 0.42f
                                val boxH = size.height * 0.56f
                                val cx = size.width / 2f
                                val cy = size.height / 2f

                                when (prep) {
                                    "an" -> {
                                        val left = cx - boxW * 0.62f
                                        val top = cy - boxH / 2f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(left + boxW + r * 0.95f, cy))
                                    }
                                    "auf" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH * 0.28f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(cx, top - r * 0.95f))
                                    }
                                    "in" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH / 2f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r * 1.15f, Offset(cx, cy), style = dashed)
                                        drawCircle(dotColor.copy(alpha = 0.25f), r * 0.85f, Offset(cx, cy))
                                    }
                                    "hinter" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH * 0.35f
                                        drawCircle(dotColor, r * 1.1f, Offset(cx, top + r * 0.15f), style = dashed)
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                    }
                                    "vor" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH * 0.6f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(cx, top + boxH - r * 0.1f))
                                    }
                                    "über" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH * 0.18f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(cx, top - r * 1.9f))
                                    }
                                    "unter" -> {
                                        val left = cx - boxW / 2f
                                        val top = cy - boxH * 0.78f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(cx, top + boxH + r * 1.6f))
                                    }
                                    "neben" -> {
                                        val left = cx - boxW * 0.8f
                                        val top = cy - boxH / 2f
                                        drawRoundRect(boxColor, Offset(left, top), Size(boxW, boxH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(left + boxW + r * 2.1f, cy))
                                    }
                                    "zwischen" -> {
                                        val smallW = size.width * 0.27f
                                        val smallH = size.height * 0.48f
                                        val top = cy - smallH / 2f
                                        drawRoundRect(boxColor, Offset(4.dp.toPx(), top), Size(smallW, smallH), cornerR, style = stroke)
                                        drawCircle(dotColor, r, Offset(cx, cy))
                                        drawRoundRect(boxColor, Offset(size.width - smallW - 4.dp.toPx(), top), Size(smallW, smallH), cornerR, style = stroke)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = prep,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                if (rIdx < rows.lastIndex) {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
