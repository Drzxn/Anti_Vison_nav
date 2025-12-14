package com.visonnav.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioFeedbackManager @Inject constructor(
    @ApplicationContext private val context: Context
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var lastSpeakTime = 0L
    private val COOLDOWN_MS = 2000 // 2 seconds between warnings

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TTS", "Language not supported")
            } else {
                isInitialized = true
            }
        } else {
            Log.e("TTS", "Initialization failed")
        }
    }

    fun speak(text: String, vital: Boolean = false) {
        if (!isInitialized) return
        
        val now = System.currentTimeMillis()
        if (!vital && (now - lastSpeakTime < COOLDOWN_MS)) {
            return
        }

        if (text == "STOP") {
             tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "stop_id") // Override everything
             lastSpeakTime = now
             return
        }

        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, null)
        lastSpeakTime = now
    }
    
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
