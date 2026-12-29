package com.sotaytuvung.app.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class TtsManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var currentLocaleTag: String = "en-US"
    private var currentSpeechRate: Float = 1.0f
    private var pendingSpeak: Triple<String, String, Float>? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                applyLanguage(currentLocaleTag)
                tts?.setSpeechRate(currentSpeechRate)
                val pending = pendingSpeak
                pendingSpeak = null
                if (pending != null) {
                    speak(pending.first, pending.second, pending.third)
                }
            }
        }
    }

    private fun applyLanguage(ttsCode: String) {
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(ttsCode)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val langOnly = Locale.forLanguageTag(ttsCode.substringBefore('-'))
            engine.setLanguage(langOnly)
        }
        currentLocaleTag = ttsCode
    }

    fun speak(
        text: String,
        ttsCode: String,
        speechRate: Float = 1.0f,
        onDone: (() -> Unit)? = null
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        if (!isInitialized) {
            currentLocaleTag = ttsCode
            currentSpeechRate = speechRate.coerceIn(0.5f, 1.75f)
            pendingSpeak = Triple(cleanText, ttsCode, currentSpeechRate)
            return
        }

        val engine = tts ?: return
        if (!currentLocaleTag.equals(ttsCode, ignoreCase = true)) {
            applyLanguage(ttsCode)
        }
        currentSpeechRate = speechRate.coerceIn(0.5f, 1.75f)
        engine.setSpeechRate(currentSpeechRate)

        val utteranceId = UUID.randomUUID().toString()
        if (onDone != null) {
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId) onDone()
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId) onDone()
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId) onDone()
                }
            })
        } else {
            engine.setOnUtteranceProgressListener(null)
        }

        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
