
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
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    private val history = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)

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

        val startButton = Button(this).apply {
            text = "ACTIVATE JARVIS"
            textSize = 16f

            setOnClickListener {
                requestPermissionsAndStart()
            }
        }

        val stopButton = Button(this).apply {
            text = "STOP LISTENING"

            setOnClickListener {
                val intent = Intent(
                    this@MainActivity,
                    WakeService::class.java
                ).apply {
                    action = WakeService.ACTION_STOP
                }

                startService(intent)
                status.text = "JARVIS STOPPED"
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
        screen.addView(startButton)
        screen.addView(stopButton)

        setContentView(screen)
    }

    private fun requestPermissionsAndStart() {

        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO
        )

        if (Build.VERSION.SDK_INT >= 33) {
            permissions.add(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissions(
                missing.toTypedArray(),
                100
            )
        } else {
            startJarvisService()
        }
    }

    private fun startJarvisService() {

        val intent = Intent(
            this,
            WakeService::class.java
        ).apply {
            action = WakeService.ACTION_START
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        status.text = "JARVIS ACTIVE"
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

        if (requestCode == 100) {

            val audioGranted =
                checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED

            if (audioGranted) {
                startJarvisService()
            } else {
                status.text = "MICROPHONE PERMISSION DENIED"
            }
        }
    }

    override fun onDestroy() {
        speechEngine.destroy()
        super.onDestroy()
    }
}
