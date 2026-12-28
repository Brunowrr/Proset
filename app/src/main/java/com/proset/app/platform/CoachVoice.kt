package com.proset.app.platform

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class CoachVoice(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    @Volatile private var ready = false
    @Volatile private var pending: String? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ready = false
            return
        }
        val ptBr = Locale("pt", "BR")
        val result = tts.setLanguage(ptBr)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.language = Locale("pt")
        }
        tts.setSpeechRate(1.02f)
        tts.setPitch(1.0f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {}
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        ready = true
        pending?.let { queued ->
            pending = null
            speak(queued)
        }
    }

    fun speak(text: String) {
        val line = text.trim()
        if (line.isEmpty()) return
        if (!ready) {
            pending = line
            return
        }
        val params = Bundle()
        tts.speak(line, TextToSpeech.QUEUE_FLUSH, params, "proset-coach")
    }

    fun stop() {
        pending = null
        if (ready) runCatching { tts.stop() }
    }

    fun shutdown() {
        ready = false
        pending = null
        runCatching {
            tts.stop()
            tts.shutdown()
        }
    }
}
