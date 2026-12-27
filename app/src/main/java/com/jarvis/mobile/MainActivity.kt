
package com.jarvis.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private lateinit var input: EditText

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    private val history = mutableListOf<String>()

    companion object {
        private const val MANUAL_MIC_PERMISSION_REQUEST = 99
        private const val MIC_PERMISSION_REQUEST = 100
        private const val NOTIFICATION_PERMISSION_REQUEST = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)

        voiceEngine = VoiceEngine(
            this,
            { result ->
                runOnUiThread {
                    processMessage(result)
                }
            },
            { error ->
                runOnUiThread {
                    status.text = error
                    speechEngine.speak("I am sorry, sir. $error")
                }
            }
        )

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 24, 22, 115)
            setBackgroundColor(Color.rgb(3, 10, 22))
        }

        val title = TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
        }

        val subtitle = TextView(this).apply {
            text = "PERSONAL AI ASSISTANT"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        val reactor = TextView(this).apply {
            text = "\n◉\n"
            textSize = 65f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
        }

        status = TextView(this).apply {
            text = "SYSTEM ONLINE"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
            setPadding(0, 4, 0, 12)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(8, 20, 35))
            isFillViewport = true
        }

        conversation = TextView(this).apply {
            text = "JARVIS: Good day, sir. How may I assist you?"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(16, 16, 16, 16)
        }

        scroll.addView(conversation)

        input = EditText(this).apply {
            hint = "Enter a command or message..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
        }

        val sendButton = Button(this).apply {
            text = "SEND MESSAGE"

            setOnClickListener {
                val message = input.text.toString().trim()

                if (message.isNotEmpty()) {
                    input.text.clear()
                    processMessage(message)
                }
            }
        }

        val voiceButton = Button(this).apply {
            text = "ACTIVATE JARVIS"
            textSize = 16f
            setPadding(12, 12, 12, 12)

            setOnClickListener {
                if (hasMicrophonePermission()) {
                    status.text = "LISTENING..."
                    voiceEngine.startListening()
                } else {
                    requestPermissions(
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        MANUAL_MIC_PERMISSION_REQUEST
                    )
                }
            }
        }

        val backgroundButton = Button(this).apply {
            text = "START BACKGROUND LISTENING"

            setOnClickListener {
                prepareBackgroundListening()
            }
        }

        val stopBackgroundButton = Button(this).apply {
            text = "STOP BACKGROUND MODE"

            setOnClickListener {
                val serviceIntent = Intent(
                    this@MainActivity,
                    WakeService::class.java
                ).apply {
                    action = WakeService.ACTION_STOP
                }

                startService(serviceIntent)
                status.text = "BACKGROUND MODE STOPPED"
            }
        }

        screen.addView(title)
        screen.addView(subtitle)
        screen.addView(reactor)
        screen.addView(status)

        screen.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        screen.addView(input)
        screen.addView(sendButton)
        screen.addView(voiceButton)
        screen.addView(backgroundButton)
        screen.addView(stopBackgroundButton)

        setContentView(screen)

        handleIncomingCommand(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingCommand(intent)
    }

    private fun handleIncomingCommand(intent: Intent?) {
        if (intent?.action == WakeService.ACTION_COMMAND) {

            val command = intent.getStringExtra(
                WakeService.EXTRA_COMMAND
            )

            if (!command.isNullOrBlank()) {
                processMessage(command)
            }
        }
    }

    private fun hasMicrophonePermission(): Boolean {
        return checkSelfPermission(
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun prepareBackgroundListening() {

        if (!hasMicrophonePermission()) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                MIC_PERMISSION_REQUEST
            )
            return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST
            )
            return
        }

        startBackgroundService()
    }

    private fun startBackgroundService() {

        val serviceIntent = Intent(
            this,
            WakeService::class.java
        ).apply {
            action = WakeService.ACTION_START
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        status.text = "BACKGROUND SESSION STARTED"
    }

    private fun processMessage(message: String) {

        history.add("YOU: $message")

        val response = generateResponse(message)

        history.add("JARVIS: $response")

        conversation.text =
            history.takeLast(30).joinToString("\n\n")

        status.text = "SYSTEM ONLINE"

        speechEngine.speak(response)

        conversation.post {
            val scrollParent = conversation.parent as? View
            scrollParent?.scrollTo(0, conversation.height)
        }
    }

    private fun generateResponse(message: String): String {

        val text = message.lowercase().trim()

        return when {

            text == "hello" ||
            text == "hi" ||
            text == "hello jarvis" ->
                "Good day, sir. How may I assist you?"

            text.contains("how are you") ->
                "All systems are operational, sir."

            text.contains("your name") ->
                "I am JARVIS, your personal assistant."

            text.contains("thank you") ->
                "You are most welcome, sir."

            text.contains("who created you") ->
                "I was created as your personal assistant project, sir."

            text.contains("what can you do") ->
                "I can open applications, access websites and respond to basic conversational commands, sir."

            else ->
                commandEngine.execute(message)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED

        when (requestCode) {

            MANUAL_MIC_PERMISSION_REQUEST -> {
                if (granted) {
                    status.text = "LISTENING..."
                    voiceEngine.startListening()
                } else {
                    status.text = "MICROPHONE PERMISSION DENIED"
                }
            }

            MIC_PERMISSION_REQUEST -> {
                if (granted) {
                    prepareBackgroundListening()
                } else {
                    status.text = "MICROPHONE PERMISSION DENIED"
                }
            }

            NOTIFICATION_PERMISSION_REQUEST -> {
                if (granted) {
                    startBackgroundService()
                } else {
                    status.text = "NOTIFICATION PERMISSION DENIED"
                }
            }
        }
    }

    override fun onDestroy() {
        voiceEngine.destroy()
        speechEngine.destroy()
        super.onDestroy()
    }
}
