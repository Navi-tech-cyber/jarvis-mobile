
package com.jarvis.mobile

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val screen = TextView(this).apply {
            text = "J.A.R.V.I.S.\n\nSYSTEM INITIALISING"
            textSize = 26f
            gravity = android.view.Gravity.CENTER
        }

        setContentView(screen)
    }
}
