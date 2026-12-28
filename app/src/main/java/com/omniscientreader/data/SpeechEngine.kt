package com.omniscientreader.data

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * The app's one text-to-speech engine.
 *
 * The first speak() on a phone used to lag because each screen created its own engine at the moment you tapped,
 * and Android has to connect to the speech service and load the voice before it can say anything.
 * Now the engine is created once when the app process starts (EasyReadApp.onCreate) and, as soon as it is ready,
 * says one inaudible word (volume 0) so the voice is already loaded. A tap that arrives before it is ready is
 * remembered and spoken the moment it is.
 */
class SpeechEngine(context: Context) {
    private class Pending(val text: String, val pitch: Float, val rate: Float)

    private val lock = Any()
    private var ready = false
    private var pending: Pending? = null
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status -> onInit(status) }

    private fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val phone = Locale.getDefault()
        tts.language = if (tts.isLanguageAvailable(phone) >= TextToSpeech.LANG_AVAILABLE) phone else Locale.US
        // Warm-up: a silent utterance makes the engine load the voice now instead of on the first real word.
        val silent = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0f) }
        tts.speak("a", TextToSpeech.QUEUE_FLUSH, silent, "warmup")
        val waiting = synchronized(lock) { ready = true; pending.also { pending = null } }
        if (waiting != null) say(waiting.text, waiting.pitch, waiting.rate)
    }

    fun speak(text: String, pitch: Float = 1f, rate: Float = 1f) {
        val now = synchronized(lock) {
            if (!ready) { pending = Pending(text, pitch, rate); false } else true
        }
        if (now) say(text, pitch, rate)
    }

    /**
     * Speaks a whole line the way this buddy would: sentence by sentence, with [pauseMs] of silence between them,
     * so Sora lets a thought settle, Rin clips along and Anonymous leaves a dramatic gap.
     */
    fun speakLine(text: String, pitch: Float = 1f, rate: Float = 1f, pauseMs: Int = 300) {
        val sentences = text.split(Regex("(?<=[.!?…])\\s+")).filter { it.isNotBlank() }
        if (sentences.size <= 1 || !synchronized(lock) { ready }) { speak(text, pitch, rate); return }
        tts.setPitch(pitch)
        tts.setSpeechRate(rate)
        tts.speak(sentences.first(), TextToSpeech.QUEUE_FLUSH, null, "line0")
        sentences.drop(1).forEachIndexed { i, sentence ->
            tts.playSilentUtterance(pauseMs.toLong(), TextToSpeech.QUEUE_ADD, "gap$i")
            tts.speak(sentence, TextToSpeech.QUEUE_ADD, null, "line${i + 1}")
        }
    }

    private fun say(text: String, pitch: Float, rate: Float) {
        tts.setPitch(pitch)
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "word")   // QUEUE_FLUSH also cuts off the silent warm-up
    }
}
