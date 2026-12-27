
package com.jarvis.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class WakeService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_voice_channel"
        const val NOTIFICATION_ID = 101

        const val ACTION_START = "com.jarvis.mobile.START"
        const val ACTION_STOP = "com.jarvis.mobile.STOP"
        const val ACTION_COMMAND = "com.jarvis.mobile.COMMAND"

        const val EXTRA_COMMAND = "jarvis_command"
    }

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine

    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var active = false

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        speechEngine = SpeechEngine(this)

        voiceEngine = VoiceEngine(
            this,

            { result ->
                if (active) {
                    updateNotification("Command received: $result")

                    val commandIntent = Intent(
                        this,
                        MainActivity::class.java
                    ).apply {
                        action = ACTION_COMMAND
                        putExtra(EXTRA_COMMAND, result)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }

                    startActivity(commandIntent)
                }
            },

            { error ->
                if (active) {
                    updateNotification(error)

                    speechEngine.speak(
                        "I am sorry, sir. $error"
                    )

                    listenAgainAfterDelay()
                }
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
                if (!active) {
                    active = true
                    startForegroundSafely()
                    updateNotification("Listening for your command.")
                    voiceEngine.startListening()
                }
            }

            ACTION_STOP -> {
                stopSession()
                return START_NOT_STICKY
            }

            else -> return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    private fun listenAgainAfterDelay() {
        handler.postDelayed({
            if (active) {
                voiceEngine.listenAgain()
                updateNotification("Listening for your command.")
            }
        }, 3000)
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
            startForeground(
                NOTIFICATION_ID,
                notification
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "JARVIS Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description = "JARVIS listening status"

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
        active = false

        handler.removeCallbacksAndMessages(null)

        if (::voiceEngine.isInitialized) {
            voiceEngine.stopListening()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        active = false

        handler.removeCallbacksAndMessages(null)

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

