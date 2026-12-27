
package com.jarvis.mobile

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)

        voiceEngine = VoiceEngine(
            this,
            { result ->
                runOnUiThread {
                    status.text = "YOU SAID:\n$result"

                    val response = commandEngine.execute(result)

                    status.text = "YOU SAID:\n$result\n\n$response"
                    speechEngine.speak(response)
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
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(3, 10, 22))
        }

        val title = TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
        }

        val reactor = TextView(this).apply {
            text = "\n\n◉\n\n"
            textSize = 85f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
        }

        status = TextView(this).apply {
            text = "SYSTEM ONLINE\n\nAWAITING COMMAND"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val button = Button(this).apply {
            text = "ACTIVATE JARVIS"

            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        100
                    )
                } else {
                    status.text = "LISTENING..."
                    voiceEngine.startListening()
                }
            }
        }

        screen.addView(title)
        screen.addView(reactor)
        screen.addView(status)
        screen.addView(button)

        setContentView(screen)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            status.text = "LISTENING..."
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
