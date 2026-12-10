package com.mahmoud.englishjourney.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * English playback using the device's on-device speech engine.
 * If the phone has no English voice installed this reports it instead of pretending to speak.
 */
class Speaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var failure: String? = null

    init {
        // A device, or a render environment, with no speech service must not crash the screen.
        val holder = arrayOfNulls<TextToSpeech>(1)
        val created = try {
            TextToSpeech(context.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    val res = holder[0]?.setLanguage(Locale.US)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        ready = false
                        failure = "الجهاز مش منزّل صوت إنجليزي"
                    }
                } else {
                    failure = "محرك الصوت في الجهاز مش متاح"
                }
            }.also { holder[0] = it }
        } catch (t: Throwable) {
            failure = "محرك الصوت في الجهاز مش متاح: ${t.message ?: t::class.java.simpleName}"
            null
        }
        tts = created
    }

    val isReady: Boolean get() = ready
    val unavailableReason: String? get() = failure

    fun say(text: String, slow: Boolean) {
        if (!ready) return
        tts?.setSpeechRate(if (slow) 0.65f else 1.0f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mei-${text.hashCode()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun release() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}
