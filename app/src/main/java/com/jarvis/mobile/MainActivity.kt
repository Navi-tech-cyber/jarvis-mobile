
package com.jarvis.mobile

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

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

        val status = TextView(this).apply {
            text = "SYSTEM ONLINE\n\nALL SYSTEMS STANDBY"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val button = TextView(this).apply {
            text = "\n[ ACTIVATE JARVIS ]"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 220, 255))
        }

        screen.addView(title)
        screen.addView(reactor)
        screen.addView(status)
        screen.addView(button)

        setContentView(screen)
    }
}
