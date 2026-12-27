package com.jarvis.mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

class CommandEngine(private val context: Context) {

    fun execute(command: String): String {
        val text = command.lowercase().trim()

        return try {
            when {
                text.contains("open settings") ->
                    openSettings()

                text.contains("open école directe") ||
                text.contains("open ecole directe") ->
                    openWebsite("https://www.ecoledirecte.com/")

                text.contains("open youtube") ->
                    openWebsite("https://www.youtube.com/")

                text.contains("open google") ->
                    openWebsite("https://www.google.com/")

                text.contains("open gemini") ->
                    openWebsite("https://gemini.google.com/")

                else ->
                    "I do not recognise that command yet, sir."
            }
        } catch (e: Exception) {
            "I could not complete that command, sir."
        }
    }

    private fun openSettings(): String {
        val intent = Intent(Settings.ACTION_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return "Opening settings, sir."
    }

    private fun openWebsite(url: String): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return "Opening your requested website, sir."
    }
}
