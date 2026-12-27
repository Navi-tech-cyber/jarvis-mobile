
package com.jarvis.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

class WakeService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_voice_channel"
        const val NOTIFICATION_ID = 101
        const val ACTION_START = "com.jarvis.mobile.START"
        const val ACTION_STOP = "com.jarvis.mobile.STOP"
    }

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)

        voiceEngine = VoiceEngine(
            this,
            { result ->
                val response = commandEngine.execute(result)
                updateNotification("Command received.")
                speechEngine.speak(response)
            },
            { error ->
                updateNotification(error)
                speechEngine.speak("I am sorry, sir. $error")
            }
        )
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_START -> {
                startForegroundSafely()
                updateNotification("Listening for your command.")
                voiceEngine.startListening()
            }

            ACTION_STOP -> {
                stopSession()
                return START_NOT_STICKY
            }

            else -> return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    private fun startForegroundSafely() {
        val notification = createNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JARVIS Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description =
                "Visible status of JARVIS voice listening"

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        return builder
            .setContentTitle("J.A.R.V.I.S.")
            .setContentText("Background voice session active")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(message: String) {
        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        val notification = builder
            .setContentTitle("J.A.R.V.I.S.")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, notification)
    }

    private fun stopSession() {
        if (::voiceEngine.isInitialized) {
            voiceEngine.stopListening()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (::voiceEngine.isInitialized) {
            voiceEngine.destroy()
        }

        if (::speechEngine.isInitialized) {
            speechEngine.destroy()
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
