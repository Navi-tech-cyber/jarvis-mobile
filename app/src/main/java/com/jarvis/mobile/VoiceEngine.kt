
package com.jarvis.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class VoiceEngine(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var retryCount = 0

    private val handler = Handler(Looper.getMainLooper())

    fun startListening() {
        if (listening) return

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is unavailable.")
            return
        }

        listening = true
        createRecognizer()
    }

    private fun createRecognizer() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context)

        recognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {}

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                if (error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED &&
                    retryCount < 1
                ) {
                    retryCount++
                    handler.postDelayed({
                        if (listening) createRecognizerAndListen()
                    }, 700)
                    return
                }

                listening = false

                val message = when (error) {
                    SpeechRecognizer.ERROR_NETWORK ->
                        "Network error. Check your connection."

                    SpeechRecognizer.ERROR_SERVER_DISCONNECTED ->
                        "Speech service disconnected. Please try again."

                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "I did not catch that, sir."

                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "I did not hear anything, sir."

                    else -> "Voice recognition error: $error"
                }

                onError(message)
            }

            override fun onResults(results: Bundle?) {
                listening = false
                retryCount = 0

                val matches = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                if (!matches.isNullOrEmpty()) {
                    onResult(matches[0])
                } else {
                    onError("I could not understand that, sir.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        startRecognition()
    }

    private fun createRecognizerAndListen() {
        recognizer?.destroy()
        createRecognizer()
    }

    private fun startRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-GB")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }

        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening = false
            onError("Could not start voice recognition.")
        }
    }

    fun stopListening() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.stopListening()
    }

    fun destroy() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
    }
}
