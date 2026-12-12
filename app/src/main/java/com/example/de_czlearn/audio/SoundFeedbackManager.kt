package com.example.de_czlearn.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SoundFeedbackManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()
    private var activeTrack: AudioTrack? = null
    private var isShutdown = false

    private val correctSamples by lazy { SoundSynthesizer.correctPcm() }
    private val almostSamples by lazy { SoundSynthesizer.almostCorrectPcm() }
    private val wrongSamples by lazy { SoundSynthesizer.wrongPcm() }
    private val completeSamples by lazy { SoundSynthesizer.completePcm() }

    fun playCorrect() = playPcm(correctSamples)

    fun playAlmostCorrect() = playPcm(almostSamples)

    fun playWrong() = playPcm(wrongSamples)

    fun playComplete() = playPcm(completeSamples)

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        scope.launch {
            synchronized(lock) {
                if (isShutdown) return@synchronized
                releaseActiveTrackLocked()
                var track: AudioTrack? = null
                try {
                    val bufferBytes = samples.size * 2
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val format = AudioFormat.Builder()
                        .setSampleRate(SoundSynthesizer.SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                    val created = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(bufferBytes)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track = created

                    val written = created.write(samples, 0, samples.size)
                    if (written > 0) {
                        created.play()
                        activeTrack = created
                        track = null
                    }
                } catch (_: Throwable) {
                    releaseActiveTrackLocked()
                } finally {
                    try {
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    private fun releaseActiveTrackLocked() {
        val prev = activeTrack ?: return
        activeTrack = null
        try {
            if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                prev.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            prev.release()
        } catch (_: Throwable) {
        }
    }

    fun shutdown() {
        synchronized(lock) {
            isShutdown = true
            releaseActiveTrackLocked()
        }
        scope.cancel()
    }
}
