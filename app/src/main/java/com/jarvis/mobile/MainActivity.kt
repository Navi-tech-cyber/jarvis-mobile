
package com.jarvis.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private lateinit var input: EditText

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine
    private lateinit var aiEngine: AIEngine

    private val history = mutableListOf<String>()

    private val aiExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var aiReady = false
    private var aiLoading = false
    private var aiBusy = false
    private var activityDestroyed = false

    companion object {
        private const val MANUAL_MIC_PERMISSION_REQUEST = 99
        private const val MIC_PERMISSION_REQUEST = 100
        private const val NOTIFICATION_PERMISSION_REQUEST = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)
        aiEngine = AIEngine(this)

        voiceEngine = VoiceEngine(
            this,
            { result ->
                runOnUiThread {
                    if (!activityDestroyed) {
                        processMessage(result)
                    }
                }
            },
            { error ->
                runOnUiThread {
                    if (!activityDestroyed) {
                        status.text = error
                        speechEngine.speak("I am sorry, sir. $error")
                    }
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

        val downloadButton = Button(this).apply {
            text = "DOWNLOAD LOCAL AI MODEL"

            setOnClickListener {
                downloadLocalModel(this)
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
        screen.addView(downloadButton)
        screen.addView(voiceButton)
        screen.addView(backgroundButton)
        screen.addView(stopBackgroundButton)

        setContentView(screen)

        downloadButton.visibility =
            if (aiEngine.isModelAvailable()) View.GONE else View.VISIBLE

        handleIncomingCommand(intent)
        initialiseAI()
    }

    private fun downloadLocalModel(button: Button) {

        if (aiEngine.isModelAvailable()) {
            status.text = "AI MODEL ALREADY INSTALLED"
            button.visibility = View.GONE
            return
        }

        button.isEnabled = false
        status.text = "PREPARING MODEL DOWNLOAD..."

        aiExecutor.execute {

            val downloader = ModelDownloader(this)

            val error = downloader.download { progress ->

                mainHandler.post {
                    if (!activityDestroyed) {
                        status.text = "DOWNLOADING AI MODEL: $progress%"
                    }
                }
            }

            mainHandler.post {

                if (activityDestroyed) return@post

                if (error == null) {
                    status.text = "MODEL DOWNLOADED. VERIFYING..."
                    button.visibility = View.GONE
                    initialiseAI()
                } else {
                    status.text = "DOWNLOAD FAILED: $error"
                    button.isEnabled = true
                }
            }
        }
    }

    private fun initialiseAI() {

        if (!aiEngine.isModelAvailable()) {
            status.text = "AI MODEL NOT INSTALLED"
            return
        }

        aiLoading = true
        status.text = "LOADING LOCAL AI MODEL..."

        aiExecutor.execute {

            val ready = try {
                runBlocking {
                    aiEngine.initialize()
                }
            } catch (e: Exception) {
                false
            }

            mainHandler.post {
                if (!activityDestroyed) {
                    aiLoading = false
                    aiReady = ready

                    status.text = if (ready) {
                        "LOCAL AI READY"
                    } else {
                        "AI INITIALISATION FAILED"
                    }
                }
            }
        }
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

        if (activityDestroyed) return

        history.add("YOU: $message")
        updateConversation()

        val localResponse = generateLocalResponse(message)

        if (localResponse != null) {
            deliverResponse(localResponse)
            return
        }

        if (isDeviceCommand(message)) {
            deliverResponse(commandEngine.execute(message))
            return
        }

        if (!aiReady) {

            val response = if (aiLoading) {
                "I am still preparing the local AI system, sir."
            } else {
                "The local AI model has not been installed yet, sir."
            }

            deliverResponse(response)
            return
        }

        if (aiBusy) {
            deliverResponse(
                "Please allow me to finish processing the previous request, sir."
            )
            return
        }

        aiBusy = true
        status.text = "THINKING..."

        aiExecutor.execute {

            val response = try {
                runBlocking {
                    aiEngine.ask(message)
                }
            } catch (e: Exception) {
                "I encountered an AI processing error, sir."
            }

            mainHandler.post {

                if (!activityDestroyed) {
                    aiBusy = false
                    deliverResponse(response)
                }
            }
        }
    }

    private fun generateLocalResponse(message: String): String? {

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
                "I can respond to questions using a local AI model and open supported applications and websites, sir."

            else -> null
        }
    }

    private fun isDeviceCommand(message: String): Boolean {

        val text = message.lowercase()

        return text.contains("calculator") ||
                text.contains("calculater") ||
                text.contains("camera") ||
                text.contains("settings") ||
                text.contains("youtube") ||
                text.contains("chrome") ||
                text.contains("google") ||
                text.contains("gemini") ||
                text.contains("ecole directe") ||
                text.contains("school direct")
    }

    private fun deliverResponse(response: String) {

        history.add("JARVIS: $response")
        updateConversation()

        status.text = if (aiReady) {
            "LOCAL AI READY"
        } else {
            "SYSTEM ONLINE"
        }

        speechEngine.speak(response)
    }

    private fun updateConversation() {

        conversation.text =
            history.takeLast(30).joinToString("\n\n")

        conversation.post {
            val parent = conversation.parent as? ScrollView
            parent?.fullScroll(View.FOCUS_DOWN)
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

        activityDestroyed = true

        voiceEngine.destroy()
        speechEngine.destroy()

        aiEngine.close()
        aiExecutor.shutdown()

        super.onDestroy()
    }
}
