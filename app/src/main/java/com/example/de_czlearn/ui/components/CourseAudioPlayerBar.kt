package com.example.de_czlearn.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.audio.AudioPlaybackState
import com.example.de_czlearn.course.AudioTranscript
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseAudioPlayerBar(
    tracks: List<Int>,
    playbackState: AudioPlaybackState,
    transcriptsByTrack: Map<Int, AudioTranscript>,
    allowTranscript: Boolean,
    isTtsFallback: Boolean,
    audioRawLabel: String?,
    onPlayTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onRewind5s: () -> Unit,
    onToggleSpeed: () -> Unit,
    modifier: Modifier = Modifier,
    resetKey: Any = tracks,
    ttsReady: Boolean = true,
    onSpeakFallback: (() -> Unit)? = null
) {
    if (tracks.isEmpty() && !isTtsFallback) return

    var selectedTrack by remember(resetKey, tracks) { mutableStateOf(tracks.firstOrNull()) }
    var showTranscript by remember(resetKey, tracks) { mutableStateOf(false) }

    val activeTrack = if (playbackState.trackNumber in tracks) playbackState.trackNumber else selectedTrack
    val isCurrentLoaded = activeTrack != null && playbackState.trackNumber == activeTrack
    val duration = if (isCurrentLoaded) playbackState.durationMs.coerceAtLeast(1) else 1
    val position = if (isCurrentLoaded) playbackState.positionMs.coerceIn(0, duration) else 0
    var draggingPos by remember(activeTrack, isCurrentLoaded) { mutableStateOf<Float?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTtsFallback) {
                            "Německý poslech (TTS ${audioRawLabel.orEmpty()})"
                        } else {
                            "Nahrávka z učebnice (${audioRawLabel ?: "Track ${activeTrack ?: ""}"})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isTtsFallback) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleSpeed),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (playbackState.speed < 0.95f) "0.8×" else "1.0×",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isTtsFallback) {
                if (onSpeakFallback != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpeakButton(onClick = onSpeakFallback, enabled = ttsReady, size = 40.dp)
                        Text(
                            text = if (ttsReady) "Přečíst položky cvičení německy" else "Německé TTS není k dispozici",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                if (tracks.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tracks.forEach { t ->
                            FilterChip(
                                selected = activeTrack == t,
                                onClick = {
                                    selectedTrack = t
                                    draggingPos = null
                                    if (playbackState.trackNumber != t || !playbackState.isPlaying) {
                                        onPlayTrack(t)
                                    }
                                },
                                label = { Text("Track $t") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val target = activeTrack ?: tracks.first()
                            if (isCurrentLoaded) onTogglePlayPause() else onPlayTrack(target)
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentLoaded && playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Přehrát / Pozastavit"
                        )
                    }

                    if (isCurrentLoaded) {
                        IconButton(onClick = onRewind5s, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Replay5, contentDescription = "Zpět o 5 sekund")
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }

                    val displayedPos = draggingPos ?: position.toFloat()
                    Slider(
                        value = displayedPos.coerceIn(0f, duration.toFloat()),
                        onValueChange = { if (isCurrentLoaded) draggingPos = it },
                        onValueChangeFinished = {
                            val target = draggingPos
                            draggingPos = null
                            if (isCurrentLoaded && target != null) {
                                onSeekTo(target.toInt())
                            }
                        },
                        valueRange = 0f..duration.toFloat(),
                        enabled = isCurrentLoaded,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isCurrentLoaded) "${formatMs(displayedPos.toInt())}/${formatMs(duration)}" else "0:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val transcript = activeTrack?.let { transcriptsByTrack[it] }
                if (allowTranscript && transcript != null && transcript.lines.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showTranscript = !showTranscript }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showTranscript) "Skrýt přepis nahrávky" else "Zobrazit přepis nahrávky",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Icon(
                            imageVector = if (showTranscript) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = showTranscript) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                transcript.lines.forEach { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}
