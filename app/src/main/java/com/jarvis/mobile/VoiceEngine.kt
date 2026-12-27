
package com.jarvis.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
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

    fun startListening() {
        if (listening) return

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is unavailable.")
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context)

        recognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {}

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                listening = false

                val message = when (error) {
                    SpeechRecognizer.ERROR_NETWORK ->
                        "Network error. Please check your connection."

                    SpeechRecognizer.ERROR_SERVER_DISCONNECTED ->
                        "Speech service disconnected. Please try again."

                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "I did not catch that, sir. Please try again."

                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "I did not hear anything, sir."

                    else ->
                        "Voice recognition error: $error"
                }

                onError(message)
            }

            override fun onResults(results: Bundle?) {
                listening = false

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

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "en-GB"
            )
            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                false
            )
        }

        listening = true

        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening = false
            onError("Could not start voice recognition.")
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
        listening = false
    }

    fun destroy() {
        listening = false
        recognizer?.destroy()
        recognizer = null
    }
}
