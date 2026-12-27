
package com.jarvis.mobile

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.view.animation.ScaleAnimation
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    private val history = mutableListOf<String>()

    private val cyan = Color.rgb(0, 220, 255)
    private val screenBackground = Color.rgb(2, 8, 20)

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
                    status.text = "VOICE ERROR // $error"
                    speechEngine.speak("I am sorry, sir. $error")
                }
            }
        )

        createInterface()
    }

    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 16)
            setBackgroundColor(screenBackground)
        }

        val header = TextView(this).apply {
            text = "STARK INDUSTRIES  //  AI SYSTEM"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            letterSpacing = 0.18f
        }

        val title = TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            typeface = Typeface.create(
                "sans-serif-light",
                Typeface.NORMAL
            )
            setPadding(0, 12, 0, 0)
        }

        val subtitle = TextView(this).apply {
            text = "JUST A RATHER VERY INTELLIGENT SYSTEM"
            textSize = 9f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        val reactor = TextView(this).apply {
            text = "◎"
            textSize = 115f
            gravity = Gravity.CENTER
            setTextColor(cyan)
        }

        val rotation = RotateAnimation(
            0f, 360f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 12000
            repeatCount = Animation.INFINITE
            interpolator = LinearInterpolator()
        }

        reactor.startAnimation(rotation)

        val systemPanel = TextView(this).apply {
            text = """
                ┌──────────────────────────────┐
                  POWER       ONLINE
                  AI CORE     STANDBY
                  AUDIO       READY
                  SECURITY    ACTIVE
                └──────────────────────────────┘
            """.trimIndent()
            textSize = 11f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(0, 8, 0, 12)
        }

        status = TextView(this).apply {
            text = "● SYSTEM ONLINE  //  AWAITING COMMAND"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.GREEN)
            setPadding(0, 8, 0, 12)
        }

        val divider = TextView(this).apply {
            text = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
            gravity = Gravity.CENTER
            setTextColor(cyan)
            textSize = 12f
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(5, 16, 32))
            isFillViewport = true
        }

        conversation = TextView(this).apply {
            text = "JARVIS: Good day, sir. All systems are ready."
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.WHITE)
            setPadding(14, 14, 14, 14)
        }

        scroll.addView(conversation)

        val input = EditText(this).apply {
            hint = "Enter command..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 14f
            setSingleLine(true)
            setPadding(12, 8, 12, 8)
        }

        val send = Button(this).apply {
            text = "TRANSMIT"

            setOnClickListener {
                val message = input.text.toString().trim()

                if (message.isNotEmpty()) {
                    input.text.clear()
                    processMessage(message)
                }
            }
        }

        val activate = Button(this).apply {
            text = "◉   ACTIVATE JARVIS"
            textSize = 16f
            setTextColor(Color.BLACK)
            setBackgroundColor(cyan)

            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        100
                    )
                } else {
                    status.text = "● AUDIO SYSTEM // LISTENING"
                    voiceEngine.startListening()
                }
            }
        }

        root.addView(header)
        root.addView(title)
        root.addView(subtitle)
        root.addView(reactor)
        root.addView(systemPanel)
        root.addView(status)
        root.addView(divider)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(input)

        root.addView(
            send,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(
            activate,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(root)
    }

    private fun processMessage(message: String) {

        history.add("YOU: $message")

        val text = message.lowercase().trim()

        val response = when {
            text.contains("hello") || text == "hi" ->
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
                "I can open applications, access websites and execute supported commands, sir."

            else ->
                commandEngine.execute(message)
        }

        history.add("JARVIS: $response")

        conversation.text = history.takeLast(30).joinToString("\n\n")

        status.text = "● SYSTEM ONLINE  //  COMMAND COMPLETE"

        speechEngine.speak(response)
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

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            status.text = "● AUDIO SYSTEM // LISTENING"
            voiceEngine.startListening()

        } else if (requestCode == 100) {
            status.text = "MICROPHONE PERMISSION DENIED"
        }
    }

    override fun onDestroy() {
        voiceEngine.destroy()
        speechEngine.destroy()
        super.onDestroy()
    }
}
