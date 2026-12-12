package com.example.de_czlearn.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class AudioPlaybackState(
    val trackNumber: Int? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f
)

class CourseAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var loadJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playTrack(trackNumber: Int, restartIfSame: Boolean = false) {
        if (trackNumber !in 1..23) return
        val cur = _state.value
        if (cur.trackNumber == trackNumber && mediaPlayer != null && !restartIfSame) {
            if (!cur.isPlaying) {
                togglePlayPause()
            }
            return
        }
        stopInternal()

        val speed = _state.value.speed
        loadJob = scope.launch {
            var localMp: MediaPlayer? = null
            try {
                val preparedMp = withContext(Dispatchers.IO) {
                    val fileName = String.format(Locale.US, "audio/track_%02d.mp3", trackNumber)
                    val mp = MediaPlayer()
                    localMp = mp
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    appContext.assets.openFd(fileName).use { afd ->
                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    mp.prepare()
                    mp
                }
                if (!isActive) {
                    runCatching { preparedMp.release() }
                    return@launch
                }
                localMp = null
                preparedMp.setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = _state.value.durationMs
                    )
                }
                preparedMp.setOnErrorListener { _, _, _ ->
                    stopInternal()
                    true
                }
                if (speed != 1.0f) {
                    preparedMp.playbackParams = PlaybackParams().setSpeed(speed)
                }
                preparedMp.start()
                mediaPlayer = preparedMp
                _state.value = AudioPlaybackState(
                    trackNumber = trackNumber,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = preparedMp.duration.coerceAtLeast(1),
                    speed = speed
                )
                startTicker()
            } catch (_: Throwable) {
                runCatching { localMp?.release() }
                stopInternal()
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                tickerJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = mp.currentPosition
                )
            }
        } catch (_: Throwable) {
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                tickerJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = mp.currentPosition
                )
            } else {
                val atEnd = _state.value.positionMs >= _state.value.durationMs - 150
                if (atEnd) {
                    mp.seekTo(0)
                }
                mp.start()
                _state.value = _state.value.copy(
                    isPlaying = true,
                    positionMs = if (atEnd) 0 else _state.value.positionMs
                )
                startTicker()
            }
        } catch (_: Throwable) {
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        try {
            val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(1))
            mp.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        } catch (_: Throwable) {
        }
    }

    fun rewind5s() {
        val cur = _state.value.positionMs
        seekTo((cur - 5000).coerceAtLeast(0))
    }

    fun toggleSpeed() {
        val nextSpeed = if (_state.value.speed < 0.95f) 1.0f else 0.8f
        _state.value = _state.value.copy(speed = nextSpeed)
        val mp = mediaPlayer ?: return
        try {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = PlaybackParams().setSpeed(nextSpeed)
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        stopInternal()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val mp = mediaPlayer ?: break
                try {
                    if (mp.isPlaying) {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition,
                            durationMs = mp.duration.coerceAtLeast(1)
                        )
                    }
                } catch (_: Throwable) {
                    break
                }
                delay(200L)
            }
        }
    }

    private fun stopInternal() {
        loadJob?.cancel()
        loadJob = null
        tickerJob?.cancel()
        tickerJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        _state.value = AudioPlaybackState(speed = _state.value.speed)
    }

    fun release() {
        stopInternal()
        scope.cancel()
    }
}
