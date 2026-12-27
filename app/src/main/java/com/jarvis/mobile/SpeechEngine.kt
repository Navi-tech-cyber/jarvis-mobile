package com.jarvis.mobile

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SpeechEngine(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var ready = false
    private var destroyed = false
    private var counter = 0

    private val handler = Handler(Looper.getMainLooper())
    private val callbacks = mutableMapOf<String, (() -> Unit)?>()

    private val pending = mutableListOf<Pair<String, String>>()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS && !destroyed) {

            val result = tts?.setLanguage(Locale.UK)

            ready = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED

            tts?.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {

                    override fun onStart(id: String) {}

                    override fun onDone(id: String) {
                        finish(id)
                    }

                    override fun onError(id: String) {
                        finish(id)
                    }
                }
            )

            val queued = pending.toList()
            pending.clear()

            queued.forEach {
                speakNow(it.first, it.second)
            }
        }
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (destroyed) return

        counter++
        val id = "JARVIS_$counter"

        callbacks[id] = onDone

        if (ready) {
            speakNow(text, id)
        } else {
            pending.add(Pair(text, id))
        }
    }

    private fun speakNow(text: String, id: String) {
        val result = tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            id
        )

        if (result == TextToSpeech.ERROR) {
            finish(id)
        }
    }

    private fun finish(id: String) {
        val callback = callbacks.remove(id)

        if (callback != null && !destroyed) {
            handler.post {
                if (!destroyed) callback()
            }
        }
    }

    fun destroy() {
        destroyed = true
        ready = false

        pending.clear()
        callbacks.clear()
        handler.removeCallbacksAndMessages(null)

        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
