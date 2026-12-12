package com.example.de_czlearn.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class GermanTtsManager(context: Context) : TextToSpeech.OnInitListener {

    private val lock = Any()
    private var tts: TextToSpeech? = null
    @Volatile
    private var isShutdown = false
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        val created = try {
            TextToSpeech(context.applicationContext, this)
        } catch (_: Throwable) {
            null
        }
        synchronized(lock) {
            if (isShutdown) {
                try {
                    created?.stop()
                    created?.shutdown()
                } catch (_: Throwable) {
                }
            } else {
                tts = created
            }
        }
    }

    override fun onInit(status: Int) {
        synchronized(lock) {
            if (isShutdown) return
            val engine = tts ?: return
            if (status == TextToSpeech.SUCCESS) {
                try {
                    val res = engine.setLanguage(Locale.GERMAN)
                    val ok = res >= TextToSpeech.LANG_AVAILABLE
                    if (ok) {
                        engine.setSpeechRate(0.92f)
                    }
                    _isReady.value = ok
                } catch (_: Throwable) {
                    _isReady.value = false
                }
            } else {
                _isReady.value = false
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || !_isReady.value) return
        synchronized(lock) {
            if (isShutdown) return
            try {
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "de_cz_${System.nanoTime()}")
            } catch (_: Throwable) {
                // Ignore TTS playback failure on unsupported vendor engines
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            try {
                tts?.stop()
            } catch (_: Throwable) {
            }
        }
    }

    fun shutdown() {
        synchronized(lock) {
            isShutdown = true
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Throwable) {
                // Ignore shutdown exceptions
            } finally {
                tts = null
                _isReady.value = false
            }
        }
    }
}
