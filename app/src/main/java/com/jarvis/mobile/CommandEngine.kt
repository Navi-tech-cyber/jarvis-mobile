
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

                text.contains("open calculator") ||
                text.contains("open the calculator") ->
                    openCalculator()

                text.contains("open camera") ->
                    openCamera()

                text.contains("open youtube") ->
                    openAppOrWebsite(
                        "com.google.android.youtube",
                        "https://www.youtube.com/"
                    )

                text.contains("open chrome") ->
                    openAppOrWebsite(
                        "com.android.chrome",
                        "https://www.google.com/"
                    )

                text.contains("open école directe") ||
                text.contains("open ecole directe") ->
                    openWebsite("https://www.ecoledirecte.com/")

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
        context.startActivity(intent)
        return "Opening settings, sir."
    }

    private fun openCalculator(): String {
        val packages = listOf(
            "com.miui.calculator",
            "com.mi.android.calculator",
            "com.google.android.calculator"
        )

        for (packageName in packages) {
            val intent = context.packageManager
                .getLaunchIntentForPackage(packageName)

            if (intent != null) {
                context.startActivity(intent)
                return "Opening calculator, sir."
            }
        }

        return "I could not find the calculator application, sir."
    }

    private fun openCamera(): String {
        val intent = Intent("android.media.action.IMAGE_CAPTURE")
        context.startActivity(intent)
        return "Opening the camera, sir."
    }

    private fun openAppOrWebsite(
        packageName: String,
        url: String
    ): String {
        val intent = context.packageManager
            .getLaunchIntentForPackage(packageName)

        if (intent != null) {
            context.startActivity(intent)
            return "Opening the application, sir."
        }

        return openWebsite(url)
    }

    private fun openWebsite(url: String): String {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(url)
        )

        context.startActivity(intent)
        return "Opening your requested website, sir."
    }
}
