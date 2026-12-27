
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
    private var voiceEngine: VoiceEngine? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            text = "SYSTEM ONLINE\n\nAWAITING INSTRUCTIONS"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val button = Button(this).apply {
            text = "ACTIVATE JARVIS"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                    startVoiceRecognition()
                } else {
                    requestPermissions(
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        100
                    )
                }
            }
        }

        screen.addView(title)
        screen.addView(reactor)
        screen.addView(status)
        screen.addView(button)

        setContentView(screen)
    }

    private fun startVoiceRecognition() {
        status.text = "LISTENING..."

        voiceEngine = VoiceEngine(
            this,
            { spokenText ->
    runOnUiThread {
        status.text = "YOU SAID:\n\n$spokenText"

        voiceEngine?.speak(
            "I heard you say: $spokenText"
        )
    }
},
            { error ->
                runOnUiThread {
                    status.text = error
                }
            }
        )

        voiceEngine?.startListening()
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
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startVoiceRecognition()
        } else {
            status.text = "MICROPHONE PERMISSION REQUIRED"
        }
    }

    override fun onDestroy() {
        voiceEngine?.destroy()
        super.onDestroy()
    }
}

