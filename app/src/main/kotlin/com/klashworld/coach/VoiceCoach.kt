package com.klashworld.coach

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceCoach(context: Context) : TextToSpeech.OnInitListener {

    private var ready = false
    private var enabled = true
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            ready = true
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        if (!value) tts.stop()
    }

    fun speak(text: String) {
        if (!enabled || !ready || text.isBlank()) return
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "klash_line")
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
