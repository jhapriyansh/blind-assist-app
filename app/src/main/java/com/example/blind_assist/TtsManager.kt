package com.example.blind_assist

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

object TtsManager {
    private const val TAG = "TtsManager"
    private var tts: TextToSpeech? = null
    private var isReady = false
    private val pendingQueue = mutableListOf<String>()

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                isReady = true
                // Flush anything queued while engine was initializing
                synchronized(pendingQueue) {
                    pendingQueue.forEach { speakNow(it) }
                    pendingQueue.clear()
                }
            } else {
                Log.e(TAG, "TTS init failed, status=$status")
            }
        }
    }

    /** Queues text to be spoken; non-blocking. Safe to call before init completes. */
    fun speak(text: String) {
        if (text.isBlank()) return
        if (isReady) {
            speakNow(text)
        } else {
            synchronized(pendingQueue) { pendingQueue.add(text) }
        }
    }

    private fun speakNow(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "utt_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
