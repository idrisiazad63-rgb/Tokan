package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceAnnouncer(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun announceToken(tokenCode: String, counterNumber: Long, isHindi: Boolean) {
        val engine = tts ?: return
        if (!isReady) return
        val locale = if (isHindi) Locale("hi", "IN") else Locale("en", "IN")
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.ENGLISH)
        }
        val spokenCode = tokenCode.replace("-", " ").toCharArray().joinToString(" ")
        val message = if (isHindi) {
            "टोकन नंबर $spokenCode, कृपया काउंटर $counterNumber पर पधारें।"
        } else {
            "Token number $spokenCode, please proceed to counter $counterNumber."
        }
        engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, "smarttoken_announce")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
