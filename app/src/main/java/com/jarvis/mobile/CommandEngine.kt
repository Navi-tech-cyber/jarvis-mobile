
package com.jarvis.mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

class CommandEngine(private val context: Context) {

    fun execute(command: String): String {
        val text = command
            .lowercase()
            .replace("é", "e")
            .replace("è", "e")
            .replace("ê", "e")
            .replace("ë", "e")
            .replace("'", " ")
            .replace("-", " ")
            .trim()

        return try {
            when {
                text.contains("calculator") ||
                text.contains("calculater") ->
                    openCalculator()

                text.contains("camera") ->
                    openCamera()

                text.contains("settings") ->
                    openSettings()

                text.contains("ecole directe") ||
                text.contains("ecole direct") ||
                text.contains("a call direct") ||
                text.contains("a call directe") ||
                text.contains("school direct") ||
                text.contains("school directe") ||
                text.contains("direct school") ->
                    openWebsite(
                        "https://www.ecoledirecte.com/",
                        "Opening Ecole Directe, sir."
                    )

                text.contains("youtube") ->
                    openAppOrWebsite(
                        "com.google.android.youtube",
                        "https://www.youtube.com/"
                    )

                text.contains("chrome") ->
                    openAppOrWebsite(
                        "com.android.chrome",
                        "https://www.google.com/"
                    )

                text.contains("gemini") ->
                    openWebsite(
                        "https://gemini.google.com/",
                        "Opening Gemini, sir."
                    )

                text.contains("google") ->
                    openWebsite(
                        "https://www.google.com/",
                        "Opening Google, sir."
                    )

                else ->
                    "I do not recognise that command yet, sir."
            }
        } catch (e: Exception) {
            "I could not complete that command, sir."
        }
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
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "Opening calculator, sir."
            }
        }

        return "Calculator application not found, sir."
    }

    private fun openCamera(): String {
        val intent = Intent(
            "android.media.action.IMAGE_CAPTURE"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
        return "Opening camera, sir."
    }

    private fun openSettings(): String {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
        return "Opening settings, sir."
    }

    private fun openAppOrWebsite(
        packageName: String,
        url: String
    ): String {
        val intent = context.packageManager
            .getLaunchIntentForPackage(packageName)

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return "Opening application, sir."
        }

        return openWebsite(url, "Opening website, sir.")
    }

    private fun openWebsite(
        url: String,
        message: String
    ): String {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(url)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
        return message
    }
}
